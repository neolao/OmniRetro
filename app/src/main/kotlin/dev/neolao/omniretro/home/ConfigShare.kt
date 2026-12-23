package dev.neolao.omniretro.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import dev.neolao.omniretro.R
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.key
import dev.neolao.omniretro.options.listedOptions
import dev.neolao.omniretro.rom.coreOf
import dev.neolao.omniretro.settings.ConfigResult
import dev.neolao.omniretro.settings.ConfigStore
import dev.neolao.omniretro.settings.CoreOptionsStore
import dev.neolao.omniretro.settings.GameId
import dev.neolao.omniretro.settings.activeConfigStore
import dev.neolao.omniretro.settings.deviceMadeOn
import dev.neolao.omniretro.settings.settingsFile
import dev.neolao.omniretro.share.GameConfig
import dev.neolao.omniretro.share.ImportPlan
import dev.neolao.omniretro.share.ImportTarget
import dev.neolao.omniretro.share.decodeConfig
import dev.neolao.omniretro.share.encodeConfig
import dev.neolao.omniretro.share.exportFileName
import dev.neolao.omniretro.share.planImport
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.BusyDialog
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.startFocus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream

private const val SHARED_DIR = "shared"
private const val MAX_CONFIG_BYTES = 1 shl 20

/** What the game menu does with a game's config file; both open on a game, the import after its file is picked. */
class ConfigShare(
    val export: (Game) -> Unit,
    val import: (Game) -> Unit,
)

// A busy dialog shows only after this: a quick export or read leaves no flash.
private const val BUSY_DIALOG_DELAY_MS = 300L

private enum class ConfigWork { Exporting, Reading, Applying }

private class PendingImport(
    val game: Game,
    val config: GameConfig,
    val plan: ImportPlan,
)

/**
 * Export through the share sheet and import from a picked file. The import acts on the game whose menu was opened and
 * writes its overrides only after the user confirms; a file that is not a config changes nothing.
 */
@Composable
fun rememberConfigShare(games: List<Game>): ConfigShare {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalogs = remember { CoreOptionsStore(settingsFile(context.applicationContext)) }
    val unreachable = stringResource(R.string.config_folder_unreachable)
    var targetKey by rememberSaveable { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<PendingImport?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var work by remember { mutableStateOf<ConfigWork?>(null) }
    val invalid = stringResource(R.string.config_import_invalid)
    val failed = stringResource(R.string.config_export_failed)

    // One work at a time, shown while it runs.
    fun start(
        started: ConfigWork,
        action: suspend () -> Unit,
    ) {
        if (work != null) {
            return
        }
        work = started
        scope.launch {
            try {
                action()
            } finally {
                work = null
            }
        }
    }

    suspend fun read(
        uri: Uri,
        game: Game?,
    ) {
        val config = withContext(Dispatchers.IO) { readConfigText(context, uri)?.let { decodeConfig(it) } }
        if (game == null || config == null) {
            notice = invalid
            return
        }
        val plan = planFor(activeConfigStore(context), catalogs, game, config)
        if (plan == null) {
            notice = unreachable
        } else {
            pending = PendingImport(game, config, plan)
        }
    }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val game = games.firstOrNull { it.key.text == targetKey }
                start(ConfigWork.Reading) { read(uri, game) }
            }
        }
    val export: (Game) -> Unit = { game ->
        start(ConfigWork.Exporting) {
            val shared = writeConfig(context, activeConfigStore(context), game)
            if (shared == null) {
                notice = failed
            } else {
                context.startActivity(shareIntent(context, shared, game))
            }
        }
    }
    val import: (Game) -> Unit = { game ->
        if (work == null) {
            targetKey = game.key.text
            picker.launch(arrayOf("application/json", "*/*"))
        }
    }
    ConfigDialogs(
        pending = pending,
        notice = notice,
        work = work,
        onApply = { applied ->
            start(ConfigWork.Applying) {
                val id = idOf(applied.game)
                val written = activeConfigStore(context).changeGame(id) { applied.plan.overrides }
                pending = null
                if (written is ConfigResult.Ready) {
                    notice = context.getString(R.string.config_import_done, applied.game.title)
                } else {
                    notice = unreachable
                }
            }
        },
        onCancel = { pending = null },
        onCloseNotice = { notice = null },
    )
    return ConfigShare(export, import)
}

@Composable
private fun ConfigDialogs(
    pending: PendingImport?,
    notice: String?,
    work: ConfigWork?,
    onApply: (PendingImport) -> Unit,
    onCancel: () -> Unit,
    onCloseNotice: () -> Unit,
) {
    if (pending != null) {
        ConfigImportDialog(
            pending.config,
            pending.plan,
            applying = work == ConfigWork.Applying,
            onApply = { onApply(pending) },
            onCancel = onCancel,
        )
    }
    if (work == ConfigWork.Exporting) {
        DelayedBusyDialog(stringResource(R.string.config_exporting))
    }
    if (work == ConfigWork.Reading) {
        DelayedBusyDialog(stringResource(R.string.config_reading))
    }
    if (notice != null) {
        AlertDialog(
            onDismissRequest = onCloseNotice,
            text = { Text(notice) },
            confirmButton = {
                AppButton(
                    ButtonKind.Text,
                    onClick = onCloseNotice,
                    modifier = Modifier.startFocus(),
                ) { Text(stringResource(R.string.close)) }
            },
        )
    }
}

@Composable
private fun DelayedBusyDialog(text: String) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(BUSY_DIALOG_DELAY_MS)
        shown = true
    }
    if (shown) {
        BusyDialog(text)
    }
}

private fun targetOf(game: Game): ImportTarget {
    val core = coreOf(game.system)?.id.orEmpty()
    return ImportTarget(game.system, core, game.title, game.key.text)
}

private fun idOf(game: Game): GameId =
    GameId(game.system, game.key.text, game.fileName, game.title, coreOf(game.system)?.id.orEmpty())

/** The plan to apply [config] to [game], or null when the config folder cannot be reached. */
private suspend fun planFor(
    store: ConfigStore,
    catalogs: CoreOptionsStore,
    game: Game,
    config: GameConfig,
): ImportPlan? {
    val target = targetOf(game)
    val values = store.systemValues(game.system)
    val overrides = store.game(idOf(game))
    if (values !is ConfigResult.Ready || overrides !is ConfigResult.Ready) {
        return null
    }
    val catalog = withContext(Dispatchers.IO) { listedOptions(catalogs.catalog(target.core), game.system) }
    return planImport(config, target, catalog, values.value, overrides.value)
}

/** The text of the file at [uri], or null when it cannot be read or is bigger than a config can be. */
private fun readConfigText(
    context: Context,
    uri: Uri,
): String? {
    try {
        val stream = context.contentResolver.openInputStream(uri)
        if (stream == null) {
            return null
        }
        val bytes = stream.use { readUpTo(it, MAX_CONFIG_BYTES + 1) }
        if (bytes.size > MAX_CONFIG_BYTES) {
            return null
        }
        return String(bytes, Charsets.UTF_8)
    } catch (_: IOException) {
        return null
    } catch (_: SecurityException) {
        return null
    } catch (_: IllegalArgumentException) {
        return null
    } catch (_: IllegalStateException) {
        return null
    } catch (_: UnsupportedOperationException) {
        return null
    }
}

/** At most [limit] bytes of [stream]. */
private fun readUpTo(
    stream: InputStream,
    limit: Int,
): ByteArray {
    val buffer = ByteArray(limit)
    var filled = 0
    while (filled < limit) {
        val count = stream.read(buffer, filled, limit - filled)
        if (count < 0) {
            break
        }
        filled += count
    }
    return buffer.copyOf(filled)
}

/** Writes the config of [game] under the cache and returns its content URI, or null when it cannot be written. */
private suspend fun writeConfig(
    context: Context,
    store: ConfigStore,
    game: Game,
): Uri? {
    val target = targetOf(game)
    val read = store.game(idOf(game))
    if (read !is ConfigResult.Ready) {
        return null
    }
    val config =
        GameConfig(target.system, target.core, target.gameName, target.gameKey, deviceMadeOn(context), read.value)
    return withContext(Dispatchers.IO) { writeConfigFile(context, config, game) }
}

private fun writeConfigFile(
    context: Context,
    config: GameConfig,
    game: Game,
): Uri? {
    try {
        val dir = File(context.cacheDir, SHARED_DIR)
        dir.mkdirs()
        val file = File(dir, exportFileName(game.title))
        file.writeText(encodeConfig(config))
        return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    } catch (_: IOException) {
        return null
    }
}

private fun shareIntent(
    context: Context,
    uri: Uri,
    game: Game,
): Intent {
    val send =
        Intent(Intent.ACTION_SEND)
            .setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, game.title)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return Intent.createChooser(send, context.getString(R.string.config_export_title))
}
