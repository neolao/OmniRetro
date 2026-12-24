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

/** When the in-game save is written, and how often while playing for the periodic choice. */
@Composable
fun SaveWriteSection() {
    val settings = Settings(LocalContext.current)
    var chosen by remember { mutableStateOf(settings.saveWrite) }
    var interval by remember { mutableStateOf(settings.saveInterval) }
    Column {
        ChoiceRow(
            title = stringResource(R.string.settings_save_write),
            values = SaveWrite.entries,
            current = chosen,
            labelOf = { stringResource(saveWriteLabel(it)) },
            onPick = {
                chosen = it
                settings.saveWrite = it
            },
            valueBelow = true,
        )
        GroupNote(stringResource(R.string.settings_save_write_explanation))
        if (chosen == SaveWrite.PERIODIC) {
            ChoiceRow(
                title = stringResource(R.string.settings_save_interval_title),
                values = SaveInterval.entries,
                current = interval,
                labelOf = { stringResource(R.string.settings_save_interval, it.minutes) },
                onPick = {
                    interval = it
                    settings.saveInterval = it
                },
                valueBelow = true,
            )
        }
    }
}

private fun saveWriteLabel(write: SaveWrite): Int =
    when (write) {
        SaveWrite.LEAVING -> R.string.settings_save_write_leaving
        SaveWrite.CLOSING -> R.string.settings_save_write_closing
        SaveWrite.PERIODIC -> R.string.settings_save_write_periodic
    }
