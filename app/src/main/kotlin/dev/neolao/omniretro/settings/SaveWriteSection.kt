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

/** When the in-game save is written, and how often while playing for the periodic choice. */
@Composable
fun SaveWriteSection() {
    val settings = Settings(LocalContext.current)
    var chosen by remember { mutableStateOf(settings.saveWrite) }
    var interval by remember { mutableStateOf(settings.saveInterval) }
    Column(Modifier.padding(top = 16.dp)) {
        Text(stringResource(R.string.settings_save_write), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.settings_save_write_explanation), style = MaterialTheme.typography.bodySmall)
        WriteChoice(R.string.settings_save_write_leaving, SaveWrite.LEAVING, chosen) {
            chosen = it
            settings.saveWrite = it
        }
        WriteChoice(R.string.settings_save_write_closing, SaveWrite.CLOSING, chosen) {
            chosen = it
            settings.saveWrite = it
        }
        WriteChoice(R.string.settings_save_write_periodic, SaveWrite.PERIODIC, chosen) {
            chosen = it
            settings.saveWrite = it
        }
        if (chosen == SaveWrite.PERIODIC) {
            for (option in SaveInterval.entries) {
                Choice(
                    label = stringResource(R.string.settings_save_interval, option.minutes),
                    selected = option == interval,
                    enabled = true,
                    onClick = {
                        interval = option
                        settings.saveInterval = option
                    },
                    modifier = Modifier.padding(start = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun WriteChoice(
    label: Int,
    choice: SaveWrite,
    chosen: SaveWrite,
    onChoose: (SaveWrite) -> Unit,
) {
    Choice(
        label = stringResource(label),
        selected = choice == chosen,
        enabled = true,
        onClick = { onChoose(choice) },
    )
}
