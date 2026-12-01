package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R

/** Whether a game resumes where it was left. The whole row toggles, so a D-pad or keyboard can reach it. */
@Composable
fun ResumeSection() {
    val settings = Settings(LocalContext.current)
    var resume by remember { mutableStateOf(settings.resumeWhereLeft) }
    Column(Modifier.padding(top = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = resume,
                role = Role.Switch,
                onValueChange = {
                    resume = it
                    settings.resumeWhereLeft = it
                },
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.settings_resume_where_left), Modifier.weight(1f))
            Switch(checked = resume, onCheckedChange = null)
        }
        Text(stringResource(R.string.settings_resume_explanation), style = MaterialTheme.typography.bodySmall)
    }
}
