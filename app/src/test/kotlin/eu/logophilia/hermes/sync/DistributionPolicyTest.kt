package eu.logophilia.hermes.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Offline tests of the §10 Play build manifest filter. */
class DistributionPolicyTest {

    @Test
    fun `the play build excludes apk entries case-insensitively`() {
        assertFalse(manifestEntryAllowedForBuild("LogophiliaHermes-0.1.1.apk", playBuild = true))
        assertFalse(manifestEntryAllowedForBuild("Update.APK", playBuild = true))
    }

    @Test
    fun `the play build keeps non apk entries`() {
        assertTrue(manifestEntryAllowedForBuild("Book.epub", playBuild = true))
        assertTrue(manifestEntryAllowedForBuild("The Pitch 2025 OST.zip", playBuild = true))
        assertTrue(manifestEntryAllowedForBuild("apk-notes.txt", playBuild = true))
    }

    @Test
    fun `the website build keeps apk entries`() {
        assertTrue(manifestEntryAllowedForBuild("LogophiliaHermes-0.1.1.apk", playBuild = false))
    }
}
