package dev.neolao.omniretro.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.OmniRetroApplication
import dev.neolao.omniretro.R
import dev.neolao.omniretro.cover.FetchProblem
import dev.neolao.omniretro.cover.FetchState
import dev.neolao.omniretro.cover.FetchStatus
import dev.neolao.omniretro.cover.ScreenScraperAccess
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.GROUP_NOTE_PADDING
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.StatusKind
import dev.neolao.omniretro.ui.StatusLine
import dev.neolao.omniretro.ui.SwitchRow
import kotlinx.coroutines.launch
import java.io.IOException

@Composable
fun ScreenScraperRows() {
    val context = LocalContext.current
    val app = context.applicationContext as OmniRetroApplication
    val settings = Settings(context)
    val scope = rememberCoroutineScope()
    val status by app.coverFetcher.status.collectAsState()
    val fetched by app.fetchedCovers.byGame.collectAsState()
    var enabled by remember { mutableStateOf(settings.screenScraperEnabled) }
    var access by remember { mutableStateOf(settings.screenScraperAccess()) }
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var deleteFailed by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    // A write to the settings file can fail: the screen then keeps what is stored and says so.
    fun stored(write: () -> Unit): Boolean {
        try {
            write()
        } catch (_: IOException) {
            saveFailed = true
            return false
        }
        saveFailed = false
        return true
    }
    SwitchRow(
        label = stringResource(R.string.settings_screenscraper),
        description = stringResource(R.string.settings_screenscraper_hint),
        checked = enabled,
        onCheckedChange = {
            if (stored { settings.screenScraperEnabled = it }) {
                enabled = it
                app.coverFetcher.startOver()
                editing = it && !access.isComplete
            }
        },
    )
    if (enabled) {
        ListRow(
            label = stringResource(R.string.settings_screenscraper_access),
            showChevron = true,
            onClick = { editing = true },
        )
        AccessStatus(access, status)
    }
    if (fetched.isNotEmpty()) {
        ListRow(
            label = stringResource(R.string.settings_screenscraper_delete),
            trailing = fetched.size.toString(),
            onClick = { deleting = true },
        )
    }
    if (saveFailed) {
        SettingsStatus(StatusKind.Error, stringResource(R.string.settings_screenscraper_save_failed))
    }
    if (deleteFailed) {
        SettingsStatus(StatusKind.Error, stringResource(R.string.settings_screenscraper_delete_failed))
    }
    if (editing) {
        AccessDialog(
            stored = access,
            onDismiss = { editing = false },
            onSave = {
                if (stored { settings.saveScreenScraperAccess(it) }) {
                    access = it
                    app.coverFetcher.startOver()
                    editing = false
                }
            },
        )
    }
    if (deleting) {
        DeleteDialog(
            onDismiss = { deleting = false },
            onDelete = {
                deleting = false
                scope.launch {
                    deleteFailed = !app.fetchedCovers.clear()
                    app.coverFetcher.startOver()
                }
            },
        )
    }
}

@Composable
private fun AccessStatus(
    access: ScreenScraperAccess,
    status: FetchStatus,
) {
    if (!access.isComplete) {
        SettingsStatus(StatusKind.Warning, stringResource(R.string.settings_screenscraper_incomplete))
        return
    }
    when (val state = status.state) {
        is FetchState.Problem -> SettingsStatus(StatusKind.Error, stringResource(problemText(state.kind)))
        FetchState.Working -> SettingsStatus(StatusKind.Info, stringResource(R.string.settings_screenscraper_working))
        FetchState.Idle ->
            if (status.found > 0) {
                SettingsStatus(
                    StatusKind.Success,
                    pluralStringResource(R.plurals.settings_screenscraper_found, status.found, status.found),
                )
            }
    }
}

private fun problemText(problem: FetchProblem): Int =
    when (problem) {
        FetchProblem.OverQuota -> R.string.settings_screenscraper_quota
        FetchProblem.Refused -> R.string.settings_screenscraper_refused
        FetchProblem.Unreachable -> R.string.settings_screenscraper_unreachable
    }

@Composable
private fun SettingsStatus(
    kind: StatusKind,
    text: String,
) = StatusLine(kind, text, Modifier.padding(GROUP_NOTE_PADDING))

/** The four texts of the access; it can be saved complete, or empty to forget it. */
@Composable
private fun AccessDialog(
    stored: ScreenScraperAccess,
    onDismiss: () -> Unit,
    onSave: (ScreenScraperAccess) -> Unit,
) {
    var devId by remember { mutableStateOf(stored.devId) }
    var devPassword by remember { mutableStateOf(stored.devPassword) }
    var userId by remember { mutableStateOf(stored.userId) }
    var userPassword by remember { mutableStateOf(stored.userPassword) }
    val typed = ScreenScraperAccess(devId.trim(), devPassword.trim(), userId.trim(), userPassword.trim())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_screenscraper_access)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_screenscraper_access_hint))
                AccessField(R.string.settings_screenscraper_dev_id, devId, secret = false) { devId = it }
                AccessField(
                    R.string.settings_screenscraper_dev_password,
                    devPassword,
                    secret = true,
                ) { devPassword = it }
                AccessField(R.string.settings_screenscraper_user_id, userId, secret = false) { userId = it }
                AccessField(R.string.settings_screenscraper_user_password, userPassword, secret = true) {
                    userPassword =
                        it
                }
            }
        },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
        },
        confirmButton = {
            AppButton(ButtonKind.Text, onClick = { onSave(typed) }, enabled = typed.isComplete || typed.isEmpty) {
                Text(stringResource(R.string.settings_screenscraper_save))
            }
        },
    )
}

@Composable
private fun AccessField(
    label: Int,
    text: String,
    secret: Boolean,
    onChange: (String) -> Unit,
) {
    var shown = VisualTransformation.None
    var keyboard = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next)
    if (secret) {
        shown = PasswordVisualTransformation()
        keyboard = keyboard.copy(keyboardType = KeyboardType.Password)
    }
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        singleLine = true,
        visualTransformation = shown,
        keyboardOptions = keyboard,
    )
}

@Composable
private fun DeleteDialog(
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_screenscraper_delete_title)) },
        text = { Text(stringResource(R.string.settings_screenscraper_delete_message)) },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
        },
        confirmButton = {
            AppButton(ButtonKind.Destructive, onClick = onDelete) {
                Text(stringResource(R.string.settings_screenscraper_delete_confirm))
            }
        },
    )
}
