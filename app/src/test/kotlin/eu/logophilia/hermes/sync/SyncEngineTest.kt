package eu.logophilia.hermes.sync

import eu.logophilia.hermes.api.ApiException
import eu.logophilia.hermes.api.DownloadedFile
import eu.logophilia.hermes.api.ManifestEntry
import eu.logophilia.hermes.api.ManifestException
import eu.logophilia.hermes.api.SyncClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Offline tests of the synchronization engine (SPECIFICATION.md §4 and §5)
 * against a fake client, including the acceptance scenarios that concern
 * local state (§11).
 */
class SyncEngineTest {

    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var layout: ContentLayout
    private val store = FakeStore()
    private var now = 0L
    private val clock = { now }

    private fun bytes(vararg text: String) = text.joinToString("\n").toByteArray()

    private fun zipBytes(vararg entries: Pair<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (path, content) ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    private fun sha256(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    // ------------------------------------------------------------------
    // Fake client
    // ------------------------------------------------------------------

    private class FakeEntry(val name: String, val content: ByteArray) {
        val sha256: String = MessageDigest.getInstance("SHA-256")
            .digest(content).joinToString("") { "%02x".format(it) }
    }

    private inner class FakeClient(vararg entries: FakeEntry) : SyncClient {
        var manifest = entries.toList()
        var manifestCalls = 0
        var downloads = mutableListOf<String>()
        var failDownloadsFor: Set<String> = emptySet()
        var corruptDownloadFor: String? = null
        var manifestFailure: Exception? = null
        var downloadStarted: java.util.concurrent.CountDownLatch? = null
        var releaseDownload: java.util.concurrent.CountDownLatch? = null

        override fun fetchManifest(): List<ManifestEntry> {
            manifestCalls++
            manifestFailure?.let { throw it }
            return manifest.map { ManifestEntry(it.name, it.content.size.toLong(), it.sha256) }
        }

        override fun download(fileName: String, destination: File): DownloadedFile {
            downloads += fileName
            downloadStarted?.countDown()
            releaseDownload?.await()
            if (fileName in failDownloadsFor) {
                throw ApiException.Transport(IOException("connection reset"))
            }
            val entry = manifest.first { it.name == fileName }
            val content =
                if (fileName == corruptDownloadFor) entry.content + "CORRUPTED".toByteArray()
                else entry.content
            destination.parentFile?.mkdirs()
            destination.writeBytes(content)
            return DownloadedFile(destination, sha256(content), content.size.toLong())
        }

        fun resetCounters() {
            manifestCalls = 0
            downloads.clear()
        }
    }

    private class FakeStore : SyncStore {
        var last: Long? = null
        var writes = 0
        var lastSuccess: Long? = null
        var record: SyncAttemptRecord? = null
        val records = mutableListOf<SyncAttemptRecord>()
        override fun lastSyncAttemptMillis(): Long? = last
        override fun writeLastSyncAttempt(millis: Long) {
            last = millis
            writes++
        }
        override fun clearLastSyncAttempt() {
            last = null
        }
        override fun attemptRecord(): SyncAttemptRecord? = record
        override fun writeAttemptRecord(record: SyncAttemptRecord) {
            this.record = record
            records += record
        }
        override fun lastSuccessMillis(): Long? = lastSuccess
        override fun writeLastSuccess(millis: Long) {
            lastSuccess = millis
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private fun engine(
        client: FakeClient,
        gate: () -> Boolean = { true },
        manifestFilter: (ManifestEntry) -> Boolean = { true },
    ) = SyncEngine(client, layout, store, gate, clock, manifestFilter = manifestFilter)

    private fun before(): ContentLayout {
        layout = ContentLayout(temp.root)
        layout.createDirectories()
        return layout
    }

    private fun advancePastCooldown() {
        now += COOLDOWN_MILLIS + 1000
    }

    private fun plain(target: File) = target

    // ------------------------------------------------------------------
    // Tests
    // ------------------------------------------------------------------

    @Test
    fun `fresh install downloads everything into its categories`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val track = FakeEntry("Track.opus", bytes("audio"))
        val notes = FakeEntry("Notes.txt", bytes("notes"))
        val binary = FakeEntry("Tool.bin", bytes("binary"))
        val ost = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "ost-audio"))
        val bundle = FakeEntry("Bundle.zip", zipBytes("data/x.bin" to "data"))
        val client = FakeClient(book, track, notes, binary, ost, bundle)

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 6, updated = 0, removed = 0), outcome)
        assertEquals("book", File(layout.books, "Book.epub").readText())
        assertEquals(book.sha256, Sidecar.read(File(layout.books, "Book.epub.hermes"))!!.hash)
        assertEquals("audio", File(layout.music, "Track.opus").readText())
        assertEquals("notes", File(layout.documents, "Notes.txt").readText())
        assertEquals("binary", File(layout.other, "Tool.bin").readText())
        // OST archive extracted under its basename, marker in the root:
        assertEquals("ost-audio", File(layout.music, "The Pitch 2025 OST/album/track.opus").readText())
        assertEquals(ost.sha256, File(layout.music, "The Pitch 2025 OST/${ost.sha256}.hash").readText())
        // Non-OST archive lands in Other the same way:
        assertEquals("data", File(layout.other, "Bundle/data/x.bin").readText())
        assertEquals(bundle.sha256, File(layout.other, "Bundle/${bundle.sha256}.hash").readText())
        // No archive is ever retained, and Temp was discarded (§5 Phase E 4):
        assertTrue(temp.root.walkTopDown().none { it.isFile && it.name.endsWith(".zip") })
        assertTrue(layout.temp.isDirectory)
        assertTrue(layout.temp.listFiles().isNullOrEmpty())
    }

    @Test
    fun `downloads run smallest first so the library fills visibly`() {
        // §5 Phase C: the required files are processed smallest-first — small
        // content commits within seconds and is openable while the big
        // archives still stream. The manifest order is irrelevant; here it is
        // deliberately big-to-small.
        layout = before()
        // The ZIP body must not deflate away: a seeded pseudo-random stream
        // has no LZ77 period, so the archive really is the biggest file here.
        val random = java.util.Random(0)
        val bigBody = buildString { repeat(4000) { append('a' + random.nextInt(26)) } }
        val big = FakeEntry("Big.zip", zipBytes("album/track.opus" to bigBody))
        val medium = FakeEntry("Medium.pdf", bytes("m".repeat(300)))
        val small = FakeEntry("Small.txt", bytes("s"))
        val client = FakeClient(big, medium, small)

        engine(client).attempt()

        assertEquals(listOf("Small.txt", "Medium.pdf", "Big.zip"), client.downloads)
    }

    @Test
    fun `unchanged content is not downloaded or re-extracted`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val ost = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "ost-audio"))
        val client = FakeClient(book, ost)

        assertTrue(engine(client).attempt() is SyncOutcome.Success)
        advancePastCooldown()
        client.resetCounters()

        val second = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 0), second)
        // Phase A always consults the manifest, but nothing changed, so
        // no download and no re-extraction happen (§11: 3, 23).
        assertEquals(1, client.manifestCalls)
        assertEquals(0, client.downloads.size)
    }

    @Test
    fun `changed content is re-downloaded and fully swapped`() {
        layout = before()
        val bookV1 = FakeEntry("Book.epub", bytes("book v1"))
        val ostV1 = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "v1"))
        val client = FakeClient(bookV1, ostV1)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        val bookV2 = FakeEntry("Book.epub", bytes("book v2"))
        val ostV2 = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track2.opus" to "v2"))
        client.manifest = listOf(bookV2, ostV2)
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 2, removed = 0), outcome)
        assertEquals("book v2", File(layout.books, "Book.epub").readText())
        assertEquals(bookV2.sha256, Sidecar.read(File(layout.books, "Book.epub.hermes"))!!.hash)
        // Full swap, never a merge: the old inner file is gone, the marker updated.
        assertFalse(File(layout.music, "The Pitch 2025 OST/album/track.opus").exists())
        assertEquals("v2", File(layout.music, "The Pitch 2025 OST/album/track2.opus").readText())
        assertEquals(ostV2.sha256, File(layout.music, "The Pitch 2025 OST/${ostV2.sha256}.hash").readText())
        assertFalse(File(layout.music, "The Pitch 2025 OST/${ostV1.sha256}.hash").exists())
    }

    @Test
    fun `a missing sidecar self-heals by hashing without a download`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val file = File(layout.books, "Book.epub").apply { writeBytes(book.content) }

        val outcome = engine(FakeClient(book)).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 0), outcome)
        assertEquals(book.sha256, Sidecar.read(File(file.parentFile, "Book.epub.hermes"))!!.hash)
    }

    @Test
    fun `a hermes sidecar with sync on is treated as current`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        File(layout.books, "Book.epub").writeBytes(book.content)
        Sidecar.write(File(layout.books, "Book.epub.hermes"), book.sha256, sync = true)
        val client = FakeClient(book)

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 0), outcome)
        assertEquals(emptyList<String>(), client.downloads)
    }

    @Test
    fun `a top-level archive tombstone survives cleanup`() {
        layout = before()
        val ost = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "ost"))
        assertTrue(engine(FakeClient(ost)).attempt() is SyncOutcome.Success)
        // The post-sync migration copied the in-folder marker out:
        val tombstone = File(layout.music, "The Pitch 2025 OST.hermes")
        assertTrue(tombstone.isFile)
        advancePastCooldown()

        val client = FakeClient(ost)
        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 0), engine(client).attempt())

        // Phase E must keep it — its base is an archive name, not a plain file:
        assertTrue(tombstone.isFile)
        assertEquals(emptyList<String>(), client.downloads)
    }

    @Test
    fun `sync off skips a changed file but advances its stored hash`() {
        layout = before()
        val v1 = FakeEntry("Book.epub", bytes("v1"))
        assertTrue(engine(FakeClient(v1)).attempt() is SyncOutcome.Success)
        val sidecar = File(layout.books, "Book.epub.hermes")
        Sidecar.write(sidecar, v1.sha256, sync = false)
        File(layout.books, "Book.epub").delete() // mirror the UI's mark-off action
        val v2 = FakeEntry("Book.epub", bytes("v2"))
        val client = FakeClient(v2)
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 0), outcome)
        assertEquals(emptyList<String>(), client.downloads)
        assertEquals(Sidecar(v2.sha256, sync = false), Sidecar.read(sidecar))
        assertFalse(File(layout.books, "Book.epub").exists())
    }

    @Test
    fun `re-enabling sync redownloads the missing file`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        assertTrue(engine(FakeClient(book)).attempt() is SyncOutcome.Success)
        val sidecar = File(layout.books, "Book.epub.hermes")
        Sidecar.write(sidecar, book.sha256, sync = false)
        File(layout.books, "Book.epub").delete()
        Sidecar.write(sidecar, book.sha256, sync = true) // the user flips the switch back
        advancePastCooldown()
        val client = FakeClient(book)

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 1, removed = 0), outcome)
        assertEquals(listOf("Book.epub"), client.downloads)
        assertEquals("book", File(layout.books, "Book.epub").readText())
    }

    @Test
    fun `sync off skips archive updates and advances the top-level tombstone`() {
        layout = before()
        val v1 = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "v1"))
        assertTrue(engine(FakeClient(v1)).attempt() is SyncOutcome.Success)
        val tombstone = File(layout.music, "The Pitch 2025 OST.hermes")
        Sidecar.write(tombstone, v1.sha256, sync = false)
        File(layout.music, "The Pitch 2025 OST").deleteRecursively()
        val v2 = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "v2"))
        val client = FakeClient(v2)
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 0), outcome)
        assertEquals(emptyList<String>(), client.downloads)
        assertEquals(Sidecar(v2.sha256, sync = false), Sidecar.read(tombstone))
        assertFalse(File(layout.music, "The Pitch 2025 OST").exists())
    }

    @Test
    fun `content with a missing sidecar is re-downloaded when its hash differs`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("actual book"))
        val file = File(layout.books, "Book.epub").apply { writeBytes("stale content".toByteArray()) }

        val outcome = engine(FakeClient(book)).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 1, removed = 0), outcome)
        assertEquals("actual book", file.readText())
        assertEquals(book.sha256, Sidecar.read(File(file.parentFile, "Book.epub.hermes"))!!.hash)
    }

    @Test
    fun `a corrupted download fails the attempt and retains valid content`() {
        layout = before()
        val bookV1 = FakeEntry("Book.epub", bytes("book v1"))
        val client = FakeClient(bookV1)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        val bookV2 = FakeEntry("Book.epub", bytes("book v2"))
        client.manifest = listOf(bookV2)
        client.corruptDownloadFor = "Book.epub"
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertTrue("expected Failure, got $outcome", outcome is SyncOutcome.Failure)
        assertEquals("book v1", File(layout.books, "Book.epub").readText())
        assertEquals(bookV1.sha256, Sidecar.read(File(layout.books, "Book.epub.hermes"))!!.hash)
        assertTrue(layout.temp.listFiles().isNullOrEmpty())
    }

    @Test
    fun `a download transport failure retains existing content`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val client = FakeClient(book)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        val extra = FakeEntry("Extra.epub", bytes("extra"))
        client.manifest = listOf(book, extra)
        client.failDownloadsFor = setOf("Extra.epub")
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertTrue("expected Failure, got $outcome", outcome is SyncOutcome.Failure)
        assertEquals("book", File(layout.books, "Book.epub").readText())
        assertFalse(File(layout.books, "Extra.epub").exists())
    }

    @Test
    fun `an invalid manifest fails the attempt and preserves everything`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val client = FakeClient(book)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        client.manifestFailure = ManifestException("corrupted body")
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertTrue("expected Failure, got $outcome", outcome is SyncOutcome.Failure)
        assertEquals("book", File(layout.books, "Book.epub").readText())
        // The timestamp was still written when the attempt began (§4).
        assertEquals(now, store.last)
    }

    @Test
    fun `files removed from the manifest are removed locally after success`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val track = FakeEntry("Track.opus", bytes("audio"))
        val client = FakeClient(book, track)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        client.manifest = listOf(book)
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 1), outcome)
        assertFalse(File(layout.music, "Track.opus").exists())
        assertFalse(File(layout.music, "Track.opus.hermes").exists())
        assertEquals("book", File(layout.books, "Book.epub").readText())
    }

    @Test
    fun `play manifest filter skips apk downloads and removes an existing apk on success`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val packageEntry = FakeEntry("LogophiliaHermes-0.1.1.apk", bytes("package"))
        val client = FakeClient(book, packageEntry)
        val websiteFilter: (ManifestEntry) -> Boolean =
            { manifestEntryAllowedForBuild(it.name, playBuild = false) }
        val playFilter: (ManifestEntry) -> Boolean =
            { manifestEntryAllowedForBuild(it.name, playBuild = true) }

        // Website build: both content and the update package are synchronized.
        assertTrue(engine(client, manifestFilter = websiteFilter).attempt() is SyncOutcome.Success)
        assertEquals("package", File(layout.other, "LogophiliaHermes-0.1.1.apk").readText())
        assertTrue(File(layout.other, "LogophiliaHermes-0.1.1.apk.hermes").isFile)

        // Play build: the filtered manifest requests no download and the
        // next successful cleanup removes the existing package + sidecar.
        advancePastCooldown()
        client.resetCounters()
        val outcome = engine(client, manifestFilter = playFilter).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 1), outcome)
        assertEquals(emptyList<String>(), client.downloads)
        assertFalse(File(layout.other, "LogophiliaHermes-0.1.1.apk").exists())
        assertFalse(File(layout.other, "LogophiliaHermes-0.1.1.apk.hermes").exists())
        assertEquals("book", File(layout.books, "Book.epub").readText())
    }

    @Test
    fun `an empty successful manifest removes all content`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val ost = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "audio"))
        val client = FakeClient(book, ost)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        client.manifest = emptyList()
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 2), outcome)
        assertTrue(layout.books.listFiles().isNullOrEmpty())
        assertTrue(layout.music.listFiles().isNullOrEmpty())
    }

    @Test
    fun `no qualifying network skips without contacting the API`() {
        layout = before()
        val client = FakeClient(FakeEntry("Book.epub", bytes("book")))

        val outcome = engine(client, gate = { false }).attempt()

        assertEquals(SyncOutcome.Skipped.NoQualifyingNetwork, outcome)
        assertEquals(0, client.manifestCalls)
        assertEquals(0, client.downloads.size)
        assertNull(store.last)
    }

    @Test
    fun `the cooldown skips a new attempt within the cooldown window`() {
        layout = before()
        val client = FakeClient(FakeEntry("Book.epub", bytes("book")))
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        now = COOLDOWN_MILLIS - 1
        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Skipped.CoolingDown(remainingMillis = 1), outcome)
        assertEquals(1, client.manifestCalls) // only the first attempt
        assertEquals(1, client.downloads.size)
    }

    @Test
    fun `a new attempt is permitted after the cooldown expires`() {
        layout = before()
        val client = FakeClient(FakeEntry("Book.epub", bytes("book")))
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        now = COOLDOWN_MILLIS + 1
        val outcome = engine(client).attempt()

        assertTrue("expected Success, got $outcome", outcome is SyncOutcome.Success)
        assertEquals(2, client.manifestCalls)
    }

    @Test
    fun `simultaneous attempts never run concurrently`() {
        layout = before()
        val client = FakeClient(FakeEntry("Book.epub", bytes("book")))
        client.downloadStarted = java.util.concurrent.CountDownLatch(1)
        client.releaseDownload = java.util.concurrent.CountDownLatch(1)
        val engine = engine(client)

        var first: SyncOutcome? = null
        val worker = Thread {
            first = engine.attempt()
        }.apply {
            start()
            // The worker is inside its download; the engine is "running".
            client.downloadStarted!!.await()
        }

        val second = engine.attempt()
        client.releaseDownload!!.countDown()
        worker.join(10_000)

        assertEquals(SyncOutcome.Skipped.AlreadyRunning, second)
        assertTrue("expected Success, got $first", first is SyncOutcome.Success)
    }

    @Test
    fun `a zip slip archive fails the attempt and preserves the previous version`() {
        layout = before()
        val ostV1 = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "v1"))
        val client = FakeClient(ostV1)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        // v2 archive contains an entry trying to escape the extraction dir.
        client.manifest = listOf(
            FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "v2", "../evil.txt" to "evil")),
        )
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertTrue("expected Failure, got $outcome", outcome is SyncOutcome.Failure)
        assertEquals("v1", File(layout.music, "The Pitch 2025 OST/album/track.opus").readText())
        assertEquals(ostV1.sha256, File(layout.music, "The Pitch 2025 OST/${ostV1.sha256}.hash").readText())
        assertFalse(File(temp.root, "evil.txt").exists())
        assertFalse(File(layout.music, "evil.txt").exists())
    }

    @Test
    fun `stray sidecars without their file are cleaned up`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val client = FakeClient(book)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        // Simulate a stray sidecar left by an interrupted state.
        File(layout.books, "Orphan.epub.hermes").writeText("stale")
        advancePastCooldown()

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 0), outcome)
        assertFalse(File(layout.books, "Orphan.epub.hermes").exists())
        assertTrue(File(layout.books, "Book.epub.hermes").exists())
    }

    @Test
    fun `a manifest file may itself end in hash`() {
        layout = before()
        val hashFile = FakeEntry("release-notes.hash", bytes("deadbeef"))
        val client = FakeClient(hashFile)

        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 1, updated = 0, removed = 0), outcome)
        assertEquals("deadbeef", File(layout.other, "release-notes.hash").readText())
        assertEquals(hashFile.sha256, Sidecar.read(File(layout.other, "release-notes.hash.hermes"))!!.hash)
    }

    @Test
    fun `phases progress from manifest request through commit`() {
        layout = before()
        val phases = mutableListOf<SyncPhase>()
        val engine = engine(FakeClient(FakeEntry("Book.epub", bytes("book"))))

        engine.phaseListener = { phases += it }
        val outcome = engine.attempt()

        assertEquals(SyncOutcome.Success(added = 1, updated = 0, removed = 0), outcome)
        assertEquals(
            listOf(SyncPhase.MANIFEST_REQUESTED, SyncPhase.TRANSFERRING, SyncPhase.COMMITTING),
            phases,
        )
    }

    @Test
    fun `no phases are signalled when the attempt is skipped`() {
        layout = before()
        val phases = mutableListOf<SyncPhase>()
        val engine = engine(FakeClient(FakeEntry("Book.epub", bytes("book"))), gate = { false })

        engine.phaseListener = { phases += it }
        val outcome = engine.attempt()

        assertEquals(SyncOutcome.Skipped.NoQualifyingNetwork, outcome)
        assertTrue(phases.isEmpty())
    }

    @Test
    fun `a successful attempt persists its completion record and last success`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val track = FakeEntry("Track.opus", bytes("audio"))

        val outcome = engine(FakeClient(book, track)).attempt()

        assertEquals(SyncOutcome.Success(added = 2, updated = 0, removed = 0), outcome)
        // The start record is written first, then the finished one:
        assertEquals(2, store.records.size)
        assertNull(store.records.first().finishedAtMillis)
        assertNull(store.records.first().result)
        val record = store.records.last()
        assertEquals(now, record.startedAtMillis)
        assertEquals(now, record.finishedAtMillis)
        assertEquals(SyncResult.SUCCESS, record.result)
        assertEquals(2, record.added)
        assertEquals(0, record.updated)
        assertEquals(0, record.removed)
        assertNull(record.message)
        assertEquals(now, store.last)
        assertEquals(now, store.lastSuccess)
    }

    @Test
    fun `a manifest match with nothing to transfer still records a success`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val client = FakeClient(book)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)
        advancePastCooldown()

        // The vault already matches the manifest: no file needs transfer,
        // yet the attempt is a full success (the update-verification case).
        val outcome = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 0, updated = 0, removed = 0), outcome)
        val record = store.records.last()
        assertEquals(SyncResult.SUCCESS, record.result)
        assertEquals(0, record.added)
        assertEquals(0, record.updated)
        assertEquals(0, record.removed)
        assertEquals(now, store.last)
        assertEquals(now, store.lastSuccess)
    }

    @Test
    fun `clearing the cooldown permits an immediate attempt`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val client = FakeClient(book)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)
        // Still inside the cooldown window (§4): without the clear this is
        // CoolingDown, the state an upgraded installation used to inherit.
        store.clearLastSyncAttempt()

        assertTrue(engine(client).attempt() is SyncOutcome.Success)
    }

    @Test
    fun `a failed attempt persists its failure and keeps the last success`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        val client = FakeClient(book)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)
        val firstSuccess = store.lastSuccess
        advancePastCooldown()

        client.manifestFailure = ManifestException("corrupted body")
        val outcome = engine(client).attempt()

        assertTrue("expected Failure, got $outcome", outcome is SyncOutcome.Failure)
        val record = store.records.last()
        assertEquals(SyncResult.FAILURE, record.result)
        assertEquals(now, record.startedAtMillis)
        assertEquals(now, record.finishedAtMillis)
        assertEquals("ManifestException API failure: corrupted body", record.message)
        // A failure never overwrites the last successful time:
        assertEquals(firstSuccess, store.lastSuccess)
    }

    @Test
    fun `progress reports every required file in download order`() {
        layout = before()
        // Smallest-first (§5 Phase C): the progress order follows the
        // download order, not the manifest order.
        val big = FakeEntry("Big.zip", zipBytes("album/track.opus" to "b".repeat(500)))
        val medium = FakeEntry("Medium.pdf", bytes("m".repeat(50)))
        val small = FakeEntry("Small.txt", bytes("s"))
        val engine = engine(FakeClient(big, medium, small))
        val progress = mutableListOf<SyncProgress>()
        engine.progressListener = { progress += it }

        engine.attempt()

        assertEquals(
            listOf(
                SyncProgress(done = 0, total = 3),
                SyncProgress(done = 0, total = 3, current = "Small.txt"),
                SyncProgress(done = 1, total = 3, current = "Medium.pdf"),
                SyncProgress(done = 2, total = 3, current = "Big.zip"),
                SyncProgress(done = 3, total = 3),
            ),
            progress,
        )
    }

    @Test
    fun `the progress total counts only files that need transfer`() {
        layout = before()
        val book = FakeEntry("Book.epub", bytes("book"))
        assertTrue(engine(FakeClient(book)).attempt() is SyncOutcome.Success)
        advancePastCooldown()
        val progress = mutableListOf<SyncProgress>()
        val engine = engine(FakeClient(book))
        engine.progressListener = { progress += it }

        engine.attempt()

        // Nothing is current, so the plan is empty — no file is announced.
        assertEquals(
            listOf(SyncProgress(done = 0, total = 0), SyncProgress(done = 0, total = 0)),
            progress,
        )
    }

    @Test
    fun `a skipped attempt leaves the persisted record untouched`() {
        layout = before()
        val record = SyncAttemptRecord(
            startedAtMillis = 123,
            finishedAtMillis = 456,
            result = SyncResult.SUCCESS,
            added = 1,
        )
        store.record = record
        store.records += record
        val client = FakeClient(FakeEntry("Book.epub", bytes("book")))

        val outcome = engine(client, gate = { false }).attempt()

        assertEquals(SyncOutcome.Skipped.NoQualifyingNetwork, outcome)
        assertEquals(listOf(record), store.records)
        assertEquals(record, store.record)
    }

    @Test
    fun `a network gate flip mid-attempt keeps committed work and deletes nothing`() {
        layout = before()
        val bookV1 = FakeEntry("Book.epub", bytes("book v1"))
        val old = FakeEntry("Old.pdf", bytes("old"))
        val client = FakeClient(bookV1, old)
        assertTrue(engine(client).attempt() is SyncOutcome.Success)

        // The new manifest updates the book, adds a file, and removes Old.pdf;
        // the gate flips back to metered after the first download — the
        // re-check before the next file must refuse it. Smallest-first (§5
        // Phase C) means New.pdf (3 bytes) downloads before Book.epub.
        val bookV2 = FakeEntry("Book.epub", bytes("book v2"))
        val fresh = FakeEntry("New.pdf", bytes("new"))
        client.manifest = listOf(bookV2, fresh)
        advancePastCooldown()
        client.resetCounters()
        var gateCalls = 0
        val flipAfterFirstDownload: () -> Boolean = {
            gateCalls++
            if (client.downloads.isNotEmpty()) false else true
        }

        val outcome = engine(client, flipAfterFirstDownload).attempt()

        assertTrue("expected Failure, got $outcome", outcome is SyncOutcome.Failure)
        assertEquals(NETWORK_GATE_LOST_MESSAGE, (outcome as SyncOutcome.Failure).message)
        // The flip was observed before the second file's download (preflight,
        // one re-check per required file — the second download never happened):
        assertEquals(3, gateCalls)
        // The second file never reached the network (§5 Phase C 1):
        assertEquals(listOf("New.pdf"), client.downloads)
        // What was committed in this attempt remains (§5 Phase E, §11: 25):
        assertEquals("new", File(layout.documents, "New.pdf").readText())
        assertEquals(fresh.sha256, Sidecar.read(File(layout.documents, "New.pdf.hermes"))!!.hash)
        // The book update never ran; the previous version is untouched:
        assertEquals("book v1", File(layout.books, "Book.epub").readText())
        // Deletions only ever follow a fully successful attempt (§5 Phase E):
        assertEquals("old", File(layout.documents, "Old.pdf").readText())
    }

    @Test
    fun `files committed before a later failure are never re-downloaded`() {
        layout = before()
        // Smallest-first (§5 Phase C): the OST is smallest, the corrupt file
        // is biggest, so both other files commit before the failure.
        val book = FakeEntry("Book.epub", bytes("book".repeat(100)))
        val ost = FakeEntry("The Pitch 2025 OST.zip", zipBytes("album/track.opus" to "audio"))
        val broken = FakeEntry("Extra.pdf", bytes("extra".repeat(200)))
        val client = FakeClient(book, ost, broken)
        client.corruptDownloadFor = "Extra.pdf"

        val first = engine(client).attempt()

        // The extracted OST and the verified book are committed despite the
        // later checksum mismatch (§5 Phase C, §11: 25):
        assertTrue("expected Failure, got $first", first is SyncOutcome.Failure)
        assertEquals("book".repeat(100), File(layout.books, "Book.epub").readText())
        assertEquals(book.sha256, Sidecar.read(File(layout.books, "Book.epub.hermes"))!!.hash)
        assertEquals("audio", File(layout.music, "The Pitch 2025 OST/album/track.opus").readText())
        assertEquals(ost.sha256, File(layout.music, "The Pitch 2025 OST/${ost.sha256}.hash").readText())
        assertFalse(File(layout.documents, "Extra.pdf").exists())
        assertTrue(File(layout.documents, "Extra.pdf.hermes").exists().not())
        // Temp was still discarded with the rejected download (§4, §11: 5):
        assertTrue(layout.temp.listFiles().isNullOrEmpty())

        // Next attempt: only the failed file is downloaded — committing is
        // immediate, so valid work is never re-fetched (§5 Phase C):
        client.manifest = listOf(book, ost, FakeEntry("Extra.pdf", bytes("fixed extra")))
        client.corruptDownloadFor = null
        advancePastCooldown()
        client.resetCounters()

        val second = engine(client).attempt()

        assertEquals(SyncOutcome.Success(added = 1, updated = 0, removed = 0), second)
        assertEquals(listOf("Extra.pdf"), client.downloads)
        assertEquals("fixed extra", File(layout.documents, "Extra.pdf").readText())
    }
}
