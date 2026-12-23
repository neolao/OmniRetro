package dev.neolao.omniretro.home

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import dev.neolao.omniretro.R
import dev.neolao.omniretro.cover.coverUrl
import dev.neolao.omniretro.library.Game
import dev.neolao.omniretro.library.crcText
import dev.neolao.omniretro.library.key
import java.io.File

private const val ICON_SIZE = 192

fun canPinShortcut(context: Context): Boolean = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

/** Icon = the custom cover, else the cover if cached on disk (no download), else app icon; false when the launcher refuses. */
suspend fun pinGameShortcut(
    context: Context,
    game: Game,
    target: Class<*>,
    customCover: File?,
): Boolean {
    val icon = coverIcon(context, game, customCover)
    val intent =
        Intent(ACTION_PLAY_GAME)
            .setClass(context, target)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            ).putExtra(SHORTCUT_EXTRA_SYSTEM, game.system)
            .putExtra(SHORTCUT_EXTRA_CRC, crcText(game.crc))
    val shortcut =
        ShortcutInfoCompat
            .Builder(context, game.key.text)
            .setShortLabel(game.title)
            .setLongLabel(game.title)
            .setIcon(icon)
            .setIntent(intent)
            .build()
    try {
        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    } catch (failure: IllegalStateException) {
        return false
    }
}

private suspend fun coverIcon(
    context: Context,
    game: Game,
    customCover: File?,
): IconCompat {
    val fallback = IconCompat.createWithResource(context, R.mipmap.ic_launcher)
    val cover: Any? = customCover ?: coverUrl(game.system, game.title)
    if (cover == null) {
        return fallback
    }
    val request =
        ImageRequest
            .Builder(context)
            .data(cover)
            .networkCachePolicy(CachePolicy.DISABLED)
            .allowHardware(false)
            .size(ICON_SIZE)
            .build()
    val drawable = context.imageLoader.execute(request).drawable
    if (drawable == null) {
        return fallback
    }
    return IconCompat.createWithBitmap(drawable.toBitmap())
}
