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

/** How the game screen turns: with the phone, or kept landscape or portrait. */
@Composable
fun OrientationSection() {
    val settings = Settings(LocalContext.current)
    var chosen by remember { mutableStateOf(settings.gameOrientation) }
    Column {
        ChoiceRow(
            title = stringResource(R.string.settings_orientation),
            values = GameOrientation.entries,
            current = chosen,
            labelOf = { stringResource(orientationLabel(it)) },
            onPick = {
                chosen = it
                settings.gameOrientation = it
            },
        )
        GroupNote(stringResource(R.string.settings_orientation_explanation))
    }
}

private fun orientationLabel(orientation: GameOrientation): Int =
    when (orientation) {
        GameOrientation.AUTO -> R.string.settings_orientation_auto
        GameOrientation.LANDSCAPE -> R.string.settings_orientation_landscape
        GameOrientation.PORTRAIT -> R.string.settings_orientation_portrait
    }
