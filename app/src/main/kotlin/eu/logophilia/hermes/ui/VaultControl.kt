package eu.logophilia.hermes.ui

import eu.logophilia.hermes.sync.Category
import eu.logophilia.hermes.sync.ContentLayout
import eu.logophilia.hermes.sync.Sidecar
import eu.logophilia.hermes.sync.readMetadataOrNull
import eu.logophilia.hermes.sync.sha256Of
import java.io.File

/**
 * The storage-control actions of §14. Kept out of the composables so the
 * ordering is explicit and testable: marking off writes the flag FIRST,
 * then deletes the content. A failed deletion therefore leaves an inert
 * off-marked item (the engine skips it) rather than an unmarked file that
 * would be re-downloaded by accident. Requesting or cancelling a retrieval
 * only flips the flag — neither starts any transfer; the engine does that
 * at the next synchronization.
 */
object VaultControl {

    private val markerPattern = Regex("[0-9a-f]{64}\\.hash")

    /** Writes `sync=off` into the item's sidecar, then removes its content. */
    fun markOff(layout: ContentLayout, category: Category, item: LibraryItem) {
        when (item) {
            is LibraryItem.FileItem -> {
                val sidecar = layout.sidecarOf(item.file)
                val hash = Sidecar.read(sidecar)?.hash
                    ?: layout.legacySidecarOf(item.file).readMetadataOrNull()
                    ?: sha256Of(item.file)
                Sidecar.write(sidecar, hash, sync = false)
                item.file.delete()
            }
            is LibraryItem.FolderItem -> {
                val sidecar = File(
                    layout.dirFor(category),
                    item.name + ContentLayout.SIDECAR_SUFFIX,
                )
                val hash = Sidecar.read(sidecar)?.hash
                    ?: item.directory.listFiles().orEmpty()
                        .firstOrNull { it.isFile && markerPattern.matches(it.name) }
                        ?.let { Sidecar.read(it)?.hash }
                    ?: return // no metadata: never mark an unknown folder off
                Sidecar.write(sidecar, hash, sync = false)
                item.directory.deleteRecursively()
            }
            is LibraryItem.MarkedItem -> {}
        }
    }

    /**
     * Flips the flag on; the Vault row turns cobalt and the next sync
     * redownloads the missing content. No immediate transfer (§14).
     */
    fun requestRetrieval(item: LibraryItem.MarkedItem) = setSync(item, sync = true)

    /**
     * Flips the flag back off while the content is still absent: the greyed
     * tombstone returns and the engine will not download the item. Cancelling
     * is only offered while no synchronization is running (§14).
     */
    fun cancelRetrieval(item: LibraryItem.MarkedItem) = setSync(item, sync = false)

    private fun setSync(item: LibraryItem.MarkedItem, sync: Boolean) {
        val current = Sidecar.read(item.sidecar) ?: return
        Sidecar.write(item.sidecar, current.hash, sync)
    }
}
