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
import dev.neolao.omniretro.cover.LibraryCoverSearch
import dev.neolao.omniretro.cover.LibrarySearchState
import dev.neolao.omniretro.cover.ScreenScraperAccount
import dev.neolao.omniretro.cover.ScreenScraperMode
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.GROUP_NOTE_PADDING
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.StatusKind
import dev.neolao.omniretro.ui.StatusLine
import kotlinx.coroutines.launch
import java.io.IOException

/** The ScreenScraper choice and account, only in a build that can ask it; the covers already found can always be deleted. */
@Composable
fun ScreenScraperRows() {
    val context = LocalContext.current
    val app = context.applicationContext as OmniRetroApplication
    val settings = Settings(context)
    val scope = rememberCoroutineScope()
    val status by app.coverFetcher.status.collectAsState()
    val search by app.libraryCoverSearch.state.collectAsState()
    val fetched by app.fetchedCovers.byGame.collectAsState()
    val offered = remember { settings.screenScraperDeveloper() != null }
    var mode by remember { mutableStateOf(settings.screenScraperMode) }
    var choosing by remember { mutableStateOf(false) }
    var account by remember { mutableStateOf(settings.screenScraperAccount()) }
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
    if (offered) {
        ListRow(
            label = stringResource(R.string.settings_screenscraper),
            supporting = stringResource(modeName(mode)),
            showChevron = true,
            onClick = { choosing = true },
        )
        if (mode.allowsSearch) {
            ListRow(
                label = stringResource(R.string.settings_screenscraper_account),
                showChevron = true,
                onClick = { editing = true },
            )
            LibrarySearchRows(search, app.libraryCoverSearch)
        }
        if (mode.asksByItself) {
            FetchStatusLine(status)
        }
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
    if (choosing) {
        val modes = ScreenScraperMode.entries
        ChoiceDialog(
            title = stringResource(R.string.settings_screenscraper),
            labels = modes.map { stringResource(modeName(it)) },
            descriptions = modes.map { stringResource(modeDescription(it)) },
            selected = modes.indexOf(mode),
            onPick = {
                choosing = false
                if (stored { settings.screenScraperMode = modes[it] }) {
                    mode = modes[it]
                    app.coverFetcher.startOver()
                }
            },
            onDismiss = { choosing = false },
        )
    }
    if (editing) {
        AccountDialog(
            stored = account,
            onDismiss = { editing = false },
            onSave = {
                if (stored { settings.saveScreenScraperAccount(it) }) {
                    account = it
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
private fun FetchStatusLine(status: FetchStatus) {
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

/** One row whether the search runs or not, so that the focus stays on it when it turns into the progress with Stop. */
@Composable
private fun LibrarySearchRows(
    state: LibrarySearchState,
    search: LibraryCoverSearch,
) {
    var label = stringResource(R.string.settings_screenscraper_search)
    var trailing: String? = null
    var onClick = search::start
    if (state is LibrarySearchState.Running) {
        label = stringResource(R.string.settings_screenscraper_search_progress, state.done, state.total, state.found)
        trailing = stringResource(R.string.settings_screenscraper_search_stop)
        onClick = search::stop
    }
    ListRow(label = label, trailing = trailing, onClick = onClick)
    if (state is LibrarySearchState.Ended) {
        LibrarySearchResult(state)
    }
}

@Composable
private fun LibrarySearchResult(state: LibrarySearchState.Ended) {
    if (state.problem != null) {
        SettingsStatus(StatusKind.Error, stringResource(librarySearchProblemText(state.problem)))
    }
    if (state.found > 0) {
        SettingsStatus(
            StatusKind.Success,
            pluralStringResource(R.plurals.settings_screenscraper_found, state.found, state.found),
        )
    }
    if (state.found == 0 && state.problem == null) {
        SettingsStatus(StatusKind.Info, stringResource(R.string.settings_screenscraper_search_none))
    }
}

/** The texts of the automatic search say OmniRetro tries again by itself, which a search the player starts does not. */
private fun librarySearchProblemText(problem: FetchProblem): Int =
    when (problem) {
        FetchProblem.TooFast -> R.string.cover_search_too_fast
        FetchProblem.DailyLimit -> R.string.settings_screenscraper_search_daily_limit
        FetchProblem.Refused -> R.string.settings_screenscraper_refused
        FetchProblem.Unreachable -> R.string.cover_search_unreachable
    }

private fun modeName(mode: ScreenScraperMode): Int =
    when (mode) {
        ScreenScraperMode.OFF -> R.string.display_off
        ScreenScraperMode.ON_DEMAND -> R.string.settings_screenscraper_on_demand
        ScreenScraperMode.AUTOMATIC -> R.string.settings_screenscraper_automatic
    }

private fun modeDescription(mode: ScreenScraperMode): Int =
    when (mode) {
        ScreenScraperMode.OFF -> R.string.settings_screenscraper_off_description
        ScreenScraperMode.ON_DEMAND -> R.string.settings_screenscraper_on_demand_description
        ScreenScraperMode.AUTOMATIC -> R.string.settings_screenscraper_automatic_description
    }

internal fun problemText(problem: FetchProblem): Int =
    when (problem) {
        FetchProblem.TooFast -> R.string.settings_screenscraper_too_fast
        FetchProblem.DailyLimit -> R.string.settings_screenscraper_daily_limit
        FetchProblem.Refused -> R.string.settings_screenscraper_refused
        FetchProblem.Unreachable -> R.string.settings_screenscraper_unreachable
    }

@Composable
private fun SettingsStatus(
    kind: StatusKind,
    text: String,
) = StatusLine(kind, text, Modifier.padding(GROUP_NOTE_PADDING))

/** Saved whole, or empty to forget the account. */
@Composable
private fun AccountDialog(
    stored: ScreenScraperAccount,
    onDismiss: () -> Unit,
    onSave: (ScreenScraperAccount) -> Unit,
) {
    var login by remember { mutableStateOf(stored.login) }
    var password by remember { mutableStateOf(stored.password) }
    val typed = ScreenScraperAccount(login.trim(), password.trim())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_screenscraper_account)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_screenscraper_account_hint))
                AccountField(R.string.settings_screenscraper_login, login, secret = false) { login = it }
                AccountField(R.string.settings_screenscraper_password, password, secret = true) { password = it }
            }
        },
        dismissButton = {
            AppButton(ButtonKind.Text, onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
        },
        confirmButton = {
            AppButton(ButtonKind.Text, onClick = { onSave(typed) }, enabled = typed.isWholeOrAbsent) {
                Text(stringResource(R.string.settings_screenscraper_save))
            }
        },
    )
}

@Composable
private fun AccountField(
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
