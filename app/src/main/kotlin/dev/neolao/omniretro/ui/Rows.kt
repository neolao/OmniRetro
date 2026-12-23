package dev.neolao.omniretro.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** The smallest touch target, in height. */
val MIN_TOUCH_TARGET = 48.dp

/** The height of a row of a list or settings group. */
val ROW_MIN_HEIGHT = 64.dp

/** The opacity Material gives to disabled content. */
private const val DISABLED_ALPHA = 0.38f

/** So a long title stays whole at a large font size. */
private const val LABEL_MAX_LINES = 2

@Composable
private fun RowTexts(
    label: String,
    supporting: String?,
    modifier: Modifier,
) {
    Column(modifier) {
        Text(
            label,
            maxLines = LABEL_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
        )
        if (supporting != null) {
            Text(
                supporting,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** A full-width row that toggles as a whole, so a D-pad or keyboard reaches it; [description] sits under the label. */
@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .focusRing(MaterialTheme.shapes.small)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = ROW_MIN_HEIGHT)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowTexts(label, description, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A full-width row that toggles as a whole: the checkbox at its start is not a focus stop of its own. */
@Composable
fun CheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .focusRing(MaterialTheme.shapes.small)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .heightIn(min = MIN_TOUCH_TARGET)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, Modifier.weight(1f))
    }
}

/**
 * A full-width row that acts on a tap; a [trailing] value shows muted, a [showChevron] says it opens a screen.
 * While [busy] a tap does nothing, the row keeps its look and its focus, and a spinner ends it.
 * A row that is not [enabled] shows dimmed and is read as disabled; without [onClick] it only informs, at full strength.
 */
@Composable
fun ListRow(
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    trailing: String? = null,
    showChevron: Boolean = false,
    enabled: Boolean = true,
    busy: Boolean = false,
) {
    val contentAlpha = if (enabled) 1f else DISABLED_ALPHA
    var action: Modifier = Modifier
    if (onClick != null) {
        action = Modifier.clickable(enabled = enabled, role = Role.Button, onClick = idleOnly(busy, onClick))
    }
    Row(
        modifier
            .fillMaxWidth()
            .focusRing(MaterialTheme.shapes.small)
            .busySemantics(busy)
            .then(action)
            .heightIn(min = ROW_MIN_HEIGHT)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .alpha(contentAlpha),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowTexts(label, supporting, Modifier.weight(1f))
        if (trailing != null) {
            Text(
                trailing,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium.merge(TextStyle(fontFeatureSettings = "tnum")),
            )
        }
        if (busy) {
            BusySpinner()
        }
        if (showChevron) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
