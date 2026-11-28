package eu.logophilia.hermes.sync

/**
 * The persisted `lastSyncAttempt` timestamp (SPECIFICATION.md §2, §4) — the
 * only persisted synchronization state. It is written when an actual
 * synchronization attempt FINISHES (success or failure alike; 0.0.6 — the
 * cooldown then counts from the end of the last attempt, so a long attempt
 * on a slow connection cannot be followed by a new one without a gap) and
 * survives application restarts. Not even the outcome of the last attempt is
 * persisted; the only other persisted state in the app is the
 * greeting-renewed API key (§3.5, api/ApiKeyStore.kt).
 */
interface SyncStore {
    fun lastSyncAttemptMillis(): Long?
    fun writeLastSyncAttempt(millis: Long)
}
