package dev.neolao.omniretro.external

import android.content.Context
import android.content.pm.PackageManager

fun installedEmulatorPackages(context: Context): Set<String> =
    EXTERNAL_EMULATORS
        .flatMap { row -> row.apps.map { it.packageName } }
        .filter { isInstalled(context.packageManager, it) }
        .toSet()

/** Android 11+ sees these packages only through the manifest's `queries`. */
@Suppress("DEPRECATION")
private fun isInstalled(
    packageManager: PackageManager,
    packageName: String,
): Boolean =
    try {
        packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
