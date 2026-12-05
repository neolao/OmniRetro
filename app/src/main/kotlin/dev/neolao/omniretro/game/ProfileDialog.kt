package dev.neolao.omniretro.game

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.settings.Choice
import dev.neolao.omniretro.touch.ProfileOption
import dev.neolao.omniretro.touch.gamesText

private const val GAMES_SHOWN = 5

/**
 * The touch profiles of the played game's system and orientation. [usedName] is the profile the game uses; the
 * lists are read when the dialog needs them, not at every recomposition.
 */
class ProfileActions(
    val usedName: String,
    val options: () -> List<ProfileOption>,
    val gamesOfUsed: () -> List<String>,
    val newName: () -> String,
    /** Picks the profile for this game; the system default is no choice of its own. */
    val onPick: (Int) -> Unit,
    /** Adds a profile and picks it for this game; [fromUsed] starts it from the layout in use. */
    val onCreate: (String, Boolean) -> Unit,
    val onRename: (String) -> Unit,
    val onDelete: () -> Unit,
)

private enum class ProfileStep { List, New, Rename, Delete }

/** The profile list with its New, Rename and Delete steps; [onClose] goes back to the pause menu. */
@Composable
fun ProfilesDialog(
    actions: ProfileActions,
    onClose: () -> Unit,
) {
    var step by remember { mutableStateOf(ProfileStep.List) }
    val options = remember(actions) { actions.options() }
    val back = { step = ProfileStep.List }
    when (step) {
        ProfileStep.List -> ProfileList(actions, options, onClose, onStep = { step = it })
        ProfileStep.New ->
            NewProfile(actions, onCancel = back, onDone = { name, fromUsed ->
                actions.onCreate(name, fromUsed)
                onClose()
            })
        ProfileStep.Rename ->
            RenameProfile(actions.usedName, onCancel = back, onDone = {
                actions.onRename(it)
                back()
            })
        ProfileStep.Delete ->
            DeleteProfile(actions, onCancel = back, onDone = {
                actions.onDelete()
                onClose()
            })
    }
}

@Composable
private fun ProfileList(
    actions: ProfileActions,
    options: List<ProfileOption>,
    onClose: () -> Unit,
    onStep: (ProfileStep) -> Unit,
) {
    val deletable = options.firstOrNull { it.checked }?.deletable == true
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.profiles_title)) },
        text = {
            Column {
                for (option in options) {
                    Choice(
                        label = optionLabel(option),
                        selected = option.checked,
                        enabled = true,
                        onClick = {
                            actions.onPick(option.id)
                            onClose()
                        },
                    )
                }
                Row(Modifier.padding(top = 8.dp)) {
                    TextButton(onClick = { onStep(ProfileStep.New) }) {
                        Text(stringResource(R.string.profiles_new))
                    }
                    TextButton(onClick = { onStep(ProfileStep.Rename) }) {
                        Text(stringResource(R.string.profiles_rename))
                    }
                    TextButton(onClick = { onStep(ProfileStep.Delete) }, enabled = deletable) {
                        Text(stringResource(R.string.profiles_delete))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.profiles_close)) } },
    )
}

@Composable
private fun optionLabel(option: ProfileOption): String {
    if (option.isDefault) {
        return stringResource(R.string.profiles_default_mark, option.name)
    }
    return option.name
}

@Composable
private fun NewProfile(
    actions: ProfileActions,
    onCancel: () -> Unit,
    onDone: (String, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(actions.newName()) }
    var fromUsed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.profiles_new)) },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, singleLine = true)
                Choice(
                    label = stringResource(R.string.profiles_from_default),
                    selected = !fromUsed,
                    enabled = true,
                    onClick = { fromUsed = false },
                )
                Choice(
                    label = stringResource(R.string.profiles_from_copy, actions.usedName),
                    selected = fromUsed,
                    enabled = true,
                    onClick = { fromUsed = true },
                )
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.settings_cancel)) } },
        confirmButton = {
            TextButton(onClick = { onDone(name, fromUsed) }) { Text(stringResource(R.string.profiles_create)) }
        },
    )
}

@Composable
private fun RenameProfile(
    current: String,
    onCancel: () -> Unit,
    onDone: (String) -> Unit,
) {
    var name by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.profiles_rename)) },
        text = { OutlinedTextField(name, { name = it }, singleLine = true) },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.settings_cancel)) } },
        confirmButton = { TextButton(onClick = { onDone(name) }) { Text(stringResource(R.string.profiles_rename)) } },
    )
}

@Composable
private fun DeleteProfile(
    actions: ProfileActions,
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    val games = remember(actions) { gamesText(actions.gamesOfUsed(), GAMES_SHOWN) }
    var message = stringResource(R.string.profiles_delete_message)
    if (games.isNotEmpty()) {
        message = stringResource(R.string.profiles_delete_games_message, games)
    }
    // Cancel is the dismiss button and Delete the confirm one: focus starts on Cancel.
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.profiles_delete_title, actions.usedName)) },
        text = { Text(message) },
        dismissButton = {
            TextButton(onClick = onCancel, modifier = Modifier.focusRequester(cancelFocus)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
        confirmButton = { TextButton(onClick = onDone) { Text(stringResource(R.string.profiles_delete)) } },
    )
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
}
