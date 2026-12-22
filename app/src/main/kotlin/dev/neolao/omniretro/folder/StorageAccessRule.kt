package dev.neolao.omniretro.folder

private const val ANDROID_11 = 30

/** From Android 11 the app needs the all files access; before, the two storage permissions. */
fun usesAllFilesAccess(sdk: Int): Boolean = sdk >= ANDROID_11

/** Whether the app may read and write plain files of shared storage, given what Android [sdk] says it holds. */
fun isStorageAccessGranted(
    sdk: Int,
    allFilesGranted: Boolean,
    readGranted: Boolean,
    writeGranted: Boolean,
): Boolean {
    if (usesAllFilesAccess(sdk)) {
        return allFilesGranted
    }
    return readGranted && writeGranted
}

/** Where the request for storage access stands for the player; [RefusedForGood] is a refusal Android no longer asks about. */
enum class AccessAnswer { NotAsked, Refused, RefusedForGood, NoSettingsScreen }

/**
 * What to tell the player once the request was answered; null when [granted]. Before Android 11 a refusal Android
 * will not ask about again ([canAskAgain] false) can only be undone in the app's settings page.
 */
fun accessAnswerAfter(
    sdk: Int,
    granted: Boolean,
    canAskAgain: Boolean,
): AccessAnswer? {
    if (granted) {
        return null
    }
    if (!usesAllFilesAccess(sdk) && !canAskAgain) {
        return AccessAnswer.RefusedForGood
    }
    return AccessAnswer.Refused
}
