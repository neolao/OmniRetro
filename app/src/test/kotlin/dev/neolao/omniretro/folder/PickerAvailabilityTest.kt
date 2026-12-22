package dev.neolao.omniretro.folder

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PickerAvailabilityTest {
    @Test
    fun `the picker is missing when nothing answers the request`() {
        assertFalse(isUsablePickerPackage(null))
    }

    @Test
    fun `the picker is missing when the television stub answers the request`() {
        assertFalse(isUsablePickerPackage("com.android.tv.frameworkpackagestubs"))
    }

    @Test
    fun `the picker is usable when the documents app answers`() {
        assertTrue(isUsablePickerPackage("com.google.android.documentsui"))
    }

    @Test
    fun `the picker is usable when the system asks which app to use`() {
        assertTrue(isUsablePickerPackage("android"))
    }

    @Test
    fun `a package that only starts like the stub is usable`() {
        assertTrue(isUsablePickerPackage("com.android.tv.frameworkpackagestubs.other"))
    }
}
