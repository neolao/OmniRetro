package dev.neolao.omniretro.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.neolao.omniretro.R
import dev.neolao.omniretro.cover.CustomCovers
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.gameKeyOf
import dev.neolao.omniretro.library.key
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.startFocus
import kotlinx.coroutines.launch

/** What the game menu does with a game's custom cover; [choose] opens the image picker, [remove] asks first. */
class CoverPicker(
    val choose: (Game) -> Unit,
    val remove: (Game) -> Unit,
)

/**
 * Picks an image for the game whose menu was opened and keeps it as its cover. An unreadable or too big file changes
 * nothing and says so; cancelling the picker says nothing. One work runs at a time: a second pick meanwhile is ignored.
 */
@Composable
fun rememberCoverPicker(covers: CustomCovers): CoverPicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var targetKey by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<Game?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    val invalid = stringResource(R.string.cover_image_invalid)
    val saveFailed = stringResource(R.string.cover_save_failed)
    val removeFailed = stringResource(R.string.cover_remove_failed)

    fun start(action: suspend () -> Unit) {
        if (working) {
            return
        }
        working = true
        scope.launch {
            try {
                action()
            } finally {
                working = false
            }
        }
    }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            // The key alone: Android may have restarted the app meanwhile, before the library is read again.
            val key = targetKey?.let { gameKeyOf(it) }
            if (uri != null && key != null) {
                start {
                    val jpeg = coverJpegOf(context, uri)
                    if (jpeg == null) {
                        notice = invalid
                    } else if (!covers.set(key, jpeg)) {
                        notice = saveFailed
                    }
                }
            }
        }
    val choose: (Game) -> Unit = { game ->
        if (!working) {
            targetKey = game.key.text
            picker.launch(arrayOf("image/*"))
        }
    }
    val remove: (Game) -> Unit = { game -> removing = game }
    removing?.let { game ->
        RemoveCoverDialog(
            title = game.title,
            onConfirm = {
                removing = null
                start {
                    if (!covers.remove(game.key)) {
                        notice = removeFailed
                    }
                }
            },
            onCancel = { removing = null },
        )
    }
    notice?.let { text -> NoticeDialog(text, onClose = { notice = null }) }
    return CoverPicker(choose, remove)
}

@Composable
private fun RemoveCoverDialog(
    title: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.cover_remove_title, title)) },
        text = { Text(stringResource(R.string.cover_remove_message)) },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onCancel, modifier = Modifier.startFocus()) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
        confirmButton = {
            AppButton(ButtonKind.Text, onClick = onConfirm) { Text(stringResource(R.string.cover_remove_confirm)) }
        },
    )
}
