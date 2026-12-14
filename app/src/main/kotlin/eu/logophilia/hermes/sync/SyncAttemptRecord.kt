package eu.logophilia.hermes.sync

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** The result of a finished attempt; a null result means it never finished. */
@Serializable
enum class SyncResult {
    SUCCESS,
    FAILURE,
}

/**
 * The journal of the last synchronization attempt (§8), persisted so the
 * sync popup can report what happened after a restart. Only one record is
 * kept: every attempt overwrites the previous one, and there is deliberately
 * no history. A record with `result == null` and no `finishedAtMillis` is an
 * attempt that never finished (the process was killed); [normalized] turns it
 * into a failure at the next start.
 */
@Serializable
data class SyncAttemptRecord(
    val startedAtMillis: Long,
    val finishedAtMillis: Long? = null,
    val result: SyncResult? = null,
    val added: Int = 0,
    val updated: Int = 0,
    val removed: Int = 0,
    val message: String? = null,
)

/**
 * Live file-level progress of a running attempt (§8): how many required
 * files have been committed so far, how many are required in total, and the
 * file currently being downloaded (null between files and during the final
 * cleanup). The total is only known once the manifest has been planned.
 */
data class SyncProgress(
    val done: Int,
    val total: Int,
    val current: String? = null,
)

/** The error detail an unfinished attempt reports at the next start (§8). */
internal const val ATTEMPT_DID_NOT_FINISH_MESSAGE =
    "The synchronization did not finish because the app was closed"

/**
 * A record left unfinished by a killed process is a failed attempt (§8): the
 * vault may be incomplete, so it must never read as complete. The finish time
 * is the start — the only time the record knows — and the next attempt
 * overwrites the record anyway.
 */
internal fun SyncAttemptRecord.normalized(): SyncAttemptRecord =
    if (finishedAtMillis == null) {
        copy(
            finishedAtMillis = startedAtMillis,
            result = SyncResult.FAILURE,
            message = ATTEMPT_DID_NOT_FINISH_MESSAGE,
        )
    } else {
        this
    }

/**
 * The outcome view of a persisted record: it seeds the glyph, the counts and
 * the error card after a restart, exactly as a live outcome would.
 */
internal fun SyncAttemptRecord.toOutcome(): SyncOutcome = when (result) {
    SyncResult.SUCCESS -> SyncOutcome.Success(added = added, updated = updated, removed = removed)
    SyncResult.FAILURE -> SyncOutcome.Failure(message ?: "synchronization failed")
    null -> SyncOutcome.Failure(ATTEMPT_DID_NOT_FINISH_MESSAGE)
}

/** JSON round-trip for the single persisted attempt record in `hermes_sync`. */
internal object SyncRecordCodec {

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(record: SyncAttemptRecord): String = json.encodeToString(record)

    /** A corrupted or unreadable value is treated as no record at all. */
    fun decode(raw: String): SyncAttemptRecord? =
        try {
            json.decodeFromString<SyncAttemptRecord>(raw)
        } catch (_: Exception) {
            null
        }
}
