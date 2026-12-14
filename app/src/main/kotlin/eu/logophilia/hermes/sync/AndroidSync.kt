package eu.logophilia.hermes.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build

/**
 * The persisted synchronization journal in SharedPreferences: the
 * `lastSyncAttempt` timestamp (§4), the last attempt record and the last
 * success time (§8). Together with the API-key store (§3.5) this is all the
 * persisted state in the application (SPECIFICATION.md §2).
 */
class SharedPreferencesSyncStore(context: Context) : SyncStore {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun lastSyncAttemptMillis(): Long? =
        if (prefs.contains(KEY_LAST_SYNC_ATTEMPT)) {
            prefs.getLong(KEY_LAST_SYNC_ATTEMPT, 0L)
        } else {
            null
        }

    override fun writeLastSyncAttempt(millis: Long) {
        prefs.edit().putLong(KEY_LAST_SYNC_ATTEMPT, millis).apply()
    }

    override fun clearLastSyncAttempt() {
        prefs.edit().remove(KEY_LAST_SYNC_ATTEMPT).apply()
    }

    override fun attemptRecord(): SyncAttemptRecord? =
        prefs.getString(KEY_ATTEMPT_RECORD, null)?.let(SyncRecordCodec::decode)

    override fun writeAttemptRecord(record: SyncAttemptRecord) {
        prefs.edit().putString(KEY_ATTEMPT_RECORD, SyncRecordCodec.encode(record)).apply()
    }

    override fun lastSuccessMillis(): Long? =
        if (prefs.contains(KEY_LAST_SUCCESS)) {
            prefs.getLong(KEY_LAST_SUCCESS, 0L)
        } else {
            null
        }

    override fun writeLastSuccess(millis: Long) {
        prefs.edit().putLong(KEY_LAST_SUCCESS, millis).apply()
    }

    private companion object {
        const val PREFS_NAME = "hermes_sync"
        const val KEY_LAST_SYNC_ATTEMPT = "lastSyncAttempt"
        const val KEY_LAST_SUCCESS = "lastSuccess"
        const val KEY_ATTEMPT_RECORD = "attemptRecord"
    }
}

/**
 * §4 Network gate: the active network must report NET_CAPABILITY_VALIDATED and
 * either NET_CAPABILITY_NOT_METERED or — API 30+ — the equally never-billing
 * NET_CAPABILITY_TEMPORARILY_NOT_METERED. Nothing is ever downloaded over a
 * metered connection. Because a "temporarily not metered" network may flip
 * back to metered mid-transfer, the gate is re-checked before every file
 * commit (§5 Phase C).
 * Accepted limitation (§4): a hotspot fed by someone else's mobile data still
 * appears unmetered; no finer client-side signal exists.
 */
class ConnectivityManagerGate(context: Context) : () -> Boolean {

    private val connectivity =
        context.applicationContext.getSystemService(ConnectivityManager::class.java)

    override fun invoke(): Boolean {
        val network = connectivity?.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
            (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    capabilities.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_TEMPORARILY_NOT_METERED,
                    )
                )
    }
}
