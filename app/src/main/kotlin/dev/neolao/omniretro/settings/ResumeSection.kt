package dev.neolao.omniretro.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.SwitchRow

/** Whether a game resumes where it was left. The whole row toggles, so a D-pad or keyboard can reach it. */
@Composable
fun ResumeSection() {
    val settings = Settings(LocalContext.current)
    var resume by remember { mutableStateOf(settings.resumeWhereLeft) }
    SwitchRow(
        label = stringResource(R.string.settings_resume_where_left),
        description = stringResource(R.string.settings_resume_explanation),
        checked = resume,
        onCheckedChange = {
            resume = it
            settings.resumeWhereLeft = it
        },
    )
}
