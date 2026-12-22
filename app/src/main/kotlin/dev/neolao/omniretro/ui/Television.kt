package dev.neolao.omniretro.ui

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

// Configuration.UI_MODE_TYPE_MASK and UI_MODE_TYPE_TELEVISION, kept as numbers so the rule runs without Android.
private const val UI_MODE_TYPE_MASK = 0x0f
private const val UI_MODE_TYPE_TELEVISION = 0x04

/** True for a television: the leanback feature or the television UI mode in [uiMode]; never the lack of a touchscreen, which some TVs declare. */
fun isTelevisionDevice(
    hasLeanback: Boolean,
    uiMode: Int,
): Boolean = hasLeanback || uiMode and UI_MODE_TYPE_MASK == UI_MODE_TYPE_TELEVISION

/** Whether this device is a television; a fixed fact of the device, read once by the caller. */
fun isTelevision(context: Context): Boolean =
    isTelevisionDevice(
        hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK),
        uiMode = context.resources.configuration.uiMode,
    )

@Composable
fun rememberIsTelevision(): Boolean {
    val context = LocalContext.current
    return remember { isTelevision(context) }
}
