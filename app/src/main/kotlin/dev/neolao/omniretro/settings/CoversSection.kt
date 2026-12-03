package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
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
import dev.neolao.omniretro.R

/** The covers option: whether box art is downloaded. The whole row toggles, so a D-pad or keyboard can reach it. */
@Composable
fun CoversSection() {
    val settings = Settings(LocalContext.current)
    var download by remember { mutableStateOf(settings.downloadCovers) }
    Row(
        Modifier.fillMaxWidth().toggleable(
            value = download,
            role = Role.Switch,
            onValueChange = {
                download = it
                settings.downloadCovers = it
            },
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.settings_download_covers), Modifier.weight(1f))
        Switch(checked = download, onCheckedChange = null)
    }
}
