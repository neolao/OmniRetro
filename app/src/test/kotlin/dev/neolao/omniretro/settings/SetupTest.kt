package dev.neolao.omniretro.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupTest {
    private val folder = "content://tree/roms"

    @Test
    fun `shows the setup on a fresh open without ROM folder`() {
        assertTrue(shouldShowSetup(freshOpen = true, romFolderUris = emptyList()))
    }

    @Test
    fun `shows the setup again on a fresh open after an earlier skip`() {
        assertTrue(shouldShowSetup(freshOpen = true, romFolderUris = emptyList()))
        assertTrue(shouldShowSetup(freshOpen = true, romFolderUris = emptyList()))
    }

    @Test
    fun `does not show the setup when a ROM folder exists`() {
        assertFalse(shouldShowSetup(freshOpen = true, romFolderUris = listOf(folder)))
    }

    @Test
    fun `does not show the setup when the activity is recreated`() {
        assertFalse(shouldShowSetup(freshOpen = false, romFolderUris = emptyList()))
    }

    @Test
    fun `ignores blank entries when looking for a ROM folder`() {
        assertTrue(shouldShowSetup(freshOpen = true, romFolderUris = listOf("", "  ")))
    }

    @Test
    fun `does not show the setup when a blank entry sits beside a real folder`() {
        assertFalse(shouldShowSetup(freshOpen = true, romFolderUris = listOf("  ", folder)))
    }
}
