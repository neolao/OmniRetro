package dev.neolao.omniretro.home

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.neolao.omniretro.settings.Settings
import dev.neolao.omniretro.sync.UPDATED_FROM_RELEASES
import dev.neolao.omniretro.update.CheckOrigin
import dev.neolao.omniretro.update.Fetch
import dev.neolao.omniretro.update.LaunchAction
import dev.neolao.omniretro.update.Release
import dev.neolao.omniretro.update.UpdateEvent
import dev.neolao.omniretro.update.UpdateState
import dev.neolao.omniretro.update.Version
import dev.neolao.omniretro.update.decodeRelease
import dev.neolao.omniretro.update.download
import dev.neolao.omniretro.update.encode
import dev.neolao.omniretro.update.fetchLatest
import dev.neolao.omniretro.update.launchAction
import dev.neolao.omniretro.update.on
import dev.neolao.omniretro.update.pendingUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Runs the update flow for the library screen: the launch check, the Settings check and the download.
 * It outlives a rotation, so an open dialog or a running download is kept.
 */
class UpdateModel(
    application: Application,
) : AndroidViewModel(application) {
    var state by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    /** False in a debug build and in one the releases do not hold: they never check. */
    val available =
        UPDATED_FROM_RELEASES && (application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) == 0

    /** Where the downloaded APK waits for the installer, in the folder the FileProvider shares. */
    val apk = File(File(application.cacheDir, "shared"), "OmniRetro-update.apk")

    private val installed: Version? =
        Version.parse(
            application.packageManager
                .getPackageInfo(application.packageName, 0)
                .versionName
                .orEmpty(),
        )
    private var downloading: Job? = null

    init {
        viewModelScope.launch { atLaunch() }
    }

    /** Applies [event], then starts the work the new state calls for. */
    fun send(event: UpdateEvent) {
        val before = state
        val after = before.on(event)
        state = after
        if (after is UpdateState.Checking && after.origin == CheckOrigin.Manual && before !is UpdateState.Checking) {
            viewModelScope.launch { check() }
        }
        if (after is UpdateState.Downloading && before !is UpdateState.Downloading) {
            startDownload(after.release)
        }
    }

    fun cancelDownload() {
        downloading?.cancel()
        send(UpdateEvent.Cancelled)
    }

    private suspend fun atLaunch() {
        val current = installed
        if (current == null) {
            return
        }
        val action = withContext(Dispatchers.IO) { launchActionNow(current) }
        if (action == LaunchAction.Nothing) {
            return
        }
        send(UpdateEvent.CheckStarted(CheckOrigin.Launch))
        if (action is LaunchAction.Show) {
            send(UpdateEvent.CheckFound(action.release, current))
            return
        }
        check()
        if (state != UpdateState.Idle) {
            return
        }
        // The day's check failed silently: the update already found is still offered.
        val remembered = withContext(Dispatchers.IO) { decodeRelease(Settings(getApplication()).rememberedUpdate) }
        val pending = pendingUpdate(remembered, current)
        if (pending != null) {
            send(UpdateEvent.CheckStarted(CheckOrigin.Launch))
            send(UpdateEvent.CheckFound(pending, current))
        }
    }

    private fun launchActionNow(current: Version): LaunchAction {
        val settings = Settings(getApplication())
        return launchAction(
            settings.checkForUpdates,
            available,
            settings.lastUpdateCheckAt,
            System.currentTimeMillis(),
            decodeRelease(settings.rememberedUpdate),
            current,
        )
    }

    private suspend fun check() {
        val current = installed
        if (current == null) {
            send(UpdateEvent.CheckFailed)
            return
        }
        when (val fetch = fetchLatest()) {
            is Fetch.Fetched -> {
                remember(fetch.release, current)
                send(UpdateEvent.CheckFound(fetch.release, current))
            }
            Fetch.Unreachable -> send(UpdateEvent.CheckFailed)
        }
    }

    /** Records the day's check and the update found, so "Later" offers it again without a request. */
    private suspend fun remember(
        release: Release?,
        current: Version,
    ) {
        var text: String? = null
        if (release != null && release.version > current) {
            text = encode(release)
        }
        withContext(Dispatchers.IO) {
            val settings = Settings(getApplication())
            settings.lastUpdateCheckAt = System.currentTimeMillis()
            settings.rememberedUpdate = text
        }
    }

    private fun startDownload(release: Release) {
        downloading =
            viewModelScope.launch {
                val done =
                    download(
                        release,
                        apk,
                    ) { received -> viewModelScope.launch { send(UpdateEvent.Progress(received)) } }
                if (done) {
                    send(UpdateEvent.Downloaded)
                } else {
                    send(UpdateEvent.DownloadFailed)
                }
            }
    }
}
