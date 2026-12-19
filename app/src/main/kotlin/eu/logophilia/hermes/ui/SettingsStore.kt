package eu.logophilia.hermes.ui

import android.content.Context
import eu.logophilia.hermes.ui.theme.ThemeMode
import eu.logophilia.hermes.ui.theme.parseThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Parses the stored automatic-sync flag; an absent value defaults to on. */
internal fun parseAutoSyncOnStart(stored: Boolean?): Boolean = stored ?: true

/**
 * The app's persisted user preferences (SPECIFICATION.md §2, §8): the
 * Light/Dark/System theme choice and the automatic-sync-on-start switch
 * (default on). Backed by a private SharedPreferences file
 * ("hermes_settings") and exposed as StateFlows so the app theme, Settings
 * page and sync triggers react at once.
 */
class SettingsStore(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val mutableThemeMode = MutableStateFlow(parseThemeMode(prefs.getString(KEY_THEME, null)))

    val themeMode: StateFlow<ThemeMode> = mutableThemeMode.asStateFlow()

    private val mutableAutoSyncOnStart = MutableStateFlow(
        parseAutoSyncOnStart(
            if (prefs.contains(KEY_AUTO_SYNC_ON_START)) {
                prefs.getBoolean(KEY_AUTO_SYNC_ON_START, true)
            } else {
                null
            },
        ),
    )

    val autoSyncOnStart: StateFlow<Boolean> = mutableAutoSyncOnStart.asStateFlow()

    fun setThemeMode(themeMode: ThemeMode) {
        if (themeMode == mutableThemeMode.value) return
        mutableThemeMode.value = themeMode
        prefs.edit().putString(KEY_THEME, themeMode.name).apply()
    }

    fun setAutoSyncOnStart(enabled: Boolean) {
        if (enabled == mutableAutoSyncOnStart.value) return
        mutableAutoSyncOnStart.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_SYNC_ON_START, enabled).apply()
    }

    private companion object {
        const val PREFS_NAME = "hermes_settings"
        const val KEY_THEME = "theme"
        const val KEY_AUTO_SYNC_ON_START = "auto_sync_on_start"
    }
}
