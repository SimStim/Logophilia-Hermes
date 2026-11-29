package eu.logophilia.hermes.ui

import eu.logophilia.hermes.sync.Category
import eu.logophilia.hermes.sync.ContentLayout
import eu.logophilia.hermes.sync.Sidecar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Offline tests of §14's two storage-control actions and their ordering. */
class VaultControlTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val hash = "c".repeat(64)
    private val layout get() = ContentLayout(temp.root).also { it.createDirectories() }

    @Test
    fun `marking a file off writes the flag before deleting the content`() {
        val vault = layout
        val file = File(vault.books, "Book.epub").apply { writeText("book") }
        Sidecar.write(File(vault.books, "Book.epub.hermes"), hash)

        VaultControl.markOff(vault, Category.Books, LibraryItem.FileItem("Book.epub", file))

        assertFalse(file.exists())
        assertEquals(
            Sidecar(hash, sync = false),
            Sidecar.read(File(vault.books, "Book.epub.hermes")),
        )
    }

    @Test
    fun `marking an album off preserves the marker hash in its tombstone`() {
        val vault = layout
        val album = File(vault.music, "Some OST").apply { mkdirs() }
        File(album, "$hash.hash").writeText(hash)

        VaultControl.markOff(vault, Category.Music, LibraryItem.FolderItem("Some OST", album))

        assertFalse(album.exists())
        assertEquals(Sidecar(hash, sync = false), Sidecar.read(File(vault.music, "Some OST.hermes")))
    }

    @Test
    fun `requesting a retrieval only flips the flag`() {
        val vault = layout
        val sidecar = File(vault.other, "App.apk.hermes")
        Sidecar.write(sidecar, hash, sync = false)

        VaultControl.requestRetrieval(LibraryItem.MarkedItem("App.apk", sidecar))

        assertEquals(Sidecar(hash, sync = true), Sidecar.read(sidecar))
        assertFalse(File(vault.other, "App.apk").exists()) // no immediate download
    }

    @Test
    fun `cancelling a retrieval flips the flag back off`() {
        val vault = layout
        val sidecar = File(vault.other, "App.apk.hermes")
        Sidecar.write(sidecar, hash, sync = true)

        VaultControl.cancelRetrieval(
            LibraryItem.MarkedItem("App.apk", sidecar, awaitingRetrieval = true),
        )

        assertEquals(Sidecar(hash, sync = false), Sidecar.read(sidecar))
        assertFalse(File(vault.other, "App.apk").exists())
    }

    @Test
    fun `flipping the flag changes the vault row between grey and cobalt`() {
        val vault = layout.also { it.createDirectories() }
        val sidecar = File(vault.other, "App.apk.hermes")
        Sidecar.write(sidecar, hash, sync = false)

        fun row() = LibraryContent.topLevel(vault, Category.Other)
            .single() as LibraryItem.MarkedItem

        assertFalse(row().awaitingRetrieval) // off-marked: grey, "Retrieve"
        VaultControl.requestRetrieval(row())
        assertTrue(row().awaitingRetrieval) // pending: cobalt, "Cancel retrieval"
        VaultControl.cancelRetrieval(row())
        assertFalse(row().awaitingRetrieval) // back to grey and off
        assertEquals(Sidecar(hash, sync = false), Sidecar.read(sidecar))
    }
}
