package dev.neolao.omniretro.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The roles of a button: one filled Primary per view, Secondary tonal, Destructive outlined in error, Text in dialogs. */
enum class ButtonKind { Primary, Secondary, Destructive, Text }

/**
 * A 48 dp high, full-radius button of the given [kind], with the shared focus ring. While [busy] a tap does nothing,
 * the button keeps its look and its focus, and a spinner comes before its content.
 */
@Composable
fun AppButton(
    kind: ButtonKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val centred: @Composable RowScope.() -> Unit = {
        if (busy) {
            BusySpinner(Modifier.padding(end = 8.dp))
        }
        ProvideTextStyle(LocalTextStyle.current.copy(textAlign = TextAlign.Center)) { content() }
    }
    val sized = modifier.focusRing(CircleShape).heightIn(min = MIN_TOUCH_TARGET).busySemantics(busy)
    val idleClick = idleOnly(busy, onClick)
    when (kind) {
        ButtonKind.Primary -> Button(idleClick, sized, enabled, content = centred)
        ButtonKind.Secondary -> FilledTonalButton(idleClick, sized, enabled, content = centred)
        ButtonKind.Destructive -> {
            val error = MaterialTheme.colorScheme.error
            OutlinedButton(
                idleClick,
                sized,
                enabled,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = error),
                border = BorderStroke(1.dp, error),
                content = centred,
            )
        }
        ButtonKind.Text -> TextButton(idleClick, sized, enabled, content = centred)
    }
}

internal fun idleOnly(
    busy: Boolean,
    onClick: () -> Unit,
): () -> Unit {
    if (busy) {
        return {}
    }
    return onClick
}
