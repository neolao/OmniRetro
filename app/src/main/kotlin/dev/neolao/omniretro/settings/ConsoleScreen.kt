package dev.neolao.omniretro.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.readingWidth
import dev.neolao.omniretro.ui.systemName

/** The display, core options and default touch profile of one console; Back returns through [onBack]. */
@Composable
fun ConsoleScreen(
    system: String,
    config: ConfigStore?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    Column(modifier.verticalScroll(rememberScrollState())) {
        Column(Modifier.readingWidth()) {
            ScreenHeader(systemName(system), onBack = onBack)
            DisplaySection(system, config)
            CoreOptionsSection(system, config)
            TouchProfilesSection(system)
            Spacer(Modifier.height(16.dp))
        }
    }
}
