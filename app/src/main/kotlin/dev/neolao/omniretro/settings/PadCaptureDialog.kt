package dev.neolao.omniretro.settings

import android.view.KeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.window.DialogProperties
import dev.neolao.omniretro.R
import dev.neolao.omniretro.gamepad.AnalogTriggers
import dev.neolao.omniretro.gamepad.CaptureKey
import dev.neolao.omniretro.gamepad.PadCapture
import dev.neolao.omniretro.gamepad.TriggerEdge
import dev.neolao.omniretro.gamepad.readTriggers
import dev.neolao.omniretro.touch.isGamepad
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import kotlinx.coroutines.delay

private const val CAPTURE_SECONDS = 5
private const val ONE_SECOND_MILLIS = 1000L

/** The key of [event] as the capture sees it. */
internal fun captureKeyOf(event: KeyEvent): CaptureKey =
    CaptureKey(
        gamepad = isGamepad(event.source),
        padName = event.device?.name,
        keyCode = event.keyCode,
        down = event.action == KeyEvent.ACTION_DOWN,
        repeat = event.repeatCount > 0,
    )

/** Tells [onEdge] each time a trigger of a gamepad crosses its press or release threshold, with the pad's device name. */
@Composable
internal fun TriggerEffect(
    triggers: AnalogTriggers,
    onEdge: (String?, TriggerEdge) -> Unit,
) {
    val view = LocalView.current
    val current by rememberUpdatedState(onEdge)
    DisposableEffect(view, triggers) {
        view.setOnGenericMotionListener { _, event ->
            if (isGamepad(event.source)) {
                val values = readTriggers(event::getAxisValue)
                for (edge in triggers.edges(event.deviceId, values.left, values.right)) {
                    current(event.device?.name, edge)
                }
            }
            false
        }
        onDispose { view.setOnGenericMotionListener(null) }
    }
}

/**
 * Waits [CAPTURE_SECONDS] seconds for a button of [pad]: [onInput] gets the key, [onCancel] runs on the Cancel button
 * or when the time is up. While it is open every key of that pad belongs to it, Back and the D-pad included.
 */
@Composable
internal fun PadCaptureDialog(
    label: String,
    pad: String,
    held: Set<Int>,
    onInput: (Int) -> Unit,
    onCancel: () -> Unit,
) {
    val capture = remember { PadCapture(pad, held) }
    val triggers = remember { AnalogTriggers() }
    val focus = remember { FocusRequester() }
    var secondsLeft by remember { mutableIntStateOf(CAPTURE_SECONDS) }
    val cancel by rememberUpdatedState(onCancel)
    val input by rememberUpdatedState(onInput)
    LaunchedEffect(Unit) {
        focus.requestFocus()
        for (second in CAPTURE_SECONDS - 1 downTo 0) {
            delay(ONE_SECOND_MILLIS)
            secondsLeft = second
        }
        cancel()
    }
    AlertDialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(dismissOnBackPress = false),
        title = { Text(stringResource(R.string.gamepad_capture_title, label)) },
        text = {
            // In the dialog's own window: that is the one the joystick events reach.
            TriggerEffect(triggers) { name, edge ->
                val outcome = capture.handle(CaptureKey(true, name, edge.keyCode, edge.pressed, false))
                outcome.input?.let(input)
            }
            Column(
                Modifier
                    .focusRequester(focus)
                    .onPreviewKeyEvent { event ->
                        val key = event.nativeKeyEvent
                        if (key.action == KeyEvent.ACTION_DOWN) {
                            triggers.keyDown(key.deviceId, key.keyCode, key.repeatCount)
                        }
                        val outcome = capture.handle(captureKeyOf(key))
                        outcome.input?.let(input)
                        outcome.consumed
                    }.focusable(),
            ) {
                Text(stringResource(R.string.gamepad_capture_text, pad, CAPTURE_SECONDS))
                // The text above says the wait once: TalkBack must not read every second.
                Text(
                    stringResource(R.string.gamepad_capture_countdown, secondsLeft),
                    Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onCancel) { Text(stringResource(R.string.settings_cancel)) }
        },
    )
}
