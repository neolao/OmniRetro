package dev.neolao.omniretro.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext

// The androidx default scrim: below API 26 the system cannot draw dark navigation icons, so the bar gets this scrim.
private const val DARK_SCRIM = 0x801B1B1B.toInt()

/** Draws behind the system bars and picks their icon colour for the [dark] or light theme. */
@Composable
fun EdgeToEdgeBars(dark: Boolean) {
    val activity = LocalContext.current as ComponentActivity
    SideEffect {
        val style =
            if (dark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, DARK_SCRIM)
            }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
