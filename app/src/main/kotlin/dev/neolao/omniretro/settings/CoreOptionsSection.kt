package dev.neolao.omniretro.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.options.OptionRow
import dev.neolao.omniretro.options.systemChoices
import dev.neolao.omniretro.options.systemRows
import dev.neolao.omniretro.options.systemValueToStore
import dev.neolao.omniretro.options.withSystemDefaults
import dev.neolao.omniretro.rom.coreOf
import dev.neolao.omniretro.ui.systemName
import kotlinx.coroutines.launch

/**
 * The options of the core playing [system], with the value each has for the system in [config] (nothing is shown while
 * it loads or when it cannot be reached); a change is saved at once.
 */
@Composable
fun CoreOptionsSection(
    system: String,
    config: ConfigStore?,
) {
    val core = coreOf(system)
    if (core == null) {
        return
    }
    val context = LocalContext.current
    val store = remember { CoreOptionsStore(settingsFile(context.applicationContext)) }
    val catalog = remember { withSystemDefaults(store.catalog(core.id), system) }
    val scope = rememberCoroutineScope()
    var read by remember { mutableStateOf<ConfigResult<Map<String, String>>?>(null) }
    LaunchedEffect(config) { read = config?.systemValues(system) }
    val values = (read as? ConfigResult.Ready)?.value
    if (config == null || values == null) {
        return
    }
    var editing by remember { mutableStateOf<OptionRow?>(null) }
    Column(Modifier.padding(top = 16.dp)) {
        Text(
            stringResource(R.string.settings_core_options, systemName(system)),
            style = MaterialTheme.typography.titleMedium,
        )
        val rows = systemRows(catalog, values)
        if (rows.isEmpty()) {
            Text(stringResource(R.string.core_options_none), style = MaterialTheme.typography.bodySmall)
        }
        for (row in rows) {
            Column(Modifier.clickable { editing = row }.padding(vertical = 8.dp)) {
                Text(row.option.label)
                Text(row.value, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    val row = editing
    if (row != null) {
        val option = row.option
        val choices = systemChoices(option)
        ChoiceDialog(
            title = option.label,
            labels = choices.map { valueChoiceText(it) },
            selected = choices.indexOfFirst { it.value == row.value },
            onPick = { index ->
                val stored = systemValueToStore(option, option.values[index])
                editing = null
                scope.launch {
                    if (config.setSystemValue(system, option.key, stored) is ConfigResult.Unreachable) {
                        Toast.makeText(context, R.string.config_folder_unreachable, Toast.LENGTH_LONG).show()
                    } else {
                        read = config.systemValues(system)
                    }
                }
            },
            onDismiss = { editing = null },
        )
    }
}
