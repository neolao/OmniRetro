package dev.neolao.omniretro.folder

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import dev.neolao.omniretro.R

/** Whether the app may read and write the plain files of shared storage now; it can be withdrawn at any time. */
fun hasStorageAccess(context: Context): Boolean {
    var allFiles = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        allFiles = Environment.isExternalStorageManager()
    }
    return isStorageAccessGranted(
        Build.VERSION.SDK_INT,
        allFilesGranted = allFiles,
        readGranted = isGranted(context, Manifest.permission.READ_EXTERNAL_STORAGE),
        writeGranted = isGranted(context, Manifest.permission.WRITE_EXTERNAL_STORAGE),
    )
}

private fun isGranted(
    context: Context,
    permission: String,
): Boolean = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/** The volumes the app serves and shows: internal storage and the SD cards or USB drives that are mounted. */
fun storageVolumes(context: Context): List<StorageVolume> =
    volumesOf(
        Environment.getExternalStorageDirectory(),
        context.getExternalFilesDirs(null).toList(),
        context.getString(R.string.folder_browser_internal_storage),
    ) { context.getString(R.string.folder_browser_removable_storage, it) }
