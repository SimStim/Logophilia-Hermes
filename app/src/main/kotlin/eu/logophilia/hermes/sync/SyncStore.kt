package eu.logophilia.hermes.sync

/**
 * The small persisted synchronization journal (SPECIFICATION.md §2, §4, §8):
 * the `lastSyncAttempt` timestamp that drives the cooldown, the record of the
 * last attempt, and the time of the last successful attempt. It survives
 * application restarts and holds no history — every attempt overwrites the
 * previous record. The timestamp is written when an actual synchronization
 * attempt FINISHES (success or failure alike; 0.0.6 — the cooldown then counts
 * from the end of the last attempt, so a long attempt on a slow connection
 * cannot be followed by a new one without a gap). The greeting-renewed API key
 * (§3.5, api/ApiKeyStore.kt) and the Settings preferences (§8,
 * ui/SettingsStore.kt) live in their own stores.
 */
interface SyncStore {

    fun lastSyncAttemptMillis(): Long?

    fun writeLastSyncAttempt(millis: Long)

    /**
     * §4: clears the persisted cooldown so the first start of a new version
     * verifies the vault at once (an update reset). The journal itself is
     * left intact.
     */
    fun clearLastSyncAttempt()

    /** The last attempt, or null before the first one and after a cleared store. */
    fun attemptRecord(): SyncAttemptRecord?

    fun writeAttemptRecord(record: SyncAttemptRecord)

    /** When the last attempt that succeeded finished, or null if none did. */
    fun lastSuccessMillis(): Long?

    fun writeLastSuccess(millis: Long)
}
