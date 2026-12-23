package dev.neolao.omniretro.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

/**
 * A label, a slider over [range] and its [valueText]. [steps] is the number of stops between the ends, 0 for a
 * continuous slider. [onValueChange] gets each new value and whether a finger is dragging the thumb (false for a tap
 * or a D-pad step); [onDragEnd] is called when a drag ends.
 */
@Composable
fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    valueText: String,
    steps: Int = 0,
    onDragEnd: () -> Unit = {},
    onValueChange: (value: Float, dragged: Boolean) -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val dragged by source.collectIsDraggedAsState()
    // While dragged, the thumb follows the finger, not [value]: a snapped value fed back would hold the thumb on it.
    var held by remember { mutableStateOf<Float?>(null) }
    val thumb = held ?: value
    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        // The slider says its name and value itself: the two texts are only for the eyes.
        Text(label, Modifier.widthIn(min = 64.dp).clearAndSetSemantics {})
        Slider(
            thumb,
            {
                if (dragged) {
                    held = it
                }
                onValueChange(it, dragged)
            },
            Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .semantics {
                    contentDescription = label
                    stateDescription = valueText
                }.onPreviewKeyEvent { keyMovesSlider(it, thumb, range, steps, enabled, onValueChange) }
                .focusRing(MaterialTheme.shapes.small),
            interactionSource = source,
            enabled = enabled,
            valueRange = range,
            steps = steps,
            onValueChangeFinished = {
                held = null
                onDragEnd()
            },
        )
        Text(valueText, Modifier.widthIn(min = 44.dp).clearAndSetSemantics {})
    }
}

/** A D-pad or keyboard left/right press moves the slider one stop and is consumed; up and down are left to the focus. */
private fun keyMovesSlider(
    event: KeyEvent,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean,
    onValueChange: (Float, Boolean) -> Unit,
): Boolean {
    var direction = 0
    if (event.key == Key.DirectionRight) {
        direction = 1
    }
    if (event.key == Key.DirectionLeft) {
        direction = -1
    }
    if (direction == 0 || !enabled) {
        return false
    }
    if (event.type == KeyEventType.KeyDown) {
        onValueChange(steppedSliderValue(value, range, steps, direction), false)
    }
    return true
}

private const val CONTINUOUS_STOPS = 20

/** The value one stop from [value] towards [direction] (1 or -1), kept in [range]; a continuous slider has 20 stops. */
fun steppedSliderValue(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    direction: Int,
): Float {
    var stops = steps + 1
    if (steps == 0) {
        stops = CONTINUOUS_STOPS
    }
    val stop = (range.endInclusive - range.start) / stops
    return (value + direction * stop).coerceIn(range)
}
