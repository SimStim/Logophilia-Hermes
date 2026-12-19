package eu.logophilia.hermes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import eu.logophilia.hermes.ui.HermesApp
import eu.logophilia.hermes.ui.theme.HermesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HermesApplication
        setContent {
            val themeMode by app.settingsStore.themeMode.collectAsState()
            val autoSyncOnStart by app.settingsStore.autoSyncOnStart.collectAsState()
            val darkTheme = themeMode.isDark(isSystemInDarkTheme())
            HermesTheme(darkTheme = darkTheme) {
                HermesApp(
                    coordinator = app.syncCoordinator,
                    contentLayout = app.contentLayout,
                    showAboutPopupOnStart = app.showAboutPopupOnStart,
                    themeMode = themeMode,
                    onThemeModeChange = app.settingsStore::setThemeMode,
                    autoSyncOnStart = autoSyncOnStart,
                    onAutoSyncOnStartChange = app.settingsStore::setAutoSyncOnStart,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // §4 trigger: application opened — armed once per process (see
        // SyncCoordinator.onOpen): later starts (overview, app switch,
        // screen off/on, rotation) don't attempt again. The coordinator
        // checks the Settings automatic-sync switch before requesting.
        (application as HermesApplication).syncCoordinator.onOpen()
    }
}
