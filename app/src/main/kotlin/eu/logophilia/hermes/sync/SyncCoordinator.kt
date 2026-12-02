package eu.logophilia.hermes.sync

import android.util.Log
import eu.logophilia.hermes.api.GreetingResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

/**
 * The Wi-Fi indicator states (§8): neutral only before the very first probe,
 * red without any request when no validated unmetered network exists, amber
 * when the greeting failed on an unmetered network, green on success.
 */
enum class WifiIndicator { NEUTRAL, RED, AMBER, GREEN }

/**
 * Observable synchronization status, shown by the Sync screen and the status
 * indicators (§8). Only in-memory state: sync status is never persisted (§2).
 */
data class SyncStatus(
    val running: Boolean = false,
    val phase: SyncPhase? = null,
    val lastOutcome: SyncOutcome? = null,
)

/**
 * Runs the blocking [SyncEngine] on a single background thread, probes the
 * server on the §4 trigger events, and exposes [SyncStatus] and the Wi-Fi
 * indicator state. Implements the §4 triggers:
 *
 * - application opened, once per process: returning from the overview or
 *   another app, a screen off/on, or a rotation (which recreates the
 *   activity, not the process) does not attempt again (§4 Triggers),
 * - a network became available while the application is running (§4),
 * - manual synchronization, which obeys the same cooldown (§4).
 *
 * The engine enforces the gate, the cooldown and single-flight, so a burst
 * of trigger events results in at most one attempt and harmless skips.
 */
class SyncCoordinator(
    private val engine: SyncEngine,
    private val networkGate: () -> Boolean,
    private val greeting: () -> GreetingResult,
) {

    private val executor =
        Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "hermes-sync").apply { isDaemon = true } }

    private val mutableStatus = MutableStateFlow(SyncStatus())

    /** Current synchronization status, for the UI (§8). */
    val status: StateFlow<SyncStatus> = mutableStatus.asStateFlow()

    private val mutableWifi = MutableStateFlow(WifiIndicator.NEUTRAL)

    /** Wi-Fi indicator state (§8), probed on the §4 trigger events. */
    val wifi: StateFlow<WifiIndicator> = mutableWifi.asStateFlow()

    private val mutableWifiDetail = MutableStateFlow<GreetingResult?>(null)

    /** The greeting result behind the current Wi-Fi indicator, for the detail popup. */
    val wifiDetail: StateFlow<GreetingResult?> = mutableWifiDetail.asStateFlow()

    init {
        engine.phaseListener = { phase ->
            mutableStatus.value = mutableStatus.value.copy(phase = phase)
        }
    }

    /**
     * §4: the application-open trigger is armed once per process. Returning
     * from the overview or another app, a screen off/on, or a rotation —
     * which recreates the activity, not the process — must not attempt
     * again; a process killed in the background relaunches armed, so a
     * relaunch reads as an open.
     */
    private var openTriggerArmed = true

    /** §4 trigger: application opened, once per process (see [openTriggerArmed]). */
    fun onOpen() {
        if (!openTriggerArmed) return
        openTriggerArmed = false
        request()
    }

    /** §4 trigger: a qualifying network became available while running. */
    fun onNetworkAvailable() = request()

    /** §4: manual synchronization obeys the same cooldown. */
    fun requestSync() = request()

    /** Last attempt time from the persisted store (§8 Sync screen). */
    fun lastSyncAttemptMillis(): Long? = engine.lastSyncAttemptMillis()

    /** Milliseconds until manual synchronization becomes possible again. */
    fun cooldownRemainingMillis(): Long = engine.cooldownRemainingMillis()

    private fun request() {
        // §8: a new request shows the blue "waiting for the server" state at
        // once. The phase of a previous attempt must not leak into it — the
        // stale COMMITTING value otherwise paints the symbol green for a
        // moment before the engine signals the manifest request. A trigger
        // arriving while an attempt runs leaves the in-flight phase alone.
        // The manifest response ends the blue state: only then does content
        // flow and the symbol start spinning (§8 Status indicators).
        mutableStatus.update { current ->
            if (current.running) {
                current
            } else {
                current.copy(running = true, phase = SyncPhase.MANIFEST_REQUESTED)
            }
        }
        executor.execute {
            // §8: the probe runs on the trigger events of §4 and is
            // independent of the sync cooldown.
            probeWifi()
            val outcome = try {
                engine.attempt()
            } catch (t: Throwable) {
                // The engine converts Exception into Failure itself; this is
                // a last resort so the status can never be left stuck.
                SyncOutcome.Failure("Unexpected failure: ${t.javaClass.simpleName}: ${t.message ?: ""}")
            }
            mutableStatus.value = SyncStatus(
                running = false,
                phase = null,
                // A skipped attempt is no attempt (§4): the indicator keeps
                // its previous real outcome (§8 has no skipped state).
                lastOutcome = if (outcome is SyncOutcome.Skipped) {
                    mutableStatus.value.lastOutcome
                } else {
                    outcome
                },
            )
            // One concise line per attempt; never any API key material (§3).
            Log.i(TAG, "sync outcome: $outcome")
        }
    }

    /**
     * §8 Wi-Fi indicator: red without sending anything when no validated
     * unmetered network exists; otherwise the greeting decides green/amber.
     * Server reachability is never synthesized from synchronization requests.
     */
    private fun probeWifi() {
        if (!networkGate()) {
            mutableWifi.value = WifiIndicator.RED
            return
        }
        val result = greeting()
        mutableWifi.value = when (result) {
            GreetingResult.SUCCESS -> WifiIndicator.GREEN
            else -> WifiIndicator.AMBER
        }
        mutableWifiDetail.value = result
    }

    private companion object {
        const val TAG = "hermes-sync"
    }
}
