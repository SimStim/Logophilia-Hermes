package eu.logophilia.hermes.sync

import java.io.File
import java.io.IOException

/**
 * A local metadata sidecar (§6; later §14): the content hash plus the user's
 * sync preference. The canonical name is `<name>.hermes`; a legacy one-line
 * `<name>.hash` file is read as `[hash, sync = on]`, so upgrading changes no
 * behaviour until a `.hermes` sidecar exists for that item.
 *
 * Corrupt metadata behaves as missing metadata: the entry is treated as not
 * current and re-fetched (§5 Phase B). Unknown trailing lines are ignored —
 * only `sync=off` turns synchronization off.
 */
data class Sidecar(val hash: String, val sync: Boolean = true) {

    companion object {
        const val SYNC_ON = "sync=on"
        const val SYNC_OFF = "sync=off"
        private val HASH_PATTERN = Regex("[0-9a-f]{64}")

        fun read(file: File): Sidecar? {
            if (!file.isFile || file.length() > ContentLayout.MAX_METADATA_BYTES) return null
            val lines = try {
                file.readText().lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
            } catch (_: Exception) {
                return null
            }
            val hash = lines.firstOrNull() ?: return null
            if (!HASH_PATTERN.matches(hash)) return null
            return Sidecar(
                hash = hash,
                sync = lines.getOrNull(1) != SYNC_OFF,
            )
        }

        /** Writes via a sibling temp + rename, so a crash cannot leave a half line. */
        fun write(file: File, hash: String, sync: Boolean = true) {
            val temp = File(file.parentFile, file.name + ".tmp")
            try {
                temp.writeText("$hash\n${if (sync) SYNC_ON else SYNC_OFF}\n")
                if (!temp.renameTo(file)) throw IOException("cannot replace ${file.name}")
            } finally {
                if (temp.exists()) temp.delete()
            }
        }
    }
}
