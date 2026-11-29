package eu.logophilia.hermes.ui

import eu.logophilia.hermes.sync.Category
import eu.logophilia.hermes.sync.ContentLayout
import eu.logophilia.hermes.sync.Sidecar
import eu.logophilia.hermes.sync.readMetadataOrNull
import eu.logophilia.hermes.sync.sha256Of
import java.io.File

/**
 * The two storage-control actions of §14. Kept out of the composables so
 * the ordering is explicit and testable: the flag is written FIRST, then
 * the content is deleted. A failed deletion therefore leaves an inert
 * off-marked item (the engine skips it) rather than an unmarked file that
 * would be re-downloaded by accident.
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

    /** Flips the flag back on; the next sync redownloads the missing content. */
    fun syncOn(item: LibraryItem.MarkedItem) {
        val current = Sidecar.read(item.sidecar) ?: return
        Sidecar.write(item.sidecar, current.hash, sync = true)
    }
}
