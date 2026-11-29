package eu.logophilia.hermes.ui

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.IOException

/**
 * Copies vault content into user-chosen storage (SPECIFICATION.md §13).
 *
 * The plan is pure and unit-tested: it walks what the Library lists —
 * [LibraryContent]'s filter is the single source for what is content and
 * what is bookkeeping (sidecars, ZIP markers are never copied) — and
 * produces every file with its destination-relative path, so a folder
 * exports with its structure intact and bundled playlists resolve in user
 * land. The execution writes through the system folder picker's tree URI
 * (Storage Access Framework): no permissions, no remembered destinations —
 * the user chooses the location for every copy (§13).
 *
 * Copies are idempotent like the sync engine (§5): a file that already
 * exists at the destination is skipped, so an interrupted copy completes
 * on the next tap to the same destination.
 */
object Exporter {

    /** One file to copy: the vault source and its destination-relative path. */
    data class PlannedFile(val source: File, val relativePath: List<String>)

    /** The copy plan for a Library item: one file, or a folder's whole content. */
    fun plan(item: LibraryItem): List<PlannedFile> = when (item) {
        is LibraryItem.FileItem -> listOf(PlannedFile(item.file, listOf(item.name)))
        is LibraryItem.FolderItem -> planFolder(item.directory, listOf(item.name))
    }

    private fun planFolder(directory: File, prefix: List<String>): List<PlannedFile> =
        directory.listFiles().orEmpty()
            .filter { !LibraryContent.isInternalMetadata(it) }
            .sortedBy { it.name.lowercase() }
            .flatMap { child ->
                if (child.isDirectory) planFolder(child, prefix + child.name)
                else listOf(PlannedFile(child, prefix + child.name))
            }

    /** How far a running copy has come: files finished and the current one. */
    data class Progress(val done: Int, val total: Int, val current: String)

    /** The end state of a copy (§13). */
    sealed interface Outcome {
        data class Success(val copied: Int, val alreadyThere: Int) : Outcome
        data class Failure(val message: String) : Outcome
    }

    /**
     * Executes a plan under the folder the user picked (§13). Reports
     * progress per file; skips files that already exist there.
     */
    fun execute(
        context: Context,
        treeUri: Uri,
        plan: List<PlannedFile>,
        onProgress: (Progress) -> Unit,
    ): Outcome {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: return Outcome.Failure("destination unavailable")
        var copied = 0
        var alreadyThere = 0
        try {
            plan.forEachIndexed { index, planned ->
                onProgress(Progress(done = index, total = plan.size, current = planned.source.name))
                val parent = planned.relativePath.dropLast(1).fold(root) { dir, name ->
                    findOrCreateDirectory(dir, name)
                }
                val name = planned.relativePath.last()
                if (parent.findFile(name) != null) {
                    alreadyThere++ // idempotent: existing files are never re-copied
                } else {
                    val document = parent.createFile(
                        OpenWith.mimeType(planned.source.name),
                        name,
                    ) ?: throw IOException("cannot create $name")
                    planned.source.inputStream().use { input ->
                        document.uri.let { uri ->
                            context.contentResolver.openOutputStream(uri)
                        }?.use { output ->
                            input.copyTo(output)
                        } ?: throw IOException("cannot open $name for writing")
                    }
                    copied++
                }
            }
        } catch (e: Exception) {
            return Outcome.Failure(e.message ?: e.javaClass.simpleName)
        }
        return Outcome.Success(copied = copied, alreadyThere = alreadyThere)
    }

    private fun findOrCreateDirectory(parent: DocumentFile, name: String): DocumentFile =
        parent.findFile(name)?.let { found ->
            if (found.isDirectory) found else throw IOException("$name is not a folder")
        } ?: parent.createDirectory(name)
            ?: throw IOException("cannot create folder $name")
}
