package dev.neolao.omniretro.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(systemName(system), style = MaterialTheme.typography.headlineMedium)
        DisplaySection(system, config)
        CoreOptionsSection(system, config)
        TouchProfilesSection(system)
    }
}
