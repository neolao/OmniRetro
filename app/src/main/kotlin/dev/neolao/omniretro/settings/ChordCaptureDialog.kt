package dev.neolao.omniretro.settings

import android.view.KeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.gamepad.AnalogTriggers
import dev.neolao.omniretro.gamepad.CaptureKey
import dev.neolao.omniretro.gamepad.ChordCapture
import dev.neolao.omniretro.gamepad.ChordCaptureResult
import dev.neolao.omniretro.gamepad.ChordRejection
import dev.neolao.omniretro.gamepad.InputTexts
import dev.neolao.omniretro.gamepad.PadMapping
import dev.neolao.omniretro.gamepad.Role
import dev.neolao.omniretro.gamepad.inputName
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.StatusKind
import dev.neolao.omniretro.ui.StatusLine

/** The two inputs of a combination as the player reads them: "Select + Start". */
@Composable
internal fun chordText(
    chord: Pair<Int, Int>,
    texts: InputTexts,
): String = stringResource(R.string.gamepad_chord_join, inputName(chord.first, texts), inputName(chord.second, texts))

/**
 * Waits for two buttons of [pad] held together: [onConfirm] gets them once the player confirms, [onCancel] runs on
 * Cancel or Back. A try that cannot be used says why and the capture starts again. Every key of the pad belongs to the
 * dialog until a combination is accepted.
 */
@Composable
internal fun ChordCaptureDialog(
    pad: String,
    held: Set<Int>,
    mapping: PadMapping,
    texts: InputTexts,
    roleLabel: (Role) -> String,
    onConfirm: (Pair<Int, Int>) -> Unit,
    onCancel: () -> Unit,
) {
    val capture = remember { ChordCapture(pad, held, mapping) }
    val triggers = remember { AnalogTriggers() }
    val focus = remember { FocusRequester() }
    var shownHeld by remember { mutableStateOf(emptyList<Int>()) }
    var result by remember { mutableStateOf<ChordCaptureResult?>(null) }
    val feed = { key: CaptureKey ->
        val consumed = capture.handle(key)
        shownHeld = capture.held
        result = capture.result
        consumed
    }
    val accepted = result as? ChordCaptureResult.Accepted
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.gamepad_chord)) },
        text = {
            val currentFeed by rememberUpdatedState(feed)
            TriggerEffect(triggers) { name, edge ->
                currentFeed(CaptureKey(true, name, edge.keyCode, edge.pressed, false))
            }
            Column(
                Modifier
                    .focusRequester(focus)
                    .onPreviewKeyEvent { event ->
                        val key = event.nativeKeyEvent
                        if (key.action == KeyEvent.ACTION_DOWN) {
                            triggers.keyDown(key.deviceId, key.keyCode, key.repeatCount)
                        }
                        currentFeed(captureKeyOf(key))
                    }.focusable(),
            ) {
                Text(stringResource(R.string.gamepad_chord_text))
                ChordProgress(accepted, shownHeld, texts)
                ChordRejectionLine(result, roleLabel)
            }
        },
        confirmButton = {
            if (accepted != null) {
                AppButton(ButtonKind.Text, onClick = { onConfirm(accepted.chord) }) {
                    Text(stringResource(R.string.gamepad_chord_confirm))
                }
            }
        },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onCancel) { Text(stringResource(R.string.settings_cancel)) }
        },
    )
}

@Composable
private fun ChordProgress(
    accepted: ChordCaptureResult.Accepted?,
    held: List<Int>,
    texts: InputTexts,
) {
    if (accepted != null) {
        Text(chordText(accepted.chord, texts))
        return
    }
    if (held.isNotEmpty()) {
        Text(stringResource(R.string.gamepad_chord_held, held.joinToString { inputName(it, texts) }))
    }
}

@Composable
private fun ChordRejectionLine(
    result: ChordCaptureResult?,
    roleLabel: (Role) -> String,
) {
    val rejected = result as? ChordCaptureResult.Rejected
    if (rejected == null) {
        return
    }
    val text =
        when (val reason = rejected.reason) {
            ChordRejection.SingleButton -> stringResource(R.string.gamepad_chord_single)
            ChordRejection.SameButton -> stringResource(R.string.gamepad_chord_same)
            is ChordRejection.Used -> stringResource(R.string.gamepad_chord_used, roleLabel(reason.role))
        }
    StatusLine(StatusKind.Error, text)
}
