package dev.neolao.omniretro.settings

import android.content.pm.ActivityInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class GameOrientationTest {
    @Test
    fun `reads a missing value as auto`() {
        assertEquals(GameOrientation.AUTO, gameOrientationOf(null))
    }

    @Test
    fun `reads an unknown value as auto`() {
        assertEquals(GameOrientation.AUTO, gameOrientationOf("upside_down"))
    }

    @Test
    fun `reads back each stored id`() {
        for (orientation in GameOrientation.entries) {
            assertEquals(orientation, gameOrientationOf(orientation.id))
        }
    }

    @Test
    fun `stores landscape and portrait under their names`() {
        assertEquals("landscape", GameOrientation.LANDSCAPE.id)
        assertEquals("portrait", GameOrientation.PORTRAIT.id)
    }

    @Test
    fun `requests the user orientation for auto`() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_FULL_USER, GameOrientation.AUTO.requested)
    }

    @Test
    fun `requests both landscape sides for landscape`() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, GameOrientation.LANDSCAPE.requested)
    }

    @Test
    fun `requests both portrait sides for portrait`() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT, GameOrientation.PORTRAIT.requested)
    }
}
