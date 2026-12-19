package eu.logophilia.hermes.sync

import eu.logophilia.hermes.BuildConfig
import eu.logophilia.hermes.api.ApiException
import eu.logophilia.hermes.api.ManifestEntry
import eu.logophilia.hermes.api.SyncClient
import java.io.File
import java.security.MessageDigest

/**
 * The cooldown between attempts, regardless of outcome (§4), supplied by the
 * build type: 30 seconds for debug/emulator builds and five minutes for
 * release/publication builds (`BuildConfig.SYNC_COOLDOWN_SECONDS` in
 * `app/build.gradle.kts`).
 */
val COOLDOWN_MILLIS: Long = BuildConfig.SYNC_COOLDOWN_SECONDS * 1000L

/** §5 Phase C 1: the per-commit gate re-check refused — the attempt stops. */
internal const val NETWORK_GATE_LOST_MESSAGE =
    "No longer on a validated unmetered network — synchronization stopped"

/**
 * Progress of a running synchronization, shown by the sync indicator (§8):
 * blue while the manifest request waits for the server; green while content
 * flows — every required file is downloaded (TRANSFERRING) and committed
 * immediately (COMMITTING, §5 Phase C–D) — and the attempt finishes with the
 * obsolete-content cleanup under the last COMMITTING signal.
 */
enum class SyncPhase {
    MANIFEST_REQUESTED,
    TRANSFERRING,
    COMMITTING,
}

/** A synchronization failure carrying a message fit for display (§8, §9). */
class SyncException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * The outcome of one [SyncEngine.attempt]. Failures never touch existing
 * content; skips mean the API was not contacted at all (§4, §9).
 */
sealed class SyncOutcome {

    /** Phase E reached the end successfully. */
    data class Success(
        val added: Int,
        val updated: Int,
        val removed: Int,
    ) : SyncOutcome()

    /** The attempt started and failed; existing content is untouched. */
    data class Failure(val message: String, val cause: Throwable? = null) : SyncOutcome()

    /** No attempt began; the API was not contacted. */
    sealed class Skipped : SyncOutcome() {
        /** No validated unmetered network (§4 Network gate). */
        object NoQualifyingNetwork : Skipped()

        /** The cooldown (§4, build-type duration) is still running. */
        data class CoolingDown(val remainingMillis: Long) : Skipped()

        /** A synchronization operation is already running (single-flight, §4). */
        object AlreadyRunning : Skipped()
    }
}

/** SHA-256 of a whole file, hex-encoded (used only for sidecar self-heal, §5 Phase B). */
internal fun sha256Of(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val chunk = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(chunk)
            if (read < 0) break
            digest.update(chunk, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

/**
 * Reads a sidecar or marker (64 hex characters), or null when absent,
 * unreadable, or implausibly large. Corrupted metadata behaves as missing
 * metadata: the entry is treated as not current and re-fetched.
 */
internal fun File.readMetadataOrNull(): String? {
    if (!isFile) return null
    if (length() > ContentLayout.MAX_METADATA_BYTES) return null
    return try {
        readText().trim().ifEmpty { null }
    } catch (_: Exception) {
        null
    }
}

/**
 * The synchronization engine (SPECIFICATION.md §4 and §5).
 *
 * Blocking; never call it on the Android main thread. One instance belongs to
 * the application. The remote manifest is authoritative; verification of the
 * downloaded files is the only hashing performed for unchanged content (§5).
 *
 * Invariants (§9): existing valid content stays usable offline; content is
 * never deleted because an API request failed; valid content is never
 * overwritten by an unverified file; operations never run concurrently; the
 * cooldown is respected in every failure scenario.
 */
class SyncEngine(
    private val client: SyncClient,
    private val layout: ContentLayout,
    private val store: SyncStore,
    private val networkGate: () -> Boolean,
    private val clock: () -> Long = System::currentTimeMillis,
    private val extractor: ZipExtractor = ZipExtractor(),
    /**
     * §10: applied to every entry of the validated manifest before planning
     * (the Play build drops `.apk` entries; the default keeps everything).
     */
    private val manifestFilter: (ManifestEntry) -> Boolean = { true },
) {

    private val lock = Any()

    @Volatile
    private var running = false

    /**
     * Observes the progress of the running attempt (§8 Status indicators).
     * Called on the engine's worker thread; set once at wiring time. A
     * consecutive equal signal is skipped: phases are state transitions.
     */
    @Volatile
    var phaseListener: ((SyncPhase) -> Unit)? = null

    /**
     * Live file-level progress of the running attempt (§8 Sync popup). Called
     * on the engine's worker thread, at the start of a plan and before/after
     * every required file's download.
     */
    @Volatile
    var progressListener: ((SyncProgress) -> Unit)? = null

    /**
     * The last attempt's record (§8 Sync popup): fired with the unfinished
     * record when an attempt really starts and again with the finished one,
     * after both have been persisted. Skipped attempts never fire it, so the
     * previous record stays untouched.
     */
    @Volatile
    var recordListener: ((SyncAttemptRecord) -> Unit)? = null

    @Volatile
    private var lastPhase: SyncPhase? = null

    private fun phase(p: SyncPhase) {
        if (lastPhase == p) return
        lastPhase = p
        phaseListener?.invoke(p)
    }

    /**
     * Attempts one synchronization (§4). Returns without any network traffic
     * when no qualifying network exists, when the cooldown is running, or
     * when an operation is already in flight.
     */
    fun attempt(): SyncOutcome {
        // Single-flight (§4): the preflight decisions run under the lock, the
        // attempt itself runs outside it; a concurrent caller is skipped at
        // once, never queued and never run twice.
        synchronized(lock) {
            if (running) return SyncOutcome.Skipped.AlreadyRunning
            if (!networkGate()) return SyncOutcome.Skipped.NoQualifyingNetwork
            val now = clock()
            val last = store.lastSyncAttemptMillis()
            if (last != null && now - last < COOLDOWN_MILLIS) {
                return SyncOutcome.Skipped.CoolingDown(COOLDOWN_MILLIS - (now - last))
            }
            running = true
        }
        return try {
            // §8: the attempt journal records the start at once, so a killed
            // process is recognizable as an attempt that never finished. The
            // cooldown timestamp is still written when the attempt FINISHES —
            // success or failure alike (0.0.6: on a slow connection the old
            // begin-of-attempt timestamp let the cooldown elapse while the
            // synchronization was still running, so a new attempt could fire
            // the moment it completed). A killed process skips that write: the
            // next start is then gated only by the single-flight guard.
            val startedAt = clock()
            val started = SyncAttemptRecord(startedAtMillis = startedAt)
            store.writeAttemptRecord(started)
            recordListener?.invoke(started)
            val outcome = synchronize()
            val finishedAt = clock()
            val record = outcome.toRecord(startedAt, finishedAt)
            store.writeAttemptRecord(record)
            recordListener?.invoke(record)
            store.writeLastSyncAttempt(finishedAt)
            if (outcome is SyncOutcome.Success) store.writeLastSuccess(finishedAt)
            outcome
        } finally {
            running = false
        }
    }

    /** The persisted last attempt, for the Sync popup after a restart (§8). */
    fun lastAttemptRecord(): SyncAttemptRecord? = store.attemptRecord()

    /** When the last successful attempt finished, for the Sync popup (§8). */
    fun lastSuccessMillis(): Long? = store.lastSuccessMillis()

    /** Last attempt time as persisted by [SyncStore], for the Sync screen (§8). */
    fun lastSyncAttemptMillis(): Long? = store.lastSyncAttemptMillis()

    /** Milliseconds until a new attempt is permitted, 0 when none is running. */
    fun cooldownRemainingMillis(now: Long = clock()): Long {
        val last = store.lastSyncAttemptMillis() ?: return 0L
        return (COOLDOWN_MILLIS - (now - last)).coerceAtLeast(0L)
    }

    // ---------------------------------------------------------------------
    // Phases (§5)
    // ---------------------------------------------------------------------

    private fun synchronize(): SyncOutcome = try {
        layout.createDirectories()
        val entries = run {
            phase(SyncPhase.MANIFEST_REQUESTED)       // §8: blue while the server waits
            val fetched = client.fetchManifest()      // Phase A
            phase(SyncPhase.TRANSFERRING)             // §8: green from here on
            fetched
                .filter(manifestFilter)               // §10: Play build drops .apk entries
                .distinctBy { it.name }               // defensive: first entry wins
        }
        val work = plan(entries)                      // Phase B
        val downloads = File(layout.temp, ContentLayout.TEMP_DOWNLOADS)
        val extracts = File(layout.temp, ContentLayout.TEMP_EXTRACT)
        downloadAndCommitEach(work, downloads, extracts) // Phase C–D, file by file
        phase(SyncPhase.COMMITTING)   // obsolete-content cleanup (§5 Phase E)
        val removed = cleanup(work)   // Phase E 1–3
        // §6: one-time legacy .hash → .hermes conversion, after a SUCCESSFUL
        // sync — at that point every file matches the manifest and nothing
        // has been marked off yet. Best effort: a failure is retried on the
        // next successful sync.
        try {
            SidecarMigration.migrate(layout)
        } catch (_: Exception) {
            // The committed content is already safe; metadata catches up later.
        }
        SyncOutcome.Success(added = work.addedCount, updated = work.updatedCount, removed = removed)
    } catch (e: Exception) {
        SyncOutcome.Failure(describe(e), e)
    } finally {
        layout.wipeTemp() // Phase E 4: Temp is discarded whatever happened (§4, §5)
    }

    /** Phase B — identify required work without touching existing content. */
    internal fun plan(entries: List<ManifestEntry>): Work {
        val required = mutableListOf<ManifestEntry>()
        val placements = mutableMapOf<String, Placement>()
        var added = 0
        for (entry in entries) {
            val placement = ContentClassifier.classify(entry.name)
            placements[entry.name] = placement
            val target = targetOf(placement, entry.name)
            // §14: the user's off switch is checked BEFORE currency — a
            // missing file would otherwise look "not current" and download.
            // While off the stored hash follows the manifest (so the
            // tombstone stays current); re-enabling clears the flag, and
            // the existence check below then forces the redownload.
            val sidecar = canonicalSidecarFor(placement, entry.name)
            val marked = Sidecar.read(sidecar)
            if (marked?.sync == false) {
                if (marked.hash != entry.sha256) {
                    Sidecar.write(sidecar, entry.sha256, sync = false)
                }
                continue
            }
            val current = when (placement) {
                is Placement.Plain -> {
                    if (!target.isFile) {
                        false
                    } else {
                        // Currency ⟺ the sidecar matches the manifest sha256;
                        // a missing sidecar self-heals by hashing once (§5 Phase B).
                        // The canonical .hermes file carries a sync line (§14),
                        // the legacy .hash file is one hash line — both read as
                        // the same hash here until migration converts them.
                        val known = Sidecar.read(layout.sidecarOf(target))?.hash
                            ?: layout.legacySidecarOf(target).readMetadataOrNull()
                        val hash = known ?: sha256Of(target)
                            .also { Sidecar.write(layout.sidecarOf(target), it) }
                        hash == entry.sha256
                    }
                }
                is Placement.Archive ->
                    // Currency ⟺ the extracted directory carries the marker
                    // named after (and containing) the manifest sha256 (§5 Phase B).
                    target.isDirectory &&
                        File(target, "${entry.sha256}.hash").readMetadataOrNull() == entry.sha256
            }
            if (!current) {
                required += entry
                if (!target.exists() && Sidecar.read(sidecar) == null) {
                    // Missing content with no sidecar is a brand-new item;
                    // a sidecar means the item was known before — a
                    // re-enabled tombstone re-download counts as an update
                    // (§14), not a new file.
                    added++
                }
            }
        }
        return Work(entries, required, placements, added)
    }

    private fun targetOf(placement: Placement, name: String): File = when (placement) {
        is Placement.Plain -> File(layout.dirFor(placement.category), name)
        is Placement.Archive -> File(layout.dirFor(placement.category), placement.baseName)
    }

    /**
     * §14: the canonical sidecar that carries the user's sync flag. Plain
     * files keep it beside the file; extracted archives keep a top-level
     * tombstone (the in-folder marker has no flag and stays untouched).
     */
    private fun canonicalSidecarFor(placement: Placement, name: String): File = when (placement) {
        is Placement.Plain -> File(layout.dirFor(placement.category), name + ContentLayout.SIDECAR_SUFFIX)
        is Placement.Archive ->
            File(layout.dirFor(placement.category), placement.baseName + ContentLayout.SIDECAR_SUFFIX)
    }

    /**
     * Phases C–D, merged: each required file is downloaded, verified, and
     * committed in turn, smallest first (§5 Phase C) — the Library fills
     * visibly from the first seconds and small content is openable while
     * the big archives still stream. A failure — or a network-gate flip —
     * stops the attempt while keeping every file already committed (§5
     * Phase E): those files match the manifest and are recognized as
     * unchanged by the next attempt (§5 Phase B).
     */
    private fun downloadAndCommitEach(work: Work, downloads: File, extracts: File) {
        // §8: the popup shows how many required files are waiting and which
        // one is in flight. `done` counts only committed files, so a failed
        // attempt leaves the last truthful count behind.
        val total = work.required.size
        var done = 0
        progressListener?.invoke(SyncProgress(done = done, total = total))
        for (entry in work.required.sortedBy { it.size }) {
            // §5 Phase C 1: the gate is re-checked before every file commit —
            // a "temporarily not metered" network may flip back mid-attempt
            // (§4 Network gate). Stopping keeps committed work, deletes
            // nothing, and marks the attempt failed (§5 Phase E).
            if (!networkGate()) {
                throw SyncException(NETWORK_GATE_LOST_MESSAGE)
            }
            progressListener?.invoke(
                SyncProgress(done = done, total = total, current = entry.name),
            )
            phase(SyncPhase.TRANSFERRING)             // §8: green while content flows
            val downloaded = client.download(entry.name, File(downloads, entry.name))
            // The checksum applies to the complete original file content (§5);
            // size is re-checked too because /download is chunked and the
            // client cannot rely on a Content-Length header.
            if (downloaded.sha256 != entry.sha256) {
                throw SyncException(
                    "Checksum mismatch for \"${entry.name}\": downloaded ${downloaded.sha256}, manifest says ${entry.sha256}",
                )
            }
            if (downloaded.size != entry.size) {
                throw SyncException(
                    "Size mismatch for \"${entry.name}\": downloaded ${downloaded.size} bytes, manifest says ${entry.size}",
                )
            }
            phase(SyncPhase.COMMITTING)               // §8: this verified file commits now
            commit(work.placements.getValue(entry.name), entry, downloads, extracts)
            done++
        }
        progressListener?.invoke(SyncProgress(done = done, total = total))
    }

    /**
     * Commits one verified file immediately (§5 Phase C 4). Never called with
     * an unverified download: verification has just succeeded (§9).
     */
    private fun commit(placement: Placement, entry: ManifestEntry, downloads: File, extracts: File) {
        when (placement) {
            is Placement.Plain -> {
                // Move the verified file into its final location and write the
                // sidecar from the manifest value (§5 Phase C 4).
                val target = File(layout.dirFor(placement.category), entry.name)
                move(File(downloads, entry.name), target)
                Sidecar.write(layout.sidecarOf(target), entry.sha256, sync = true)
            }

            is Placement.Archive -> {
                // Full ZIP handling of Phase D within this commit step:
                // extract into Temp, swap, marker, delete the archive (§5 Phase D).
                val target = File(layout.dirFor(placement.category), placement.baseName)
                val extracted = File(extracts, placement.baseName)
                extractor.extract(File(downloads, entry.name), extracted)
                if (target.exists()) target.deleteRecursively()
                move(extracted, target)
                File(target, "${entry.sha256}.hash").writeText(entry.sha256)
                // The archive itself is never retained (§5 Phase D 6).
                File(downloads, entry.name).delete()
            }
        }
    }

    /**
     * Deletes files, sidecars, and extracted directories that no longer exist
     * in the authoritative manifest. Never called on a failed attempt (§5 Phase E).
     */
    private fun cleanup(work: Work): Int {
        val plainByDir = mutableMapOf<File, MutableSet<String>>()
        val archiveByDir = mutableMapOf<File, MutableSet<String>>()
        for (entry in work.entries) {
            when (val placement = work.placements[entry.name]) {
                is Placement.Plain ->
                    plainByDir.getOrPut(layout.dirFor(placement.category)) { mutableSetOf() } += entry.name
                is Placement.Archive ->
                    archiveByDir.getOrPut(layout.dirFor(placement.category)) { mutableSetOf() } += placement.baseName
                null -> {}
            }
        }
        var removed = 0
        for (dir in layout.categoryDirectories) {
            val plainNames = plainByDir[dir].orEmpty()
            val archiveNames = archiveByDir[dir].orEmpty()
            for (child in dir.listFiles().orEmpty()) {
                when {
                    child.isDirectory -> if (child.name !in archiveNames) {
                        child.deleteRecursively()
                        removed++
                    }
                    // An expected plain file — checked before the sidecar
                    // heuristic, since a manifest file may itself end in .hash.
                    child.name in plainNames -> {}
                    child.name.endsWith(ContentLayout.SIDECAR_SUFFIX) ||
                        child.name.endsWith(ContentLayout.LEGACY_SIDECAR_SUFFIX) -> {
                        // A sidecar or a stray marker at directory root;
                        // it survives while its counterpart — a plain file
                        // or an extracted archive (§14 top-level tombstone) —
                        // is still in the manifest.
                        val base = if (child.name.endsWith(ContentLayout.SIDECAR_SUFFIX)) {
                            child.name.removeSuffix(ContentLayout.SIDECAR_SUFFIX)
                        } else {
                            child.name.removeSuffix(ContentLayout.LEGACY_SIDECAR_SUFFIX)
                        }
                        if (base !in plainNames && base !in archiveNames) child.delete()
                    }
                    else -> {
                        child.delete()
                        layout.sidecarOf(child).takeIf { it.isFile }?.delete()
                        removed++
                    }
                }
            }
        }
        return removed
    }

    /** Atomic when possible: rename within the same volume, copy as fallback. */
    private fun move(source: File, target: File) {
        target.parentFile?.mkdirs()
        if (source.renameTo(target)) return
        if (source.isDirectory) {
            source.copyRecursively(target, overwrite = true)
            source.deleteRecursively()
        } else {
            source.copyTo(target, overwrite = true)
            source.delete()
        }
    }

    /** The persisted journal entry for a finished attempt (§8). */
    private fun SyncOutcome.toRecord(startedAt: Long, finishedAt: Long): SyncAttemptRecord =
        when (this) {
            is SyncOutcome.Success -> SyncAttemptRecord(
                startedAtMillis = startedAt,
                finishedAtMillis = finishedAt,
                result = SyncResult.SUCCESS,
                added = added,
                updated = updated,
                removed = removed,
            )
            is SyncOutcome.Failure -> SyncAttemptRecord(
                startedAtMillis = startedAt,
                finishedAtMillis = finishedAt,
                result = SyncResult.FAILURE,
                message = message,
            )
            // Unreachable: synchronize() never skips. Kept exhaustive.
            is SyncOutcome.Skipped -> SyncAttemptRecord(
                startedAtMillis = startedAt,
                finishedAtMillis = finishedAt,
                result = SyncResult.FAILURE,
                message = "synchronization skipped",
            )
        }

    private fun describe(e: Exception): String = when (e) {
        is ApiException ->
            "${e.javaClass.simpleName} API failure: ${e.message ?: "no detail"}"
        is ZipExtractionException -> e.message ?: "ZIP extraction failed"
        is SyncException -> e.message ?: "synchronization failed"
        else -> "${e.javaClass.simpleName}: ${e.message ?: "unexpected failure"}"
    }
}

/** The internal work plan of one attempt (§5 Phase B). */
internal class Work(
    val entries: List<ManifestEntry>,
    val required: List<ManifestEntry>,
    val placements: Map<String, Placement>,
    val addedCount: Int,
) {
    val updatedCount: Int = required.size - addedCount
}
