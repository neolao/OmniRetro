package dev.neolao.omniretro.ui

import android.content.Context
import dev.neolao.omniretro.R
import dev.neolao.omniretro.update.SizeUnit
import dev.neolao.omniretro.update.formatSize
import dev.neolao.omniretro.update.formatSizePair
import java.util.Locale

/** [bytes] as a short size text in bytes, KB or MB, in the language of the app. */
fun Context.sizeText(bytes: Long): String = formatSize(bytes, Locale.getDefault(), ::unitText)

/** A [size] and the [limit] it is compared to as short size texts, both in exact bytes when they would read the same. */
fun Context.sizeAndLimitText(
    size: Long,
    limit: Long,
): Pair<String, String> = formatSizePair(size, limit, Locale.getDefault(), ::unitText)

private fun Context.unitText(
    unit: SizeUnit,
    number: String,
): String {
    val text =
        when (unit) {
            SizeUnit.BYTES -> R.string.size_bytes
            SizeUnit.KILOBYTES -> R.string.size_kilobytes
            SizeUnit.MEGABYTES -> R.string.size_megabytes
        }
    return getString(text, number)
}
