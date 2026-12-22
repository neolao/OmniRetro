package dev.neolao.omniretro.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class SyncDecisionTest {
    private fun decide(
        local: String?,
        remote: String?,
        known: String?,
        localModified: Long? = 100,
        remoteModified: Long = 200,
    ) = decideSync(local, localModified, remote, remoteModified, known)

    @Test
    fun `does nothing when both sides are the same`() {
        assertEquals(SyncAction.Skip, decide("a", "a", known = null))
        assertEquals(SyncAction.Skip, decide("a", "a", known = "old"))
    }

    @Test
    fun `sends a file only this device has`() {
        assertEquals(SyncAction.Upload, decide("a", null, known = null))
    }

    @Test
    fun `fetches a file only Drive has`() {
        assertEquals(SyncAction.Download, decide(null, "a", known = null))
    }

    @Test
    fun `sends what changed here since the last sync`() {
        assertEquals(SyncAction.Upload, decide("new", "a", known = "a"))
    }

    @Test
    fun `fetches what changed on Drive since the last sync`() {
        assertEquals(SyncAction.Download, decide("a", "new", known = "a"))
    }

    @Test
    fun `keeps the most recent when both changed`() {
        assertEquals(SyncAction.ConflictKeepRemote, decide("x", "y", "a", localModified = 100, remoteModified = 200))
        assertEquals(SyncAction.ConflictKeepLocal, decide("x", "y", "a", localModified = 300, remoteModified = 200))
    }

    @Test
    fun `treats two different files never synced as changed on both sides`() {
        assertEquals(SyncAction.ConflictKeepLocal, decide("x", "y", null, localModified = 300, remoteModified = 200))
    }

    @Test
    fun `keeps the file of Drive when the time of the local one is unknown`() {
        assertEquals(SyncAction.ConflictKeepRemote, decide("x", "y", "a", localModified = null))
    }

    @Test
    fun `leaves alone a file deleted on one side and unchanged on the other`() {
        assertEquals(SyncAction.Skip, decide(null, "a", known = "a"))
        assertEquals(SyncAction.Skip, decide("a", null, known = "a"))
    }

    @Test
    fun `brings back a file deleted on one side once the other changed it`() {
        assertEquals(SyncAction.Download, decide(null, "new", known = "a"))
        assertEquals(SyncAction.Upload, decide("new", null, known = "a"))
    }
}
