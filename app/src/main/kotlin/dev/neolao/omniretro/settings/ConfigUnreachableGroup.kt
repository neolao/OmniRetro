package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.GROUP_NOTE_PADDING
import dev.neolao.omniretro.ui.SettingsGroup
import dev.neolao.omniretro.ui.StatusKind
import dev.neolao.omniretro.ui.StatusLine

/** Stands in for a console's settings group [title] while the config folder cannot be reached. */
@Composable
fun ConfigUnreachableGroup(title: String) {
    SettingsGroup(title) {
        StatusLine(
            StatusKind.Error,
            stringResource(R.string.config_folder_unreachable),
            Modifier.padding(GROUP_NOTE_PADDING),
        )
    }
}
