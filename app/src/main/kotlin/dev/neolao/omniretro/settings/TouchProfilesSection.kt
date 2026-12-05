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
import dev.neolao.omniretro.rom.screenOf
import dev.neolao.omniretro.ui.systemName

/** The default touch profile of [system], one per orientation; a change is saved at once. */
@Composable
fun TouchProfilesSection(system: String) {
    if (screenOf(system) == null) {
        return
    }
    val context = LocalContext.current
    val profiles = remember { TouchProfiles(settingsFile(context.applicationContext)) }
    Column(Modifier.padding(top = 16.dp)) {
        Text(
            stringResource(R.string.settings_touch_profiles, systemName(system)),
            style = MaterialTheme.typography.titleMedium,
        )
        OrientationProfiles(R.string.settings_orientation_landscape, system, landscape = true, profiles)
        OrientationProfiles(R.string.settings_orientation_portrait, system, landscape = false, profiles)
    }
}

@Composable
private fun OrientationProfiles(
    label: Int,
    system: String,
    landscape: Boolean,
    profiles: TouchProfiles,
) {
    val list = remember { profiles.list(system, landscape) }
    var defaultId by remember { mutableStateOf(profiles.defaultId(system, landscape)) }
    Text(stringResource(label), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
    for (profile in list) {
        Choice(
            label = profile.name,
            selected = profile.id == defaultId,
            enabled = true,
            onClick = {
                defaultId = profile.id
                profiles.setDefault(system, landscape, profile.id)
            },
        )
    }
}
