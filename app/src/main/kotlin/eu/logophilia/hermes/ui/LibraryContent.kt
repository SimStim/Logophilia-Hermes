package eu.logophilia.hermes.ui

import eu.logophilia.hermes.sync.Category
import eu.logophilia.hermes.sync.ContentLayout
import eu.logophilia.hermes.sync.Sidecar
import java.io.File

/**
 * One browsable item in the Library (§8): either a plain openable file or a
 * browsable directory. The listing is hierarchical — each extracted archive
 * appears at the top level as a single item named after the archive basename
 * without ".zip"; tapping it lists what it contains. Subdirectories inside an
 * archive are browsed the same way, one tap per level, and every display name
 * is the bare file-system name — user-facing text never contains "/" (§8).
 */
sealed interface LibraryItem {

    /** The display name: the bare file or directory name, never a path. */
    val name: String

    /**
     * Modification time driving "recently added" (§8 Home). For folders this
     * is the directory's own timestamp (§8: no added dates are stored anywhere).
     */
    val lastModified: Long

    /** A plain file, openable by an external application (§7). */
    data class FileItem(override val name: String, val file: File) : LibraryItem {
        override val lastModified: Long get() = file.lastModified()
    }

    /**
     * A marked-off item: still officially in the vault (its manifest name is
     * current) but removed from private storage to save space (§14). It has
     * no file to open or export — the only action is switching sync back on.
     */
    data class MarkedItem(
        override val name: String,
        val sidecar: File,
        /**
         * The sidecar already says `sync=on` while the content is still
         * absent: the user asked for a retrieval (§14) and the next sync
         * will redownload the item. The Vault paints this tombstone in
         * cobalt and offers "Cancel retrieval"; a plain off-marked one
         * stays greyed and offers "Retrieve". Recorded when the listing is
         * read off the main thread, never re-read during composition.
         */
        val awaitingRetrieval: Boolean = false,
    ) : LibraryItem {
        override val lastModified: Long get() = sidecar.lastModified()
    }

    /**
     * A browsable directory: an extracted archive at the top level, or a
     * subdirectory inside one (§8 Library). Tapping it lists its contents.
     */
    data class FolderItem(override val name: String, val directory: File) : LibraryItem {
        override val lastModified: Long get() = directory.lastModified()
    }
}

/**
 * Maps the synchronized content directories to what the Library and Home
 * screens show (§8). The top level of each category lists plain files and one
 * item per extracted archive; browsing lists immediate children only, so deep
 * nesting simply costs one tap per level.
 *
 * Internal metadata is never listed (§6, §11: 24): a `<name>.hash` sidecar is
 * hidden while its file exists beside it, and ZIP markers (`<sha256>.hash`
 * inside archive directories) are never shown.
 */
object LibraryContent {

    /** A ZIP marker is named after a 64-character lowercase hex checksum. */
    private val markerPattern = Regex("[0-9a-f]{64}\\.hash")

    /**
     * The Library's top level (§8): plain files appear as items, and each
     * extracted archive appears as a single item named after the archive
     * basename without ".zip".
     */
    fun topLevel(layout: ContentLayout, category: Category): List<LibraryItem> {
        val root = layout.dirFor(category)
        return root.listFiles().orEmpty()
            .mapNotNull { child ->
                // §14: off-marked and awaiting-retrieval tombstones are items
                // in their own right, always shown with the .hermes suffix
                // stripped. The flag is read here, off the main thread, and
                // recorded on the item for the Vault to paint (grey or
                // cobalt) and to pick its menu action.
                val marked = markedItemOrNull(child)
                when {
                    marked != null -> marked
                    isInternalMetadata(child) -> null
                    child.isDirectory -> LibraryItem.FolderItem(name = child.name, directory = child)
                    else -> LibraryItem.FileItem(name = child.name, file = child)
                }
            }
            .sortedBy { it.name.lowercase() }
    }

    /**
     * A canonical sidecar with `sync=off`, or with no content beside it, is a
     * tombstone row (§14). The latter includes a retrieval the user has just
     * requested: the flag is on, so [LibraryItem.MarkedItem.awaitingRetrieval]
     * is true and the Vault can give visible feedback until the content
     * returns. A sidecar with its content present and the flag on stays
     * hidden as ordinary metadata.
     */
    private fun markedItemOrNull(file: File): LibraryItem.MarkedItem? {
        if (!file.isFile || !file.name.endsWith(ContentLayout.SIDECAR_SUFFIX)) return null
        val base = File(file.parentFile, file.name.removeSuffix(ContentLayout.SIDECAR_SUFFIX))
        val sync = Sidecar.read(file)?.sync
        if (sync != false && base.exists()) return null
        return LibraryItem.MarkedItem(
            name = file.name.removeSuffix(ContentLayout.SIDECAR_SUFFIX),
            sidecar = file,
            awaitingRetrieval = sync == true,
        )
    }

    /**
     * What a browsed directory contains (§8 Library): its immediate children,
     * each named with the bare file-system name — never a path. Tapping a
     * contained file opens it (§7); tapping a contained directory lists it
     * the same way, so nesting costs one tap per level.
     */
    fun contents(directory: File): List<LibraryItem> =
        directory.listFiles().orEmpty()
            .filter { !isInternalMetadata(it) }
            .map {
                if (it.isDirectory) {
                    LibraryItem.FolderItem(name = it.name, directory = it)
                } else {
                    LibraryItem.FileItem(name = it.name, file = it)
                }
            }
            .sortedBy { it.name.lowercase() }

    /**
     * One level up from a browsed directory, or null when it already is the
     * category's top level (the "Back" affordance, §8 Library).
     */
    fun parent(of: LibraryItem.FolderItem, layout: ContentLayout, category: Category): LibraryItem.FolderItem? {
        val parent = of.directory.parentFile ?: return null
        val root = layout.dirFor(category)
        if (parent.path != root.path) return LibraryItem.FolderItem(parent.name, parent)
        return null
    }

    internal fun isInternalMetadata(file: File): Boolean {
        if (!file.isFile) return false // a browsable directory is never metadata
        val canonical = file.name.endsWith(ContentLayout.SIDECAR_SUFFIX)
        val legacy = file.name.endsWith(ContentLayout.LEGACY_SIDECAR_SUFFIX)
        if (!canonical && !legacy) return false
        if (markerPattern.matches(file.name)) return true // ZIP marker
        // A sidecar is hidden while its file/directory exists beside it; a
        // manifest file that itself ends in a metadata suffix (no sibling
        // base) stays visible.
        val base = if (canonical) {
            file.name.removeSuffix(ContentLayout.SIDECAR_SUFFIX)
        } else {
            file.name.removeSuffix(ContentLayout.LEGACY_SIDECAR_SUFFIX)
        }
        return File(file.parentFile, base).exists()
    }

    /** Home screen counts (§8): books, albums (extracted OSTs), documents, other. */
    data class Counts(val books: Int, val albums: Int, val documents: Int, val other: Int)

    fun counts(layout: ContentLayout): Counts = Counts(
        books = topLevel(layout, Category.Books).size,
        albums = layout.music.listFiles().orEmpty().count { it.isDirectory },
        documents = topLevel(layout, Category.Documents).size,
        other = topLevel(layout, Category.Other).size,
    )

    /**
     * Recently added, derived from modification times, newest first (§8 Home).
     * Top-level items only: a new OST album appears once, never as its inner
     * files, and archive items use the extracted directory's own timestamp.
     * The default count is the `HOME_RECENT_LIMIT` knob in [UiConfig].
     */
    fun recent(
        layout: ContentLayout,
        limit: Int = UiConfig.HOME_RECENT_LIMIT,
    ): List<Pair<Category, LibraryItem>> =
        Category.entries.flatMap { category ->
            topLevel(layout, category).map { category to it }
        }
            .sortedByDescending { it.second.lastModified }
            .take(limit)
}
