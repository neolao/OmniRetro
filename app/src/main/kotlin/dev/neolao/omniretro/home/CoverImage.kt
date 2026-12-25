package dev.neolao.omniretro.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import dev.neolao.omniretro.R
import dev.neolao.omniretro.cover.KeptCovers
import dev.neolao.omniretro.library.GameKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

private const val MAX_IMAGE_BYTES = 20 shl 20
private const val COVER_MAX_SIDE = 800
private const val JPEG_QUALITY = 90

/**
 * The image at [uri] made into a cover: upright, at most [COVER_MAX_SIDE] pixels on its long side, as a JPEG. Null when
 * it cannot be read, is over 20 MiB or is not an image.
 */
suspend fun coverJpegOf(
    context: Context,
    uri: Uri,
): ByteArray? {
    val bytes = withContext(Dispatchers.IO) { readPickedDocument(context.contentResolver, uri, MAX_IMAGE_BYTES) }
    if (bytes == null) {
        return null
    }
    return coverJpegOf(context, bytes)
}

/** The image [bytes] made into a cover, like the one of a picked file; null when it is not an image. */
suspend fun coverJpegOf(
    context: Context,
    bytes: ByteArray,
): ByteArray? {
    // Coil applies the orientation a camera writes; an inexact size keeps it from enlarging a small image.
    val request =
        ImageRequest
            .Builder(context)
            .data(ByteBuffer.wrap(bytes))
            .size(COVER_MAX_SIDE)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
    val drawable = context.imageLoader.execute(request).drawable
    if (drawable == null) {
        return null
    }
    return withContext(Dispatchers.Default) { jpegOf(drawable.toBitmap()) }
}

/** Keeps [jpeg] as the custom cover of [key]; the text id of the failure, null when it is kept. */
suspend fun keepAsCover(
    covers: KeptCovers,
    key: GameKey,
    jpeg: ByteArray?,
): Int? {
    if (jpeg == null) {
        return R.string.cover_image_invalid
    }
    if (!covers.set(key, jpeg)) {
        return R.string.cover_save_failed
    }
    return null
}

/** A JPEG has no transparency: the [picture] is drawn on white. */
private fun jpegOf(picture: Bitmap): ByteArray? {
    val opaque = Bitmap.createBitmap(picture.width, picture.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(opaque)
    canvas.drawColor(Color.WHITE)
    canvas.drawBitmap(picture, 0f, 0f, null)
    val out = ByteArrayOutputStream()
    if (!opaque.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
        return null
    }
    return out.toByteArray()
}
