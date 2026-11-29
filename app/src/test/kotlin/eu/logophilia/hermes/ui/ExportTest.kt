package eu.logophilia.hermes.ui

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Offline tests of the export copy plan (§13): what leaves the vault is
 * exactly what the Library lists — content only, bookkeeping never — with
 * the destination-relative structure intact, so a copied album folder keeps
 * its nested layout and bundled playlists resolve in user land. The plan for
 * a plain file is that file alone. (The SAF execution itself is verified on
 * the device; the plan is the testable intelligence.)
 */
class ExportTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `a folder plans its whole content with relative paths`() {
        val album = File(temp.root, "1Q2026 OST").apply { mkdirs() }
        val side = File(album, "disc 1").apply { mkdirs() }
        File(side, "a.opus").writeText("a")
        File(album, "b.opus").writeText("b")

        val plan = Exporter.plan(LibraryItem.FolderItem("1Q2026 OST", album))

        assertEquals(
            listOf(
                listOf("1Q2026 OST", "b.opus"),
                listOf("1Q2026 OST", "disc 1", "a.opus"),
            ),
            plan.map { it.relativePath },
        )
        assertEquals(
            listOf(File(album, "b.opus"), File(side, "a.opus")),
            plan.map { it.source },
        )
    }

    @Test
    fun `bookkeeping is never planned`() {
        val album = File(temp.root, "OST").apply { mkdirs() }
        val nested = File(album, "d").apply { mkdirs() }
        // A sidecar is hidden while its file exists beside it:
        File(nested, "t.opus").writeText("t")
        File(nested, "t.opus.hash").writeText("h")
        // A ZIP marker (64-hex .hash inside the archive directory) is never
        // listed:
        File(album, "a".repeat(64) + ".hash").writeText("m")
        // A manifest-like .hash with no sibling base stays visible (the
        // listing keeps it), so the plan keeps it too:
        File(album, "orphan.hash").writeText("o")

        val plan = Exporter.plan(LibraryItem.FolderItem("OST", album))

        assertEquals(
            listOf(
                listOf("OST", "d", "t.opus"),
                listOf("OST", "orphan.hash"),
            ),
            plan.map { it.relativePath },
        )
    }

    @Test
    fun `a file plans itself alone`() {
        val epub = File(temp.root, "Book.epub").apply { writeText("x") }

        val plan = Exporter.plan(LibraryItem.FileItem("Book.epub", epub))

        assertEquals(listOf("Book.epub"), plan.single().relativePath)
        assertEquals(epub, plan.single().source)
    }

    @Test
    fun `empty folders plan nothing`() {
        val album = File(temp.root, "Empty").apply { mkdirs() }

        val plan = Exporter.plan(LibraryItem.FolderItem("Empty", album))

        assertEquals(emptyList<String>(), plan.map { it.relativePath })
    }
}
