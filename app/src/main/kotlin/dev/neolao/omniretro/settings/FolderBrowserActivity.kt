package dev.neolao.omniretro.settings

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.neolao.omniretro.R
import dev.neolao.omniretro.folder.AccessAnswer
import dev.neolao.omniretro.folder.BrowserPlace
import dev.neolao.omniretro.folder.DirectoryDocuments
import dev.neolao.omniretro.folder.Listing
import dev.neolao.omniretro.folder.StorageVolume
import dev.neolao.omniretro.folder.accessAnswerAfter
import dev.neolao.omniretro.folder.browserPlace
import dev.neolao.omniretro.folder.hasStorageAccess
import dev.neolao.omniretro.folder.listingOf
import dev.neolao.omniretro.folder.parentIdOf
import dev.neolao.omniretro.folder.rootIdOf
import dev.neolao.omniretro.folder.storageVolumes
import dev.neolao.omniretro.folder.usesAllFilesAccess
import dev.neolao.omniretro.ui.AppButton
import dev.neolao.omniretro.ui.ButtonKind
import dev.neolao.omniretro.ui.EdgeToEdgeBars
import dev.neolao.omniretro.ui.FOCUS_RING_ROOM
import dev.neolao.omniretro.ui.ListRow
import dev.neolao.omniretro.ui.OmniRetroTheme
import dev.neolao.omniretro.ui.ScreenHeader
import dev.neolao.omniretro.ui.readingWidth
import dev.neolao.omniretro.ui.startFocus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val EXTRA_ROLE = "role"

/**
 * OmniRetro's own folder browser, for a device whose system folder picker is missing (ADR 042). It first gets the access
 * to files that the browser and the folders it hands out need, then lists the storage volumes and their folders. The
 * result is a document tree link of the app's own provider, like any picked folder.
 */
class FolderBrowserActivity : ComponentActivity() {
    private var accessAnswer by mutableStateOf(AccessAnswer.NotAsked)
    private var granted by mutableStateOf(false)
    private val settingsLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { onAccessAnswered() }
    private val permissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onAccessAnswered() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        granted = hasStorageAccess(this)
        val role = FolderRole.valueOf(requireNotNull(intent.getStringExtra(EXTRA_ROLE)))
        setContent {
            val dark = isDarkTheme(Settings(this).theme, isSystemInDarkTheme())
            EdgeToEdgeBars(dark)
            OmniRetroTheme(dark) {
                BrowserScreen(role)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        granted = hasStorageAccess(this)
    }

    private fun onAccessAnswered() {
        granted = hasStorageAccess(this)
        val answer = accessAnswerAfter(Build.VERSION.SDK_INT, granted, canAskAgain())
        if (answer != null) {
            accessAnswer = answer
        }
    }

    private fun canAskAgain(): Boolean =
        shouldShowRequestPermissionRationale(Manifest.permission.READ_EXTERNAL_STORAGE) ||
            shouldShowRequestPermissionRationale(Manifest.permission.WRITE_EXTERNAL_STORAGE)

    private fun openAppSettings() {
        val page =
            Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        try {
            settingsLauncher.launch(page)
        } catch (e: ActivityNotFoundException) {
            accessAnswer = AccessAnswer.NoSettingsScreen
        }
    }

    private fun requestAccess() {
        accessAnswer = AccessAnswer.NotAsked
        if (!usesAllFilesAccess(Build.VERSION.SDK_INT)) {
            permissionsLauncher.launch(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE),
            )
            return
        }
        val action = android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION
        try {
            settingsLauncher.launch(Intent(action, Uri.parse("package:$packageName")))
        } catch (e: ActivityNotFoundException) {
            accessAnswer = AccessAnswer.NoSettingsScreen
        }
    }

    private fun choose(folderId: String) {
        val tree = DocumentsContract.buildTreeDocumentUri(folderAuthority(packageName), folderId)
        setResult(Activity.RESULT_OK, Intent().setData(tree))
        finish()
    }

    @Composable
    private fun BrowserScreen(role: FolderRole) {
        val title = stringResource(titleOf(role))
        Column(Modifier.safeDrawingPadding().readingWidth().fillMaxHeight()) {
            if (granted) {
                FolderBrowser(title)
            } else {
                AccessRequest(title)
            }
        }
    }

    @Composable
    private fun AccessRequest(title: String) {
        BackHandler { finish() }
        ScreenHeader(title, onBack = { finish() })
        Column(Modifier.padding(horizontal = 16.dp).startFocus(accessAnswer)) {
            if (accessAnswer == AccessAnswer.NotAsked) {
                Text(stringResource(R.string.folder_browser_access_explanation), Modifier.padding(vertical = 16.dp))
                AppButton(ButtonKind.Primary, onClick = { requestAccess() }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.folder_browser_allow_access))
                }
                return@Column
            }
            var message = R.string.folder_browser_access_refused
            var primary = R.string.states_retry
            var onPrimary = { requestAccess() }
            if (accessAnswer == AccessAnswer.NoSettingsScreen) {
                message = R.string.folder_browser_no_settings_screen
            }
            if (accessAnswer == AccessAnswer.RefusedForGood) {
                message = R.string.folder_browser_access_refused_for_good
                primary = R.string.update_open_settings
                onPrimary = { openAppSettings() }
            }
            Text(stringResource(message), Modifier.padding(vertical = 16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(ButtonKind.Primary, onClick = onPrimary) { Text(stringResource(primary)) }
                AppButton(ButtonKind.Secondary, onClick = { finish() }) { Text(stringResource(R.string.states_back)) }
            }
        }
    }

    @Composable
    private fun FolderBrowser(title: String) {
        // The folder shown, null for the list of storage volumes: kept over a rotation and a restart of the process.
        var folder by rememberSaveable { mutableStateOf<String?>(null) }
        val volumes by produceState<List<StorageVolume>?>(null) {
            value = withContext(Dispatchers.IO) { storageVolumes(this@FolderBrowserActivity) }
        }
        val place = browserPlace(volumes, folder)
        val documents = remember(volumes) { DirectoryDocuments(volumes.orEmpty()) }
        val listing by produceState<Listing>(Listing.Loading, place, documents) {
            value = Listing.Loading
            if (place is BrowserPlace.Folder) {
                value = withContext(Dispatchers.IO) { listingOf(documents, place.id) }
            }
        }
        val goUp = {
            if (place is BrowserPlace.Folder) {
                folder = parentIdOf(place.id)
            } else {
                finish()
            }
        }
        BackHandler(onBack = goUp)
        ScreenHeader(title, onBack = goUp)
        // Asked again when the volumes or the folders arrive: until then only the header's Back can hold the focus.
        Column(Modifier.padding(horizontal = 16.dp).startFocus(Triple(place::class, folder, listing::class))) {
            when (place) {
                BrowserPlace.LoadingVolumes ->
                    Text(
                        stringResource(R.string.folder_browser_loading),
                        Modifier.padding(vertical = 16.dp),
                    )
                BrowserPlace.Volumes -> VolumeList(volumes.orEmpty()) { folder = rootIdOf(it.id) }
                is BrowserPlace.Folder ->
                    FolderView(
                        place,
                        listing,
                        onOpen = { folder = it },
                        onChoose = { choose(place.id) },
                    )
            }
        }
    }

    @Composable
    private fun FolderView(
        place: BrowserPlace.Folder,
        listing: Listing,
        onOpen: (String) -> Unit,
        onChoose: () -> Unit,
    ) {
        Text(place.path, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium)
        if (listing != Listing.Unreadable) {
            AppButton(ButtonKind.Primary, onClick = onChoose, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.folder_browser_use_folder))
            }
        }
        FolderList(listing, onOpen)
    }

    @Composable
    private fun VolumeList(
        volumes: List<StorageVolume>,
        onOpen: (StorageVolume) -> Unit,
    ) {
        LazyColumn(contentPadding = PaddingValues(FOCUS_RING_ROOM)) {
            items(volumes, key = { it.id }) { volume ->
                ListRow(volume.title, onClick = { onOpen(volume) }, showChevron = true)
            }
        }
    }

    @Composable
    private fun FolderList(
        listing: Listing,
        onOpen: (String) -> Unit,
    ) {
        when (listing) {
            Listing.Loading -> Text(stringResource(R.string.folder_browser_loading), Modifier.padding(vertical = 16.dp))
            Listing.Unreadable ->
                Text(
                    stringResource(R.string.folder_browser_unreadable),
                    Modifier.padding(vertical = 16.dp),
                )
            is Listing.Folders -> {
                if (listing.folders.isEmpty()) {
                    Text(stringResource(R.string.folder_browser_empty), Modifier.padding(vertical = 16.dp))
                }
                LazyColumn(contentPadding = PaddingValues(FOCUS_RING_ROOM)) {
                    items(listing.folders, key = { it.id }) { row ->
                        ListRow(row.name, onClick = { onOpen(row.id) }, showChevron = true)
                    }
                }
            }
        }
    }

    private fun titleOf(role: FolderRole): Int =
        when (role) {
            FolderRole.Rom -> R.string.folder_browser_title_rom
            FolderRole.Save -> R.string.folder_browser_title_save
            FolderRole.Bios -> R.string.folder_browser_title_bios
            FolderRole.Config -> R.string.folder_browser_title_config
        }

    companion object {
        fun intent(
            context: Context,
            role: FolderRole,
        ): Intent = Intent(context, FolderBrowserActivity::class.java).putExtra(EXTRA_ROLE, role.name)
    }
}
