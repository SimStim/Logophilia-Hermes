package eu.logophilia.hermes.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Offline tests of the structured sidecar format (§6, §14). */
class SidecarTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val hash = "a".repeat(64)

    @Test
    fun `legacy one-line sidecar reads as sync on`() {
        val file = File(temp.root, "Book.epub.hash").apply { writeText(hash + "\n") }

        assertEquals(Sidecar(hash, sync = true), Sidecar.read(file))
    }

    @Test
    fun `new format carries the sync flag`() {
        val off = File(temp.root, "off.hermes").apply { writeText("$hash\nsync=off\n") }
        val on = File(temp.root, "on.hermes").apply { writeText("$hash\nsync=on\n") }

        assertFalse(Sidecar.read(off)!!.sync)
        assertTrue(Sidecar.read(on)!!.sync)
        assertEquals(hash, Sidecar.read(off)!!.hash)
    }

    @Test
    fun `unknown trailing lines are forward-compatible and keep sync on`() {
        val file = File(temp.root, "future.hermes").apply { writeText("$hash\nsync=off\nextra=1\n") }

        // Only a second line of exactly sync=off flips the flag.
        assertEquals(Sidecar(hash, sync = false), Sidecar.read(file))
    }

    @Test
    fun `corrupt or missing metadata behaves as missing`() {
        val bad = File(temp.root, "bad.hermes").apply { writeText("not-a-hash\nsync=off\n") }
        val absent = File(temp.root, "absent.hermes")

        assertNull(Sidecar.read(bad))
        assertNull(Sidecar.read(absent))
    }

    @Test
    fun `write round-trips and leaves no temp file`() {
        val file = File(temp.root, "round.hermes")

        Sidecar.write(file, hash, sync = false)

        assertEquals(Sidecar(hash, sync = false), Sidecar.read(file))
        assertFalse(File(temp.root, "round.hermes.tmp").exists())
    }
}
