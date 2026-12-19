package eu.logophilia.hermes.sync

/**
 * §10 distribution policy: the Play Store build never requests app packages.
 * The manifest is filtered after validation and before planning, so Play
 * builds ignore every `.apk` entry (case-insensitive) and normal cleanup
 * removes any package already present in the vault on the next successful
 * sync. The website build keeps the self-update channel unchanged.
 */
fun manifestEntryAllowedForBuild(name: String, playBuild: Boolean): Boolean =
    !playBuild || !name.endsWith(".apk", ignoreCase = true)
