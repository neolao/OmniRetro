package dev.neolao.omniretro.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import dev.neolao.omniretro.R
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.key
import dev.neolao.omniretro.rom.coreOf
import dev.neolao.omniretro.settings.CoreOptionsStore
import dev.neolao.omniretro.settings.settingsFile
import dev.neolao.omniretro.share.GameConfig
import dev.neolao.omniretro.share.ImportPlan
import dev.neolao.omniretro.share.ImportTarget
import dev.neolao.omniretro.share.MadeOn
import dev.neolao.omniretro.share.decodeConfig
import dev.neolao.omniretro.share.encodeConfig
import dev.neolao.omniretro.share.exportFileName
import dev.neolao.omniretro.share.planImport
import kotlinx.coroutines.Dispatchers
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
    val store = remember { CoreOptionsStore(settingsFile(context.applicationContext)) }
    var targetKey by rememberSaveable { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<PendingImport?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val invalid = stringResource(R.string.config_import_invalid)
    val failed = stringResource(R.string.config_export_failed)
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val game = games.firstOrNull { it.key.text == targetKey }
                scope.launch {
                    val config = withContext(Dispatchers.IO) { readConfigText(context, uri)?.let { decodeConfig(it) } }
                    if (game == null || config == null) {
                        notice = invalid
                    } else {
                        pending =
                            PendingImport(game, config, withContext(Dispatchers.IO) { planFor(store, game, config) })
                    }
                }
            }
        }
    val export: (Game) -> Unit = { game ->
        scope.launch {
            val shared = withContext(Dispatchers.IO) { writeConfig(context, store, game) }
            if (shared == null) {
                notice = failed
            } else {
                context.startActivity(shareIntent(context, shared, game))
            }
        }
    }
    val import: (Game) -> Unit = { game ->
        targetKey = game.key.text
        picker.launch(arrayOf("application/json", "*/*"))
    }
    ConfigDialogs(
        pending = pending,
        notice = notice,
        onApply = { applied ->
            val title = applied.game.title
            scope.launch {
                withContext(Dispatchers.IO) { store.changeGame(applied.game.key.text) { applied.plan.overrides } }
                pending = null
                notice = context.getString(R.string.config_import_done, title)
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
    onApply: (PendingImport) -> Unit,
    onCancel: () -> Unit,
    onCloseNotice: () -> Unit,
) {
    if (pending != null) {
        ConfigImportDialog(pending.config, pending.plan, { onApply(pending) }, onCancel)
    }
    if (notice != null) {
        AlertDialog(
            onDismissRequest = onCloseNotice,
            text = { Text(notice) },
            confirmButton = { TextButton(onClick = onCloseNotice) { Text(stringResource(R.string.ok)) } },
        )
    }
}

private fun targetOf(game: Game): ImportTarget {
    val core = coreOf(game.system)?.id.orEmpty()
    return ImportTarget(game.system, core, game.title, game.key.text)
}

private fun planFor(
    store: CoreOptionsStore,
    game: Game,
    config: GameConfig,
): ImportPlan {
    val target = targetOf(game)
    return planImport(
        config,
        target,
        store.catalog(target.core),
        store.systemValues(game.system),
        store.game(target.gameKey),
    )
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
private fun writeConfig(
    context: Context,
    store: CoreOptionsStore,
    game: Game,
): Uri? {
    val target = targetOf(game)
    val overrides = store.game(target.gameKey)
    val config = GameConfig(target.system, target.core, target.gameName, target.gameKey, madeOn(context), overrides)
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

private fun madeOn(context: Context): MadeOn {
    val version =
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName
            .orEmpty()
    return MadeOn(Build.MODEL, Build.MANUFACTURER, Build.VERSION.RELEASE, version)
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
