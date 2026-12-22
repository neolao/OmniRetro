package dev.neolao.omniretro.ui

import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

/**
 * Puts the focus on the first focusable inside this element once it is laid out, when it appears and each time [key]
 * changes (content that loads later); only while [enabled]. Clickable elements cannot take focus while
 * the window is in touch mode, so a touch user sees no focus ring; a remote or a gamepad key leaves touch mode.
 */
@Composable
fun Modifier.startFocus(
    key: Any? = Unit,
    enabled: Boolean = true,
): Modifier = focusRequester(rememberStartFocus(key, enabled)).focusGroup()

@Composable
private fun rememberStartFocus(
    key: Any?,
    enabled: Boolean,
): FocusRequester {
    val requester = remember { FocusRequester() }
    LaunchedEffect(key, enabled) {
        if (!enabled) {
            return@LaunchedEffect
        }
        // Lazy lists compose their items while they are measured: wait for the first frame before asking.
        withFrameNanos {}
        requester.requestFocus()
    }
    return requester
}
