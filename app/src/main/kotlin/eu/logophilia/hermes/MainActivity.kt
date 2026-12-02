package eu.logophilia.hermes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import eu.logophilia.hermes.ui.HermesApp
import eu.logophilia.hermes.ui.theme.HermesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HermesApplication
        setContent {
            HermesTheme {
                HermesApp(
                    app.syncCoordinator,
                    app.contentLayout,
                    showAboutPopupOnStart = app.showAboutPopupOnStart,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // §4 trigger: application opened — armed once per process (see
        // SyncCoordinator.onOpen): later starts (overview, app switch,
        // screen off/on, rotation) don't attempt again.
        (application as HermesApplication).syncCoordinator.onOpen()
    }
}
