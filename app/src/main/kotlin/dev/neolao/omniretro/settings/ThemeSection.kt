package dev.neolao.omniretro.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R

/** The palette of the menus: light, dark or the phone's; a change is saved and applied at once. */
@Composable
fun ThemeSection(
    chosen: ThemeChoice,
    onChoose: (ThemeChoice) -> Unit,
) {
    val settings = Settings(LocalContext.current)
    ChoiceRow(
        title = stringResource(R.string.settings_theme),
        values = ThemeChoice.entries,
        current = chosen,
        labelOf = { stringResource(themeLabel(it)) },
        onPick = {
            settings.theme = it
            onChoose(it)
        },
    )
}

private fun themeLabel(theme: ThemeChoice): Int =
    when (theme) {
        ThemeChoice.LIGHT -> R.string.settings_theme_light
        ThemeChoice.DARK -> R.string.settings_theme_dark
        ThemeChoice.AUTOMATIC -> R.string.settings_theme_automatic
    }
