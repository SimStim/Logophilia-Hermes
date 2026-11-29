package eu.logophilia.hermes.sync

import java.io.File

/**
 * One-time conversion of legacy `.hash` metadata to structured `.hermes`
 * sidecars (§6; §14). Called only after a **successful** synchronization:
 * at that point the vault matches the manifest and no item has been marked
 * off yet, so every converted sidecar starts at `sync=on`.
 *
 * Plain files get `<name>.hermes` beside them. Extracted archives get a
 * top-level `<basename>.hermes` carrying the marker's hash — the in-folder
 * marker stays while the directory exists (Phase B still reads it), but a
 * top-level copy is what survives if the directory is later removed by an
 * "off" marking. Items already carrying a `.hermes` sidecar are never
 * overwritten (a user's `sync=off` must win); the legacy copy is dropped.
 */
object SidecarMigration {

    private val markerPattern = Regex("[0-9a-f]{64}\\.hash")

    /** Returns the number of new `.hermes` sidecars created. */
    fun migrate(layout: ContentLayout): Int {
        var converted = 0
        for (dir in layout.categoryDirectories) {
            for (child in dir.listFiles().orEmpty()) {
                when {
                    child.isFile && child.name.endsWith(ContentLayout.LEGACY_SIDECAR_SUFFIX) -> {
                        val base = child.name.removeSuffix(ContentLayout.LEGACY_SIDECAR_SUFFIX)
                        val canonical = File(dir, base + ContentLayout.SIDECAR_SUFFIX)
                        val hash = Sidecar.read(child)?.hash
                        if (hash == null || !File(dir, base).exists()) continue // stray: Phase E decides
                        if (!canonical.exists()) {
                            Sidecar.write(canonical, hash, sync = true)
                            converted++
                        }
                        child.delete()
                    }
                    child.isDirectory -> {
                        val marker = child.listFiles().orEmpty()
                            .firstOrNull { markerPattern.matches(it.name) && it.isFile }
                            ?: continue
                        val hash = Sidecar.read(marker)?.hash ?: continue
                        val canonical = File(dir, child.name + ContentLayout.SIDECAR_SUFFIX)
                        if (!canonical.exists()) {
                            Sidecar.write(canonical, hash, sync = true)
                            converted++
                        }
                    }
                }
            }
        }
        return converted
    }
}
