package dev.neolao.omniretro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A titled group of settings on a surface panel; the panel keeps [FOCUS_RING_ROOM] of padding for the focus ring of its rows. */
@Composable
fun SettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
        Text(
            title,
            Modifier.padding(start = 8.dp, bottom = 8.dp).semantics { heading() },
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 0.8.sp,
            style = MaterialTheme.typography.labelLarge,
        )
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                .padding(FOCUS_RING_ROOM),
            content = content,
        )
    }
}

/** A sub-heading inside a [SettingsGroup], for a setting that has several choices. */
@Composable
fun GroupSubtitle(title: String) {
    Text(
        title,
        Modifier.padding(start = 8.dp, top = 12.dp),
        style = MaterialTheme.typography.titleSmall,
    )
}

/** The room around a line of text in a [SettingsGroup]. */
val GROUP_NOTE_PADDING = PaddingValues(horizontal = 8.dp, vertical = 4.dp)

/** A muted explanation under a heading or a choice list inside a [SettingsGroup]. */
@Composable
fun GroupNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        modifier.padding(GROUP_NOTE_PADDING),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}
