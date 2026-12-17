package dev.neolao.omniretro.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.rom.screenOf
import dev.neolao.omniretro.ui.GroupSubtitle
import dev.neolao.omniretro.ui.SettingsGroup
import dev.neolao.omniretro.ui.systemName

/** The default touch profile of [system], one per orientation; a change is saved at once. */
@Composable
fun TouchProfilesSection(system: String) {
    if (screenOf(system) == null) {
        return
    }
    val context = LocalContext.current
    val profiles =
        remember {
            TouchProfiles(
                settingsFile(context.applicationContext),
                context.getString(R.string.profiles_default_name),
            ) { context.getString(R.string.profiles_numbered_name, it) }
        }
    SettingsGroup(stringResource(R.string.settings_touch_profiles, systemName(system))) {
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
    GroupSubtitle(stringResource(label))
    for (profile in list) {
        Choice(
            label = profile.name,
            selected = profile.id == defaultId,
            onClick = {
                defaultId = profile.id
                profiles.setDefault(system, landscape, profile.id)
            },
        )
    }
}
