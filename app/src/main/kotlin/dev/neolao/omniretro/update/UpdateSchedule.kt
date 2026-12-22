package dev.neolao.omniretro.update

private const val CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000

/** Whether the app looks for an update at launch: switch on, a build the releases hold (not a debug one), and none done in the last 24 hours. */
fun checksAtLaunch(
    enabled: Boolean,
    available: Boolean,
    lastCheckAt: Long?,
    now: Long,
): Boolean {
    if (!enabled || !available) {
        return false
    }
    if (lastCheckAt == null || now < lastCheckAt) {
        return true
    }
    return now - lastCheckAt >= CHECK_INTERVAL_MS
}

/** The [remembered] release while it is strictly newer than the [installed] version. */
fun pendingUpdate(
    remembered: Release?,
    installed: Version?,
): Release? {
    if (remembered == null || installed == null) {
        return null
    }
    if (remembered.version > installed) {
        return remembered
    }
    return null
}

/** What the app does about updates when it starts. */
sealed interface LaunchAction {
    data object Nothing : LaunchAction

    data object Check : LaunchAction

    data class Show(
        val release: Release,
    ) : LaunchAction
}

/** The launch step: a check when one is due, else the [remembered] update again, else nothing. */
fun launchAction(
    enabled: Boolean,
    available: Boolean,
    lastCheckAt: Long?,
    now: Long,
    remembered: Release?,
    installed: Version?,
): LaunchAction {
    if (!enabled || !available || installed == null) {
        return LaunchAction.Nothing
    }
    if (checksAtLaunch(enabled, available, lastCheckAt, now)) {
        return LaunchAction.Check
    }
    val pending = pendingUpdate(remembered, installed)
    if (pending == null) {
        return LaunchAction.Nothing
    }
    return LaunchAction.Show(pending)
}
