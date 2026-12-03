package dev.neolao.omniretro.settings

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.ui.OmniRetroTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OmniRetroTheme {
                SettingsScreen()
            }
        }
    }

    @Composable
    private fun SettingsScreen() {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
            OutlinedButton(
                onClick = { startActivity(Intent(this@SettingsActivity, SetupActivity::class.java)) },
                modifier = Modifier.padding(top = 8.dp),
            ) { Text(stringResource(R.string.settings_set_up_again)) }
            Text(
                stringResource(R.string.settings_save_folder),
                Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            SaveFolderSection(onChosenChange = {})
            ResumeSection()
            CoversSection()
            for (system in KNOWN_SYSTEMS) {
                DisplaySection(system)
            }
            Text(
                stringResource(R.string.settings_rom_folders),
                Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            RomFoldersSection(onHasFoldersChange = {})
            Text(
                stringResource(R.string.settings_touch_controls),
                Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            TouchControlsSection()
            Text(
                stringResource(R.string.settings_credits),
                Modifier.padding(top = 24.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
