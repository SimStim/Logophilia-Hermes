package eu.logophilia.hermes.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Offline tests of the one-time legacy → `.hermes` conversion (§6, §14):
 * only after a successful sync, starting at sync=on, never overwriting a
 * flag the user already set, and copying archive markers OUT of the
 * extracted directory so the state survives removal of that directory.
 */
class SidecarMigrationTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val hash = "b".repeat(64)
    private val layout get() = ContentLayout(temp.root).also { it.createDirectories() }

    @Test
    fun `plain legacy sidecars become hermes with sync on`() {
        val vault = layout
        File(vault.books, "Book.epub").writeText("book")
        File(vault.books, "Book.epub.hash").writeText(hash)

        assertEquals(1, SidecarMigration.migrate(vault))

        assertEquals(
            Sidecar(hash, sync = true),
            Sidecar.read(File(vault.books, "Book.epub.hermes")),
        )
        assertFalse(File(vault.books, "Book.epub.hash").exists())
    }

    @Test
    fun `an existing hermes sidecar is never overwritten`() {
        val vault = layout
        File(vault.books, "Book.epub").writeText("book")
        File(vault.books, "Book.epub.hermes").apply { writeText("$hash\nsync=off\n") }
        File(vault.books, "Book.epub.hash").writeText(hash)

        assertEquals(0, SidecarMigration.migrate(vault))

        assertEquals(
            Sidecar(hash, sync = false),
            Sidecar.read(File(vault.books, "Book.epub.hermes")),
        )
        assertFalse(File(vault.books, "Book.epub.hash").exists())
    }

    @Test
    fun `archive markers are copied out to a top-level hermes sidecar`() {
        val vault = layout
        val album = File(vault.music, "Some OST").apply { mkdirs() }
        File(album, "$hash.hash").writeText(hash)

        assertEquals(1, SidecarMigration.migrate(vault))

        val tombstone = File(vault.music, "Some OST.hermes")
        assertEquals(Sidecar(hash, sync = true), Sidecar.read(tombstone))
        // The in-folder marker stays: Phase B still reads it while the
        // directory exists.
        assertTrue(File(album, "$hash.hash").isFile)
        // Idempotent: a second pass creates nothing.
        assertEquals(0, SidecarMigration.migrate(vault))
    }

    @Test
    fun `stray legacy sidecars are left for sync cleanup`() {
        val vault = layout
        File(vault.books, "Orphan.hash").writeText(hash)

        assertEquals(0, SidecarMigration.migrate(vault))

        assertTrue(File(vault.books, "Orphan.hash").isFile)
        assertFalse(File(vault.books, "Orphan.hermes").exists())
    }
}
