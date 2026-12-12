package dev.neolao.omniretro.display

import dev.neolao.omniretro.rom.GameSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WonderSwanViewTest {
    @Test
    fun `a WonderSwan held horizontally has the landscape options, the wide picture and the horizontal pad`() {
        val view = wonderSwanView("ws", ConsoleHeld.HORIZONTALLY)!!
        assertEquals(
            mapOf("wswan_rotate_display" to "landscape", "wswan_rotate_keymap" to "disabled"),
            view.coreOptions,
        )
        assertEquals(GameSize(224, 144), view.gameSize)
        assertEquals("ws", view.padId)
    }

    @Test
    fun `a WonderSwan held vertically has the portrait options, the tall picture and the vertical pad`() {
        val view = wonderSwanView("ws", ConsoleHeld.VERTICALLY)!!
        assertEquals(
            mapOf("wswan_rotate_display" to "portrait", "wswan_rotate_keymap" to "enabled"),
            view.coreOptions,
        )
        assertEquals(144, view.gameSize.width)
        assertEquals(224, view.gameSize.height)
        assertEquals(9f / 14f, view.gameSize.aspect, 0.0001f)
        assertEquals("ws_vertical", view.padId)
    }

    @Test
    fun `only a WonderSwan held vertically keeps its picture clear of the controls`() {
        assertEquals(true, wonderSwanView("ws", ConsoleHeld.VERTICALLY)!!.keepClear)
        assertEquals(false, wonderSwanView("ws", ConsoleHeld.HORIZONTALLY)!!.keepClear)
    }

    @Test
    fun `the WonderSwan Color has its own pad ids`() {
        assertEquals("wsc", wonderSwanView("wsc", ConsoleHeld.HORIZONTALLY)!!.padId)
        assertEquals("wsc_vertical", wonderSwanView("wsc", ConsoleHeld.VERTICALLY)!!.padId)
    }

    @Test
    fun `another system has no WonderSwan view`() {
        for (system in listOf("gba", "nds", "ngp", "unknown", "")) {
            assertNull(system, wonderSwanView(system, ConsoleHeld.VERTICALLY))
        }
    }

    @Test
    fun `the first push sends both options and a turn sends both again`() {
        val horizontal = wonderSwanView("ws", ConsoleHeld.HORIZONTALLY)!!
        val vertical = wonderSwanView("ws", ConsoleHeld.VERTICALLY)!!
        assertEquals(vertical.coreOptions, wonderSwanOptionChanges(null, vertical))
        assertEquals(vertical.coreOptions, wonderSwanOptionChanges(horizontal, vertical))
        assertEquals(horizontal.coreOptions, wonderSwanOptionChanges(vertical, horizontal))
    }

    @Test
    fun `nothing is pushed when the orientation did not change`() {
        val vertical = wonderSwanView("wsc", ConsoleHeld.VERTICALLY)!!
        assertEquals(emptyMap<String, String>(), wonderSwanOptionChanges(vertical, vertical))
    }
}
