package dev.neolao.omniretro.update

import java.text.NumberFormat
import java.util.Locale

private const val MEGABYTE = 1024.0 * 1024.0
private const val WHOLE_FROM_TENTHS = 100

/**
 * The size of a download in megabytes: one decimal below 10 MB, whole above, the number written the way [locale]
 * does and put in the unit template [withUnit].
 */
fun formatSize(
    bytes: Long,
    locale: Locale,
    withUnit: (number: String) -> String,
): String {
    val megabytes = bytes / MEGABYTE
    val tenths = Math.round(megabytes * 10)
    val format = NumberFormat.getNumberInstance(locale)
    format.isGroupingUsed = false
    if (tenths < WHOLE_FROM_TENTHS) {
        format.minimumFractionDigits = 1
        format.maximumFractionDigits = 1
        return withUnit(format.format(tenths / 10.0))
    }
    format.maximumFractionDigits = 0
    return withUnit(format.format(Math.round(megabytes)))
}
