package dev.neolao.omniretro.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.save.saveLock
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.GroupNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The current config folder, the Choose folder and Use app storage actions. [onChanged] is called each time the
 * folder in use changed, so the settings shown are read again.
 */
@Composable
fun ConfigFolderSection(onChanged: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var root by remember { mutableStateOf<ConfigRoot?>(null) }
    var reachable by remember { mutableStateOf(true) }
    var notice by remember { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        val current = withContext(Dispatchers.IO) { configRoot(context) }
        root = current
        reachable = current is ConfigRoot.AppStorage || (current is ConfigRoot.Chosen && configReachable(context))
    }

    fun choose(tree: Uri) {
        notice = null
        scope.launch {
            val choice = withContext(Dispatchers.IO) { saveLock.withLock { chooseConfigFolder(context, tree) } }
            if (choice == ConfigChoice.Refused) {
                notice = context.getString(R.string.config_folder_refused)
                return@launch
            }
            refresh()
            if (choice == ConfigChoice.First) {
                val copied = copyLocalConfigToFolder(context, libraryGames(context))
                if (copied != null && copied > 0) {
                    notice = context.getString(R.string.config_folder_copied, copied)
                }
            }
            onChanged()
        }
    }

    fun useAppStorage() {
        notice = null
        scope.launch {
            withContext(Dispatchers.IO) { useAppStorageForConfig(context) }
            refresh()
            onChanged()
        }
    }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                choose(uri)
            }
        }

    // The folder may have been disconnected while away: check it each time the screen is shown.
    RefreshOnResume(scope) {
        refresh()
        onChanged()
    }

    Column {
        Text(
            stateText(root, reachable),
            Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        AppButton(ButtonKind.Secondary, onClick = { picker.launch(null) }, modifier = Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.setup_choose_folder))
        }
        if (root !is ConfigRoot.AppStorage && root != null) {
            AppButton(ButtonKind.Secondary, onClick = { useAppStorage() }, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.config_folder_use_app_storage))
            }
            GroupNote(stringResource(R.string.config_folder_use_app_storage_note))
        }
        notice?.let { GroupNote(it) }
    }
}

@Composable
private fun stateText(
    root: ConfigRoot?,
    reachable: Boolean,
): String {
    if (root is ConfigRoot.Chosen && reachable) {
        return root.displayName
    }
    if (root is ConfigRoot.Chosen || root is ConfigRoot.Unavailable) {
        return stringResource(R.string.config_folder_unreachable)
    }
    return stringResource(R.string.settings_save_folder_app_storage)
}
