package eu.logophilia.hermes.ui.theme

/** The app's three theme choices; [SYSTEM] follows the device setting. */
enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM;

    /** Whether this choice renders dark for a given device setting. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        LIGHT -> false
        DARK -> true
        SYSTEM -> systemDark
    }
}

/** Parses the stored preference; absent or unknown values fall back to [ThemeMode.SYSTEM]. */
internal fun parseThemeMode(stored: String?): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name == stored } ?: ThemeMode.SYSTEM
