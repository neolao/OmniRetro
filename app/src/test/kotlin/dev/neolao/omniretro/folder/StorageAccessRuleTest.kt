package dev.neolao.omniretro.folder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageAccessRuleTest {
    @Test
    fun `from Android 11 only the all files access counts`() {
        assertTrue(isStorageAccessGranted(sdk = 30, allFilesGranted = true, readGranted = false, writeGranted = false))
        assertFalse(isStorageAccessGranted(sdk = 35, allFilesGranted = false, readGranted = true, writeGranted = true))
    }

    @Test
    fun `before Android 11 both runtime permissions are needed`() {
        assertTrue(isStorageAccessGranted(sdk = 29, allFilesGranted = false, readGranted = true, writeGranted = true))
        assertFalse(isStorageAccessGranted(sdk = 29, allFilesGranted = false, readGranted = true, writeGranted = false))
        assertFalse(isStorageAccessGranted(sdk = 23, allFilesGranted = false, readGranted = false, writeGranted = true))
    }

    @Test
    fun `before Android 11 the all files access is not what counts`() {
        assertFalse(isStorageAccessGranted(sdk = 28, allFilesGranted = true, readGranted = false, writeGranted = false))
    }

    @Test
    fun `Android 11 is the first version to use the all files access`() {
        assertEquals(listOf(false, true), listOf(29, 30).map { usesAllFilesAccess(it) })
    }

    @Test
    fun `no answer to show once access is granted`() {
        assertNull(accessAnswerAfter(sdk = 29, granted = true, canAskAgain = false))
        assertNull(accessAnswerAfter(sdk = 33, granted = true, canAskAgain = true))
    }

    @Test
    fun `a refusal before Android 11 that Android will ask again about is a plain refusal`() {
        assertEquals(AccessAnswer.Refused, accessAnswerAfter(sdk = 29, granted = false, canAskAgain = true))
    }

    @Test
    fun `a refusal before Android 11 that Android no longer asks about is final`() {
        assertEquals(AccessAnswer.RefusedForGood, accessAnswerAfter(sdk = 23, granted = false, canAskAgain = false))
    }

    @Test
    fun `from Android 11 a refusal is never final, the settings screen can always be opened again`() {
        assertEquals(AccessAnswer.Refused, accessAnswerAfter(sdk = 30, granted = false, canAskAgain = false))
    }
}
