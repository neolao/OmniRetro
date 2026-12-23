package dev.neolao.omniretro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R

private val SPINNER_SIZE = 20.dp
private val SPINNER_STROKE = 2.dp

@Composable
fun BusySpinner(modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier.size(SPINNER_SIZE),
        color = LocalContentColor.current,
        strokeWidth = SPINNER_STROKE,
    )
}

/** Marks an element as working: announced as "In progress" and not actionable, yet still focusable. */
@Composable
internal fun Modifier.busySemantics(busy: Boolean): Modifier {
    if (!busy) {
        return this
    }
    val description = stringResource(R.string.busy)
    return semantics {
        stateDescription = description
        disabled()
    }
}

/** A dialog that cannot be dismissed, with a spinner before [text]. */
@Composable
fun BusyDialog(text: String) {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {},
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                BusySpinner()
                Text(text)
            }
        },
    )
}
