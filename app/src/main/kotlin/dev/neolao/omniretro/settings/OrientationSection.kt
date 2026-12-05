package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R

/** How the game screen turns: with the phone, or kept landscape or portrait. */
@Composable
fun OrientationSection() {
    val settings = Settings(LocalContext.current)
    var chosen by remember { mutableStateOf(settings.gameOrientation) }
    Column(Modifier.padding(top = 16.dp)) {
        Text(stringResource(R.string.settings_orientation), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.settings_orientation_explanation), style = MaterialTheme.typography.bodySmall)
        OrientationChoice(R.string.settings_orientation_auto, GameOrientation.AUTO, chosen) {
            chosen = it
            settings.gameOrientation = it
        }
        OrientationChoice(R.string.settings_orientation_landscape, GameOrientation.LANDSCAPE, chosen) {
            chosen = it
            settings.gameOrientation = it
        }
        OrientationChoice(R.string.settings_orientation_portrait, GameOrientation.PORTRAIT, chosen) {
            chosen = it
            settings.gameOrientation = it
        }
    }
}

@Composable
private fun OrientationChoice(
    label: Int,
    orientation: GameOrientation,
    chosen: GameOrientation,
    onChoose: (GameOrientation) -> Unit,
) {
    Choice(
        label = stringResource(label),
        selected = orientation == chosen,
        enabled = true,
        onClick = { onChoose(orientation) },
    )
}
