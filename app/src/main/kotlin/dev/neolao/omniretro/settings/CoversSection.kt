package dev.neolao.omniretro.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.OmniRetroApplication
import dev.neolao.omniretro.R
import dev.neolao.omniretro.ui.SwitchRow

/** The covers options: whether box art is downloaded, and from ScreenScraper too. The whole row toggles, so a D-pad or keyboard can reach it. */
@Composable
fun CoversSection() {
    val context = LocalContext.current
    val settings = Settings(context)
    val app = context.applicationContext as OmniRetroApplication
    var download by remember { mutableStateOf(settings.downloadCovers) }
    SwitchRow(
        label = stringResource(R.string.settings_download_covers),
        checked = download,
        onCheckedChange = {
            download = it
            settings.downloadCovers = it
            app.coverFetcher.startOver()
        },
    )
    if (download) {
        ScreenScraperRows()
    }
}
