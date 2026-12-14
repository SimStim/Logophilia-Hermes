package eu.logophilia.hermes.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The persisted attempt journal: JSON round-trip and interrupted-attempt recovery (§8). */
class SyncAttemptRecordTest {

    @Test
    fun `a record survives a JSON round trip`() {
        val record = SyncAttemptRecord(
            startedAtMillis = 1_000,
            finishedAtMillis = 2_500,
            result = SyncResult.FAILURE,
            added = 2,
            updated = 3,
            removed = 4,
            message = "Checksum mismatch",
        )

        val decoded = SyncRecordCodec.decode(SyncRecordCodec.encode(record))

        assertEquals(record, decoded)
    }

    @Test
    fun `an unfinished record survives the round trip too`() {
        val record = SyncAttemptRecord(startedAtMillis = 1_000)

        assertEquals(record, SyncRecordCodec.decode(SyncRecordCodec.encode(record)))
    }

    @Test
    fun `a corrupted record is treated as absent`() {
        assertNull(SyncRecordCodec.decode("not json"))
        assertNull(SyncRecordCodec.decode(""))
    }

    @Test
    fun `an unfinished record reads as a failure at the next start`() {
        val record = SyncAttemptRecord(startedAtMillis = 1_000)

        val normalized = record.normalized()

        assertEquals(1_000L, normalized.finishedAtMillis)
        assertEquals(SyncResult.FAILURE, normalized.result)
        assertEquals(ATTEMPT_DID_NOT_FINISH_MESSAGE, normalized.message)
        val outcome = normalized.toOutcome()
        assertEquals(SyncOutcome.Failure(ATTEMPT_DID_NOT_FINISH_MESSAGE), outcome)
    }

    @Test
    fun `a finished record is left alone`() {
        val record = SyncAttemptRecord(
            startedAtMillis = 1_000,
            finishedAtMillis = 2_000,
            result = SyncResult.SUCCESS,
            added = 1,
        )

        assertEquals(record, record.normalized())
        assertEquals(SyncOutcome.Success(added = 1, updated = 0, removed = 0), record.toOutcome())
    }
}
