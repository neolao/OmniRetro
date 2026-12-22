package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderAccessTest {
    private val own = "dev.neolao.omniretro.folders"
    private val other = "com.android.externalstorage.documents"

    @Test
    fun `an own folder is kept while storage access is granted, without asking the system for a grant`() {
        var asked = false
        assertTrue(
            keepAccessRule(own, own, storageGranted = { true }) {
                asked = true
                false
            },
        )
        assertFalse(asked)
    }

    @Test
    fun `an own folder is not kept once storage access is withdrawn`() {
        var asked = false
        assertFalse(
            keepAccessRule(own, own, storageGranted = { false }) {
                asked = true
                true
            },
        )
        assertFalse(asked)
    }

    @Test
    fun `a system picker folder is kept when the system accepts the grant`() {
        assertTrue(keepAccessRule(other, own, storageGranted = { false }) { true })
    }

    @Test
    fun `a system picker folder is refused when the system refuses the grant`() {
        assertFalse(keepAccessRule(other, own, storageGranted = { true }) { false })
    }

    @Test
    fun `an own folder has access exactly while storage access is granted`() {
        assertTrue(hasAccessRule(own, own, storageGranted = { true }) { false })
        assertFalse(hasAccessRule(own, own, storageGranted = { false }) { true })
    }

    @Test
    fun `a system picker folder has access when the system still holds the grant`() {
        assertTrue(hasAccessRule(other, own, storageGranted = { false }) { true })
        assertFalse(hasAccessRule(other, own, storageGranted = { true }) { false })
    }

    @Test
    fun `a folder with no authority is given no access`() {
        assertFalse(hasAccessRule(null, own, storageGranted = { true }) { true })
    }

    @Test
    fun `the authority of the own folders ends with the suffix the manifest declares`() {
        assertEquals("dev.neolao.omniretro.debug.folders", folderAuthority("dev.neolao.omniretro.debug"))
    }
}
