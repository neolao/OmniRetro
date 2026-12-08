package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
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
    Column {
        ThemeOption(R.string.settings_theme_light, ThemeChoice.LIGHT, chosen, settings, onChoose)
        ThemeOption(R.string.settings_theme_dark, ThemeChoice.DARK, chosen, settings, onChoose)
        ThemeOption(R.string.settings_theme_automatic, ThemeChoice.AUTOMATIC, chosen, settings, onChoose)
    }
}

@Composable
private fun ThemeOption(
    label: Int,
    theme: ThemeChoice,
    chosen: ThemeChoice,
    settings: Settings,
    onChoose: (ThemeChoice) -> Unit,
) {
    Choice(
        label = stringResource(label),
        selected = theme == chosen,
        onClick = {
            settings.theme = theme
            onChoose(theme)
        },
    )
}
