package dev.neolao.omniretro.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.EdgeToEdgeBars
import dev.neolao.omniretro.ui.FOCUS_RING_ROOM
import dev.neolao.omniretro.ui.OmniRetroTheme
import dev.neolao.omniretro.ui.readingWidth

enum class SetupStep { RomFolders, SaveFolder, BiosFolder }

/** The three-step setup: ROM folders, then the optional save and BIOS folders. Closing it returns to where it was opened. */
class SetupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = isDarkTheme(Settings(this).theme, isSystemInDarkTheme())
            EdgeToEdgeBars(dark)
            OmniRetroTheme(dark) {
                SetupScreen()
            }
        }
    }

    @Composable
    private fun SetupScreen() {
        var step by rememberSaveable { mutableStateOf(SetupStep.RomFolders) }
        var hasRomFolders by remember { mutableStateOf(Settings(this).romFolderUris.isNotEmpty()) }
        var saveFolderChosen by remember { mutableStateOf(false) }
        var biosFolderChosen by remember { mutableStateOf(false) }
        val primaryFocus = remember { FocusRequester() }
        // Focus starts on the step's primary action, the first thing to do there.
        LaunchedEffect(step) { primaryFocus.requestFocus() }
        BackHandler(enabled = step != SetupStep.RomFolders) { step = previousStep(step) }
        Column(
            Modifier
                .safeDrawingPadding()
                .readingWidth()
                .fillMaxHeight()
                .padding(16.dp),
        ) {
            // The focus ring room inside the scroll area keeps the focus ring and its halo of the edge items from being clipped.
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(FOCUS_RING_ROOM)) {
                when (step) {
                    SetupStep.RomFolders ->
                        StepContent(
                            number = 1,
                            title = R.string.setup_rom_title,
                            explanation = R.string.setup_rom_explanation,
                        ) {
                            RomFoldersSection({ hasRomFolders = it }, Modifier.focusRequester(primaryFocus))
                        }
                    SetupStep.SaveFolder ->
                        StepContent(
                            number = 2,
                            title = R.string.setup_save_title,
                            explanation = R.string.setup_save_explanation,
                        ) {
                            SaveFolderSection({ saveFolderChosen = it }, Modifier.focusRequester(primaryFocus))
                        }
                    SetupStep.BiosFolder ->
                        StepContent(
                            number = 3,
                            title = R.string.setup_bios_title,
                            explanation = R.string.setup_bios_explanation,
                        ) {
                            BiosFolderRow({ biosFolderChosen = it }, Modifier.focusRequester(primaryFocus))
                            Text(
                                stringResource(R.string.setup_bios_note),
                                Modifier.padding(top = 8.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                }
            }
            AppButton(
                ButtonKind.Primary,
                onClick = {
                    when (step) {
                        SetupStep.RomFolders -> step = SetupStep.SaveFolder
                        SetupStep.SaveFolder -> step = SetupStep.BiosFolder
                        SetupStep.BiosFolder -> finish()
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text(stringResource(forwardLabel(step, hasRomFolders, saveFolderChosen, biosFolderChosen))) }
        }
    }

    private fun forwardLabel(
        step: SetupStep,
        hasRomFolders: Boolean,
        saveFolderChosen: Boolean,
        biosFolderChosen: Boolean,
    ): Int =
        when (step) {
            SetupStep.RomFolders -> if (hasRomFolders) R.string.setup_next else R.string.setup_skip
            SetupStep.SaveFolder -> if (saveFolderChosen) R.string.setup_next else R.string.setup_skip
            SetupStep.BiosFolder -> if (biosFolderChosen) R.string.setup_done else R.string.setup_skip
        }

    private fun previousStep(step: SetupStep): SetupStep =
        when (step) {
            SetupStep.BiosFolder -> SetupStep.SaveFolder
            else -> SetupStep.RomFolders
        }

    @Composable
    private fun StepContent(
        number: Int,
        title: Int,
        explanation: Int,
        content: @Composable () -> Unit,
    ) {
        Text(
            stringResource(R.string.setup_step, number, SetupStep.entries.size),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        Text(stringResource(title), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.headlineLarge)
        Text(
            stringResource(explanation),
            Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        content()
    }
}
