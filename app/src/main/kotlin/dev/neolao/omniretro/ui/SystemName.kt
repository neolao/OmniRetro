package dev.neolao.omniretro.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R

/** The name of each known system as the user knows it, by system folder name. */
val SYSTEM_NAMES: Map<String, Int> =
    mapOf(
        "gba" to R.string.system_gba,
        "nes" to R.string.system_nes,
        "snes" to R.string.system_snes,
        "gb" to R.string.system_gb,
        "gbc" to R.string.system_gbc,
        "md" to R.string.system_md,
        "sms" to R.string.system_sms,
        "gg" to R.string.system_gg,
        "nds" to R.string.system_nds,
        "atari2600" to R.string.system_atari2600,
        "atari7800" to R.string.system_atari7800,
        "lynx" to R.string.system_lynx,
        "pce" to R.string.system_pce,
        "ngp" to R.string.system_ngp,
        "ngc" to R.string.system_ngc,
        "ws" to R.string.system_ws,
        "wsc" to R.string.system_wsc,
        "segacd" to R.string.system_segacd,
        "pcecd" to R.string.system_pcecd,
        "psx" to R.string.system_psx,
        "n64" to R.string.system_n64,
        "psp" to R.string.system_psp,
        "arcade" to R.string.system_arcade,
    )

/** The name of a system folder as the user knows it; a folder of no known system shows its own name. */
@Composable
fun systemName(system: String): String {
    val name = SYSTEM_NAMES[system]
    if (name == null) {
        return system
    }
    return stringResource(name)
}
