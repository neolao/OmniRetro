package dev.neolao.omniretro.sync

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.formatTakenAt
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.GroupNote
import dev.neolao.omniretro.ui.StatusKind
import dev.neolao.omniretro.ui.StatusLine
import dev.neolao.omniretro.ui.rememberIsTelevision

private val BUTTON_TOP = 8.dp

/** The sign-in to Google Drive and the state of the last sync. */
@Composable
fun DriveSection(
    status: DriveStatus,
    onSignIn: () -> Unit,
    onCancelSignIn: () -> Unit,
    onSync: () -> Unit,
    onSignOut: () -> Unit,
) {
    GroupNote(stringResource(R.string.drive_about))
    // Announced as it changes; the buttons stay out of it.
    Column(Modifier.padding(horizontal = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }) { StatusText(status) }
    when (val signIn = status.signIn) {
        SignInState.NotConfigured -> Unit
        is SignInState.SignedOut -> DriveButton(R.string.drive_sign_in, onSignIn)
        SignInState.AskingCode -> DriveButton(R.string.settings_cancel, onCancelSignIn)
        is SignInState.WaitingForPlayer -> {
            if (!rememberIsTelevision()) {
                CodeButtons(signIn.code)
            }
            DriveButton(R.string.settings_cancel, onCancelSignIn)
        }
        SignInState.SignedIn -> {
            DriveButton(R.string.drive_sync_now, onSync, enabled = !status.syncing)
            DriveButton(R.string.drive_sign_out, onSignOut, kind = ButtonKind.Text)
        }
    }
}

@Composable
private fun DriveButton(
    label: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
    kind: ButtonKind = ButtonKind.Secondary,
) {
    AppButton(kind, onClick, Modifier.padding(top = BUTTON_TOP), enabled) { Text(stringResource(label)) }
}

@Composable
private fun StatusText(status: DriveStatus) {
    when (val signIn = status.signIn) {
        SignInState.NotConfigured -> StatusLine(StatusKind.Warning, stringResource(R.string.drive_not_configured))
        SignInState.AskingCode -> StatusLine(StatusKind.Info, stringResource(R.string.drive_connecting))
        is SignInState.WaitingForPlayer -> {
            Text(stringResource(R.string.drive_code_hint, signIn.code.url))
            Text(signIn.code.userCode, style = MaterialTheme.typography.displaySmall)
        }
        is SignInState.SignedOut ->
            signIn.failure?.let {
                StatusLine(
                    StatusKind.Error,
                    stringResource(failureText(it)),
                )
            }
        SignInState.SignedIn -> SyncText(status)
    }
    status.problem?.let { StatusLine(StatusKind.Error, stringResource(problemText(it))) }
}

@Composable
private fun SyncText(status: DriveStatus) {
    if (status.syncing) {
        StatusLine(StatusKind.Info, stringResource(R.string.drive_syncing))
    } else if (status.lastSyncAt != null) {
        StatusLine(StatusKind.Success, stringResource(R.string.drive_last_sync, formatTakenAt(status.lastSyncAt)))
    }
}

@Composable
private fun CodeButtons(code: SignInCode) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    DriveButton(R.string.drive_copy_and_open, {
        clipboard.setText(AnnotatedString(code.userCode))
        openPage(context, code.url)
    })
}

private fun openPage(
    context: Context,
    url: String,
) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        // No browser here: the page and the code stay on the screen for another device.
    }
}

private fun failureText(failure: SignInResult): Int =
    when (failure) {
        SignInResult.Refused -> R.string.drive_refused
        SignInResult.Expired -> R.string.drive_expired
        SignInResult.NoNetwork -> R.string.drive_sign_in_network
        SignInResult.Rejected, is SignInResult.SignedIn -> R.string.drive_rejected
    }
