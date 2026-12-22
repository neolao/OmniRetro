package dev.neolao.omniretro.sync

import android.content.Context

/** The standard build syncs nothing itself: the player's own tool does, on the save folder. */
@Suppress("UNUSED_PARAMETER")
fun saveSyncOf(context: Context): SaveSync? = null

/** The releases hold this build. */
const val UPDATED_FROM_RELEASES = true
