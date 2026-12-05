package dev.neolao.omniretro.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import dev.neolao.omniretro.OmniRetroApplication
import dev.neolao.omniretro.folder.TreeFolder
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import dev.neolao.omniretro.rom.coreOf
import dev.neolao.omniretro.save.FolderChoice
import dev.neolao.omniretro.save.chooseFolder
import dev.neolao.omniretro.share.MadeOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val LOG_TAG = "OmniRetro"
private const val READ_WRITE = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

/** What this device and app version are, as written into the files made in the config folder and the shared configs. */
fun deviceMadeOn(context: Context): MadeOn {
    val version =
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName
            .orEmpty()
    return MadeOn(Build.MODEL, Build.MANUFACTURER, Build.VERSION.RELEASE, version)
}

/** The settings kept on the phone: today's behaviour, used while no config folder is chosen. */
fun localConfigStore(context: Context): LocalConfigStore {
    val app = context.applicationContext
    return LocalConfigStore(
        CoreOptionsStore(settingsFile(app)),
        { Settings(app).display(it) },
        { system, value -> Settings(app).setDisplay(system, value) },
    )
}

/** Where the settings go now. Blocking: call off the main thread. */
fun configRoot(context: Context): ConfigRoot {
    val stored = Settings(context).configFolderUri
    val resolver = context.contentResolver
    val permitted =
        resolver.persistedUriPermissions.any {
            it.uri.toString() == stored && it.isReadPermission && it.isWritePermission
        }
    return resolveConfigRoot(stored, permitted) { uri ->
        val root = TreeFolder.root(resolver, Uri.parse(uri))
        ConfigRoot.Chosen(root, root.displayName())
    }
}

/** The store in use, the config folder when one is chosen, read fresh at each call. */
suspend fun activeConfigStore(context: Context): ConfigStore {
    val root = withContext(Dispatchers.IO) { configRoot(context) }
    return configStoreOf(root, localConfigStore(context), deviceMadeOn(context))
}

/** What a pick of the config folder did: [First] when none was stored before, the only time local data is copied. */
enum class ConfigChoice { Refused, First, Replaced }

fun configChoiceOf(
    choice: FolderChoice,
    previousUri: String?,
): ConfigChoice {
    if (choice == FolderChoice.Refused) {
        return ConfigChoice.Refused
    }
    if (previousUri == null) {
        return ConfigChoice.First
    }
    return ConfigChoice.Replaced
}

/**
 * Adopts the folder picked as [tree] for settings, if it passes the write probe. Blocking: call off the main thread.
 * The previous folder's files are not touched.
 */
fun chooseConfigFolder(
    context: Context,
    tree: Uri,
): ConfigChoice {
    val resolver = context.contentResolver
    val settings = Settings(context)
    try {
        resolver.takePersistableUriPermission(tree, READ_WRITE)
    } catch (e: SecurityException) {
        Log.w(LOG_TAG, "Cannot keep access to $tree", e)
        return ConfigChoice.Refused
    }
    val previous = settings.configFolderUri
    val choice =
        chooseFolder(
            TreeFolder.root(resolver, tree),
            tree.toString(),
            previous,
            { settings.configFolderUri = it },
            { releaseConfigGrant(context, it) },
        )
    return configChoiceOf(choice, previous)
}

/** Goes back to the settings of the app: the folder and its files stay as they are. */
fun useAppStorageForConfig(context: Context) {
    val settings = Settings(context)
    val previous = settings.configFolderUri
    settings.configFolderUri = null
    if (previous != null) {
        releaseConfigGrant(context, previous)
    }
}

/** Copies the local settings missing from the chosen folder into it; the number of files written, null when it cannot be reached. */
suspend fun copyLocalConfigToFolder(
    context: Context,
    games: List<Game>,
): Int? {
    val root = withContext(Dispatchers.IO) { configRoot(context) }
    if (root !is ConfigRoot.Chosen) {
        return null
    }
    val options = CoreOptionsStore(settingsFile(context.applicationContext))
    val config =
        withContext(Dispatchers.IO) {
            localConfigOf(
                systems = KNOWN_SYSTEMS.toList(),
                values = { options.systemValues(it) },
                display = { Settings(context).display(it) },
                games = games,
                overridesOf = { options.game(it) },
                coreOf = { coreOf(it)?.id },
            )
        }
    val result = FolderConfigStore(root.folder, deviceMadeOn(context)).adopt(config)
    if (result is ConfigResult.Ready) {
        return result.value
    }
    return null
}

/** Whether the config folder answers; false for a chosen folder that cannot be reached. */
suspend fun configReachable(context: Context): Boolean {
    val store = activeConfigStore(context)
    return store.systemValues(KNOWN_SYSTEMS.first()) is ConfigResult.Ready
}

/** The library games of the app, the ones a first choice may copy overrides for. */
fun libraryGames(context: Context) =
    (context.applicationContext as OmniRetroApplication)
        .library.state.value.games

private fun releaseConfigGrant(
    context: Context,
    uri: String,
) {
    // The save folder keeps the same tree with both grants, a ROM folder needs the read grant.
    val settings = Settings(context)
    val id = romFolderId(uri)
    val save = settings.saveFolderUri
    if (save != null && romFolderId(save) == id) {
        return
    }
    val isRomFolder = settings.romFolderUris.any { romFolderId(it) == id }
    val flags = if (isRomFolder) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else READ_WRITE
    try {
        context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), flags)
    } catch (e: SecurityException) {
        Log.w(LOG_TAG, "Cannot release access to $uri", e)
    }
}
