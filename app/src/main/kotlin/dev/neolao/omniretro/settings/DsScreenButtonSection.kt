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

/** The gamepad button that switches the screen of a Nintendo DS game drawing one screen; the one fast forward holds is refused. */
@Composable
fun DsScreenButtonSection() {
    val settings = Settings(LocalContext.current)
    var button by remember { mutableStateOf(settings.dsScreenButton) }
    var refused by remember { mutableStateOf(false) }
    val dead = buttonsClash(button, settings.fastForwardButton)
    Column {
        GroupSubtitle(stringResource(R.string.settings_ds_screen_button))
        GroupNote(stringResource(R.string.settings_ds_screen_button_explanation))
        for (choice in FastForwardButton.entries) {
            Choice(
                label = stringResource(buttonLabel(choice)),
                selected = choice == button && !dead,
                onClick = {
                    refused = buttonsClash(choice, settings.fastForwardButton)
                    if (!refused) {
                        button = choice
                        settings.dsScreenButton = choice
                    }
                },
            )
        }
        if (refused || dead) {
            GroupNote(stringResource(R.string.settings_ds_screen_button_taken))
        }
    }
}
