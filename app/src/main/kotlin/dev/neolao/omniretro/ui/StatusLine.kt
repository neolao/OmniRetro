package dev.neolao.omniretro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** The meaning of a status line; each has its own icon, so the colour is never the only signal. */
enum class StatusKind {
    Success,
    Warning,
    Info,
    Error,
}

private val STATUS_ICON_SIZE = 18.dp

internal fun StatusKind.icon(): ImageVector =
    when (this) {
        StatusKind.Success -> Icons.Rounded.CheckCircle
        StatusKind.Info -> Icons.Rounded.Info
        StatusKind.Warning -> Icons.Rounded.Warning
        StatusKind.Error -> Icons.Rounded.Close
    }

@Composable
private fun StatusKind.color(): Color {
    val extra = LocalExtraColors.current
    return when (this) {
        StatusKind.Success -> extra.success
        StatusKind.Warning -> extra.warning
        StatusKind.Info -> extra.info
        StatusKind.Error -> MaterialTheme.colorScheme.error
    }
}

/** A line of status text with its icon, both in the colour of the [kind]. */
@Composable
fun StatusLine(
    kind: StatusKind,
    text: String,
    modifier: Modifier = Modifier,
) {
    val color = kind.color()
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(kind.icon(), contentDescription = null, tint = color, modifier = Modifier.size(STATUS_ICON_SIZE))
        Text(text, color = color, style = MaterialTheme.typography.bodySmall)
    }
}
