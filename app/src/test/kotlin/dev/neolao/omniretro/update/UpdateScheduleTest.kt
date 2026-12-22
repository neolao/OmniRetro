package dev.neolao.omniretro.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateScheduleTest {
    private val hour = 3_600_000L
    private val last = 1_000_000_000L

    private fun checks(
        enabled: Boolean = true,
        available: Boolean = true,
        lastCheckAt: Long? = last,
        now: Long,
    ) = checksAtLaunch(enabled, available, lastCheckAt, now)

    private fun release(version: Version) = Release(version, "", "https://example.org/a.apk", 10)

    @Test
    fun `checks when it never checked`() {
        assertTrue(checks(lastCheckAt = null, now = last))
    }

    @Test
    fun `does not check 23 hours 59 minutes after the last check`() {
        assertFalse(checks(now = last + 24 * hour - 60_000))
    }

    @Test
    fun `checks exactly 24 hours after the last check`() {
        assertTrue(checks(now = last + 24 * hour))
    }

    @Test
    fun `checks when the clock moved back`() {
        assertTrue(checks(now = last - 1))
    }

    @Test
    fun `never checks in a build the releases do not update even when it never checked`() {
        assertFalse(checks(available = false, lastCheckAt = null, now = last))
    }

    @Test
    fun `never checks when the switch is off`() {
        assertFalse(checks(enabled = false, lastCheckAt = null, now = last))
    }

    @Test
    fun `offers the remembered release when it is newer than the installed version`() {
        val remembered = release(Version(0, 3, 0))
        assertEquals(remembered, pendingUpdate(remembered, Version(0, 2, 0)))
    }

    @Test
    fun `drops the remembered release once its version is installed`() {
        assertNull(pendingUpdate(release(Version(0, 3, 0)), Version(0, 3, 0)))
    }

    @Test
    fun `drops the remembered release when the installed version is newer`() {
        assertNull(pendingUpdate(release(Version(0, 3, 0)), Version(0, 10, 0)))
    }

    @Test
    fun `offers nothing when nothing is remembered or the installed version is unknown`() {
        assertNull(pendingUpdate(null, Version(0, 2, 0)))
        assertNull(pendingUpdate(release(Version(0, 3, 0)), null))
    }

    private val installed = Version(0, 2, 0)
    private val day = 24 * hour

    private fun action(
        enabled: Boolean = true,
        available: Boolean = true,
        lastCheckAt: Long? = last,
        now: Long = last + day,
        remembered: Release? = null,
        installed: Version? = this.installed,
    ) = launchAction(enabled, available, lastCheckAt, now, remembered, installed)

    @Test
    fun `launch action checks when a check is due`() {
        assertEquals(LaunchAction.Check, action(remembered = release(Version(0, 3, 0))))
    }

    @Test
    fun `launch action shows the remembered release without a new check`() {
        val remembered = release(Version(0, 3, 0))
        assertEquals(LaunchAction.Show(remembered), action(now = last + hour, remembered = remembered))
    }

    @Test
    fun `launch action does nothing when the remembered release is not newer`() {
        assertEquals(LaunchAction.Nothing, action(now = last + hour, remembered = release(installed)))
        assertEquals(LaunchAction.Nothing, action(now = last + hour))
    }

    @Test
    fun `launch action does nothing in a debug build, with the switch off or an unknown installed version`() {
        val remembered = release(Version(0, 3, 0))
        assertEquals(LaunchAction.Nothing, action(available = false, lastCheckAt = null, remembered = remembered))
        assertEquals(LaunchAction.Nothing, action(enabled = false, lastCheckAt = null, remembered = remembered))
        assertEquals(LaunchAction.Nothing, action(lastCheckAt = null, remembered = remembered, installed = null))
    }
}
