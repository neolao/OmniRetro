package dev.neolao.omniretro.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.neolao.omniretro.R
import dev.neolao.omniretro.folder.isUsablePickerPackage

private const val LOG_TAG = "OmniRetro"

// The value of DocumentsContract.EXTRA_PROMPT (API 26), ignored by the picker of older versions.
private const val EXTRA_PROMPT = "android.provider.extra.PROMPT"

/** The folder a pick is for: the title of the folder browser says it, and the BIOS prompt of the system picker. */
enum class FolderRole { Rom, Save, Bios, Config }

/** A pick of [role]; [ownBrowser] skips the system picker. */
class FolderRequest(
    val role: FolderRole,
    val ownBrowser: Boolean = false,
)

/** Whether the system folder picker works on this device; a television answers the request with a stub that does nothing. */
fun isSystemPickerAvailable(context: Context): Boolean {
    val request = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
    val resolved = context.packageManager.resolveActivity(request, PackageManager.MATCH_DEFAULT_ONLY)
    return isUsablePickerPackage(resolved?.activityInfo?.packageName)
}

/** Whether the system folder picker works here, read once. Where it is missing the file picker and the share sheet are too: Open a ROM and the config import and export are hidden. */
@Composable
fun rememberIsSystemPickerAvailable(): Boolean {
    val context = LocalContext.current
    return remember { isSystemPickerAvailable(context) }
}

/** Picks a folder with the system picker, or with the app's own browser when the system has none. */
class PickFolder : ActivityResultContract<FolderRequest, Uri?>() {
    override fun createIntent(
        context: Context,
        input: FolderRequest,
    ): Intent {
        if (input.ownBrowser || !isSystemPickerAvailable(context)) {
            return FolderBrowserActivity.intent(context, input.role)
        }
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        if (input.role == FolderRole.Bios) {
            intent.putExtra(EXTRA_PROMPT, context.getString(R.string.settings_bios_picker_prompt))
        }
        return intent
    }

    override fun parseResult(
        resultCode: Int,
        intent: Intent?,
    ): Uri? {
        if (resultCode != Activity.RESULT_OK) {
            return null
        }
        return intent?.data
    }
}

/**
 * Opens the folder pick of a [FolderRole]. The picker found at the check can be gone at launch (its app removed or
 * disabled meanwhile): the launch then falls back to the app's own browser.
 */
class FolderPicker(
    private val launcher: ActivityResultLauncher<FolderRequest>,
) {
    fun launch(role: FolderRole) {
        try {
            launcher.launch(FolderRequest(role))
        } catch (e: ActivityNotFoundException) {
            Log.w(LOG_TAG, "No folder picker answers: using the folder browser", e)
            launcher.launch(FolderRequest(role, ownBrowser = true))
        }
    }
}

/** The picker of a screen; [onPicked] gets the chosen tree, null when the pick was cancelled. */
@Composable
fun rememberFolderPicker(onPicked: (Uri?) -> Unit): FolderPicker {
    val launcher = rememberLauncherForActivityResult(PickFolder(), onPicked)
    return remember(launcher) { FolderPicker(launcher) }
}

/** The picker of an activity, to register before it starts. */
fun ComponentActivity.registerFolderPicker(onPicked: (Uri?) -> Unit): FolderPicker =
    FolderPicker(registerForActivityResult(PickFolder(), onPicked))
