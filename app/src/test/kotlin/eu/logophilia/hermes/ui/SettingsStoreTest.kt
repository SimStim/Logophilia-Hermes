package eu.logophilia.hermes.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Offline tests of the persisted automatic-sync switch (§8, §4). */
class SettingsStoreTest {

    @Test
    fun `automatic sync defaults on when no preference is stored`() {
        assertTrue(parseAutoSyncOnStart(null))
    }

    @Test
    fun `stored automatic sync values are respected`() {
        assertTrue(parseAutoSyncOnStart(true))
        assertFalse(parseAutoSyncOnStart(false))
    }
}
