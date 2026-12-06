package dev.neolao.omniretro.update

/** What started a check: the launch of the app or the Settings button. */
enum class CheckOrigin { Launch, Manual }

/** What went wrong in a [UpdateState.Failed]. */
enum class UpdateFailure { Check, Download }

/** Where the update flow is. */
sealed interface UpdateState {
    data object Idle : UpdateState

    data class Checking(
        val origin: CheckOrigin,
    ) : UpdateState

    data class UpToDate(
        val installed: Version,
    ) : UpdateState

    data class Available(
        val release: Release,
    ) : UpdateState

    data class Downloading(
        val release: Release,
        val received: Long,
    ) : UpdateState {
        /** The share of the APK received, between 0 and 1. */
        val fraction: Float get() = (received.toFloat() / release.apkSize).coerceIn(0f, 1f)
    }

    /** The APK is complete: the activity hands it to the Android installer. */
    data class Installing(
        val release: Release,
    ) : UpdateState

    data class PermissionNeeded(
        val release: Release,
    ) : UpdateState

    data class Failed(
        val reason: UpdateFailure,
        val release: Release?,
    ) : UpdateState
}

/** What happens to the update flow. */
sealed interface UpdateEvent {
    data class CheckStarted(
        val origin: CheckOrigin,
    ) : UpdateEvent

    data class CheckFound(
        val release: Release?,
        val installed: Version,
    ) : UpdateEvent

    data object CheckFailed : UpdateEvent

    data object UpdateChosen : UpdateEvent

    data class Progress(
        val received: Long,
    ) : UpdateEvent

    data object Downloaded : UpdateEvent

    data object DownloadFailed : UpdateEvent

    data object Cancelled : UpdateEvent

    data object Dismissed : UpdateEvent

    data object InstallBlocked : UpdateEvent

    data class PermissionChecked(
        val granted: Boolean,
    ) : UpdateEvent

    data object Retry : UpdateEvent

    data object InstallerOpened : UpdateEvent
}

/** The state after [event]; an event that does not apply to this state leaves it unchanged. */
fun UpdateState.on(event: UpdateEvent): UpdateState =
    when (event) {
        is UpdateEvent.CheckStarted -> checkStarted(event.origin)
        is UpdateEvent.CheckFound -> if (this is UpdateState.Checking) found(this.origin, event) else this
        UpdateEvent.CheckFailed -> checkFailed()
        UpdateEvent.UpdateChosen -> if (this is UpdateState.Available) UpdateState.Downloading(release, 0) else this
        is UpdateEvent.Progress -> if (this is UpdateState.Downloading) copy(received = event.received) else this
        UpdateEvent.Downloaded -> if (this is UpdateState.Downloading) UpdateState.Installing(release) else this
        UpdateEvent.DownloadFailed ->
            if (this is UpdateState.Downloading) {
                UpdateState.Failed(
                    UpdateFailure.Download,
                    release,
                )
            } else {
                this
            }
        UpdateEvent.Cancelled -> if (this is UpdateState.Downloading) UpdateState.Idle else this
        UpdateEvent.Dismissed -> dismissed()
        UpdateEvent.InstallBlocked ->
            if (this is UpdateState.Installing) {
                UpdateState.PermissionNeeded(
                    release,
                )
            } else {
                this
            }
        is UpdateEvent.PermissionChecked -> permissionChecked(event.granted)
        UpdateEvent.Retry -> retried()
        UpdateEvent.InstallerOpened -> if (this is UpdateState.Installing) UpdateState.Idle else this
    }

private fun UpdateState.checkStarted(origin: CheckOrigin): UpdateState {
    val restartable = this is UpdateState.UpToDate || this == UpdateState.Failed(UpdateFailure.Check, null)
    if (this == UpdateState.Checking(CheckOrigin.Launch) && origin == CheckOrigin.Manual) {
        return UpdateState.Checking(origin)
    }
    if (this == UpdateState.Idle || (origin == CheckOrigin.Manual && restartable)) {
        return UpdateState.Checking(origin)
    }
    return this
}

private fun found(
    origin: CheckOrigin,
    event: UpdateEvent.CheckFound,
): UpdateState {
    val release = event.release
    if (release != null && release.version > event.installed) {
        return UpdateState.Available(release)
    }
    if (origin == CheckOrigin.Manual) {
        return UpdateState.UpToDate(event.installed)
    }
    return UpdateState.Idle
}

private fun UpdateState.checkFailed(): UpdateState {
    if (this !is UpdateState.Checking) {
        return this
    }
    if (origin == CheckOrigin.Launch) {
        return UpdateState.Idle
    }
    return UpdateState.Failed(UpdateFailure.Check, null)
}

private fun UpdateState.dismissed(): UpdateState =
    when (this) {
        is UpdateState.Available,
        is UpdateState.UpToDate,
        is UpdateState.Failed,
        is UpdateState.PermissionNeeded,
        -> UpdateState.Idle
        else -> this
    }

private fun UpdateState.permissionChecked(granted: Boolean): UpdateState {
    if (this !is UpdateState.PermissionNeeded || !granted) {
        return this
    }
    return UpdateState.Installing(release)
}

private fun UpdateState.retried(): UpdateState {
    if (this !is UpdateState.Failed) {
        return this
    }
    if (release == null) {
        return UpdateState.Checking(CheckOrigin.Manual)
    }
    return UpdateState.Downloading(release, 0)
}
