package dev.neolao.omniretro.settings

import androidx.compose.foundation.clickable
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
import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.systemChoices
import dev.neolao.omniretro.options.systemValueToStore
import dev.neolao.omniretro.rom.coreOf
import dev.neolao.omniretro.ui.systemName

/** The options of the core playing [system], with the value each has for the system; a change is saved at once. */
@Composable
fun CoreOptionsSection(system: String) {
    val core = coreOf(system)
    if (core == null) {
        return
    }
    val context = LocalContext.current
    val store = remember { CoreOptionsStore(settingsFile(context.applicationContext)) }
    val options = remember { store.catalog(core.id).filter { it.editable } }
    var values by remember { mutableStateOf(store.systemValues(system)) }
    var editing by remember { mutableStateOf<CoreOption?>(null) }
    Column(Modifier.padding(top = 16.dp)) {
        Text(
            stringResource(R.string.settings_core_options, systemName(system)),
            style = MaterialTheme.typography.titleMedium,
        )
        if (options.isEmpty()) {
            Text(stringResource(R.string.core_options_none), style = MaterialTheme.typography.bodySmall)
        }
        for (option in options) {
            val shown = values[option.key] ?: option.default
            Column(Modifier.clickable { editing = option }.padding(vertical = 8.dp)) {
                Text(option.label)
                Text(shown, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    val option = editing
    if (option != null) {
        val choices = systemChoices(option)
        val shown = values[option.key] ?: option.default
        ChoiceDialog(
            title = option.label,
            labels = choices.map { valueChoiceText(it) },
            selected = choices.indexOfFirst { it.value == shown },
            onPick = { index ->
                val stored = systemValueToStore(option, option.values[index])
                store.setSystemValue(system, option.key, stored)
                values = store.systemValues(system)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}
