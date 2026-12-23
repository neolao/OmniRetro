package dev.neolao.omniretro.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.display.DS_SYSTEM
import dev.neolao.omniretro.display.DsLayout
import dev.neolao.omniretro.rom.screenOf
import dev.neolao.omniretro.touch.dsPadId
import dev.neolao.omniretro.ui.GroupSubtitle
import dev.neolao.omniretro.ui.SettingsGroup
import dev.neolao.omniretro.ui.systemName

/** The default touch profile of [system], one per orientation (and per screen layout on a Nintendo DS); a change is saved at once. */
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
        val landscapeLabel = stringResource(R.string.settings_orientation_landscape)
        val portraitLabel = stringResource(R.string.settings_orientation_portrait)
        if (system == DS_SYSTEM) {
            for (layout in DsLayout.entries) {
                val layoutLabel = dsLayoutLabel(layout)
                val landscapeTitle = stringResource(R.string.settings_touch_profiles_ds, layoutLabel, landscapeLabel)
                val portraitTitle = stringResource(R.string.settings_touch_profiles_ds, layoutLabel, portraitLabel)
                OrientationProfiles(landscapeTitle, dsPadId(layout), landscape = true, profiles)
                OrientationProfiles(portraitTitle, dsPadId(layout), landscape = false, profiles)
            }
        } else {
            OrientationProfiles(landscapeLabel, system, landscape = true, profiles)
            OrientationProfiles(portraitLabel, system, landscape = false, profiles)
        }
    }
}

@Composable
private fun OrientationProfiles(
    title: String,
    padId: String,
    landscape: Boolean,
    profiles: TouchProfiles,
) {
    val list = remember { profiles.list(padId, landscape) }
    var defaultId by remember { mutableStateOf(profiles.defaultId(padId, landscape)) }
    GroupSubtitle(title)
    for (profile in list) {
        Choice(
            label = profile.name,
            selected = profile.id == defaultId,
            onClick = {
                defaultId = profile.id
                profiles.setDefault(padId, landscape, profile.id)
            },
        )
    }
}
