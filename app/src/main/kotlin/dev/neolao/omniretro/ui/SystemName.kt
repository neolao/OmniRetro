package dev.neolao.omniretro.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R

/** The name of a system folder as the user knows it; an unnamed system shows its folder name. */
@Composable
fun systemName(system: String): String {
    if (system == "gba") {
        return stringResource(R.string.system_gba)
    }
    return system
}
