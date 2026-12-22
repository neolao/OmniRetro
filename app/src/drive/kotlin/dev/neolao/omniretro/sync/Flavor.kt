package dev.neolao.omniretro.sync

import android.content.Context

fun saveSyncOf(context: Context): SaveSync? = DriveSync(context)

/** The releases hold the standard build only: updating from them would drop Drive sync. */
const val UPDATED_FROM_RELEASES = false
