package dev.neolao.omniretro.settings

import dev.neolao.omniretro.R
import org.junit.Assert.assertEquals
import org.junit.Test

class ConsolesTest {
    @Test
    fun `the consoles are the playable systems in order with their names`() {
        assertEquals(
            listOf(
                Console("gba", R.string.system_gba),
                Console("nes", R.string.system_nes),
                Console("snes", R.string.system_snes),
                Console("gb", R.string.system_gb),
                Console("gbc", R.string.system_gbc),
                Console("md", R.string.system_md),
                Console("sms", R.string.system_sms),
                Console("gg", R.string.system_gg),
                Console("nds", R.string.system_nds),
                Console("atari2600", R.string.system_atari2600),
                Console("atari7800", R.string.system_atari7800),
                Console("lynx", R.string.system_lynx),
                Console("pce", R.string.system_pce),
                Console("ngp", R.string.system_ngp),
                Console("ngc", R.string.system_ngc),
                Console("ws", R.string.system_ws),
                Console("wsc", R.string.system_wsc),
                Console("n64", R.string.system_n64),
                Console("psp", R.string.system_psp),
                Console("psx", R.string.system_psx),
                Console("segacd", R.string.system_segacd),
                Console("pcecd", R.string.system_pcecd),
                Console("arcade", R.string.system_arcade),
            ),
            consoles(),
        )
    }
}
