package eu.logophilia.hermes

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import eu.logophilia.hermes.api.LogophiliaApi
import eu.logophilia.hermes.api.SharedPreferencesApiKeyStore
import eu.logophilia.hermes.sync.ConnectivityManagerGate
import eu.logophilia.hermes.sync.ContentLayout
import eu.logophilia.hermes.sync.SharedPreferencesSyncStore
import eu.logophilia.hermes.sync.SyncCoordinator
import eu.logophilia.hermes.sync.SyncEngine
import eu.logophilia.hermes.sync.manifestEntryAllowedForBuild
import eu.logophilia.hermes.ui.SettingsStore

/**
 * Owns the application-wide synchronization machinery (SPECIFICATION.md §4):
 * the API client, the sync engine over the private content root, and the
 * coordinator that turns triggers into attempts.
 */
class HermesApplication : Application() {

    /** The private content root, shared by the engine and the UI (§6, §8). */
    val contentLayout: ContentLayout by lazy { ContentLayout(filesDir) }

    /** §2, §8: persisted theme and automatic-sync preferences ("hermes_settings"). */
    val settingsStore: SettingsStore by lazy { SettingsStore(this) }

    /**
     * §8: whether the About popup (full name, version, description, latest
     * features) should appear once this process reaches the UI. Detected in
     * [onCreate] — true cold starts only, never on waking, tab switches or
     * rotations — by comparing the stored version marker against the running
     * one; first installs have no marker yet, so they show it too. The
     * marker is written the moment the mismatch is found, so the popup
     * shows at most once per version.
     */
    var showAboutPopupOnStart: Boolean = false
        private set

    val syncCoordinator: SyncCoordinator by lazy {
        // The API client renews its key through the greeting (§3.5) and
        // persists every renewal immediately, so a server-side rotation
        // survives restarts without an app release.
        val api = LogophiliaApi(BuildConfig.API_KEY, keyStore = SharedPreferencesApiKeyStore(this))
        val gate = ConnectivityManagerGate(this)
        SyncCoordinator(
            engine = SyncEngine(
                client = api,
                layout = contentLayout,
                store = SharedPreferencesSyncStore(this),
                networkGate = gate,
                manifestFilter = { manifestEntryAllowedForBuild(it.name, BuildConfig.PLAY_BUILD) },
            ),
            networkGate = gate,
            greeting = { api.probeGreeting() },
            autoSyncEnabled = { settingsStore.autoSyncOnStart.value },
        )
    }

    override fun onCreate() {
        super.onCreate()
        // §8: the version marker lives in its own small store, next to the
        // API-key ("hermes_api"), sync ("hermes_sync") and settings
        // ("hermes_settings") stores. A mismatch
        // — an upgrade, or the absent marker of a first install — writes the
        // current version and flags the popup for this process's UI.
        val aboutPrefs = getSharedPreferences(ABOUT_PREFS_NAME, Context.MODE_PRIVATE)
        val versionChanged =
            aboutPrefs.getString(KEY_SHOWN_VERSION, null) != BuildConfig.VERSION_NAME
        if (versionChanged) {
            aboutPrefs.edit()
                .putString(KEY_SHOWN_VERSION, BuildConfig.VERSION_NAME)
                .apply()
            showAboutPopupOnStart = true
        }
        // §4: an upgrade drops the persisted cooldown once, so the first
        // start of this version verifies the vault against the server at
        // once instead of inheriting a cooldown that the previous version
        // started. The journal is left alone. The second condition covers an
        // installation upgraded from a build that predates the journal when
        // the version marker already matches — without it, a rebuilt
        // same-version artifact would not trigger the check on that device.
        val syncStore = SharedPreferencesSyncStore(this)
        if (
            versionChanged ||
            (syncStore.attemptRecord() == null && syncStore.lastSyncAttemptMillis() != null)
        ) {
            syncStore.clearLastSyncAttempt()
        }
        // §4 trigger: a qualifying network becomes available while the
        // application is running. The engine's gate and cooldown decide
        // whether an attempt actually happens.
        getSystemService(ConnectivityManager::class.java)
            ?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    syncCoordinator.onNetworkAvailable()
                }
            })
    }

    private companion object {
        const val ABOUT_PREFS_NAME = "hermes_about"
        const val KEY_SHOWN_VERSION = "shown_version"
    }
}
