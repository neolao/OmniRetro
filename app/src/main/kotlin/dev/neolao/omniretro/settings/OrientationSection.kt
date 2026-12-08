package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.GroupSubtitle

/** How the game screen turns: with the phone, or kept landscape or portrait. */
@Composable
fun OrientationSection() {
    val settings = Settings(LocalContext.current)
    var chosen by remember { mutableStateOf(settings.gameOrientation) }
    Column {
        GroupSubtitle(stringResource(R.string.settings_orientation))
        GroupNote(stringResource(R.string.settings_orientation_explanation))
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
        onClick = { onChoose(orientation) },
    )
}
