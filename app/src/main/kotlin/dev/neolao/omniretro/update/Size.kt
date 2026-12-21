package dev.neolao.omniretro.update

import java.text.NumberFormat
import java.util.Locale

enum class SizeUnit { BYTES, KILOBYTES, MEGABYTES }

private const val KILOBYTE = 1024.0
private const val WHOLE_FROM_TENTHS = 100

/**
 * A size in bytes below 1 KB, in kilobytes below 1 MB, else in megabytes. Kilobytes and megabytes show one decimal
 * below 10 and whole numbers above, the number written the way [locale] does and put in the unit text [withUnit].
 */
fun formatSize(
    bytes: Long,
    locale: Locale,
    withUnit: (unit: SizeUnit, number: String) -> String,
): String {
    if (bytes < KILOBYTE) {
        return bytesText(bytes, locale, withUnit)
    }
    val format = plainFormat(locale)
    val kilobytes = bytes / KILOBYTE
    if (Math.round(kilobytes) < KILOBYTE) {
        return withUnit(SizeUnit.KILOBYTES, formatShortNumber(kilobytes, format))
    }
    return withUnit(SizeUnit.MEGABYTES, formatShortNumber(kilobytes / KILOBYTE, format))
}

/**
 * The texts of a file size and a limit it is compared to: in KB or MB as [formatSize] does, but both in exact bytes
 * when those would read the same.
 */
fun formatSizePair(
    size: Long,
    limit: Long,
    locale: Locale,
    withUnit: (unit: SizeUnit, number: String) -> String,
): Pair<String, String> {
    val sizeText = formatSize(size, locale, withUnit)
    val limitText = formatSize(limit, locale, withUnit)
    if (sizeText != limitText) return sizeText to limitText
    return exactBytes(size, limit, locale, withUnit)
}

private fun exactBytes(
    size: Long,
    limit: Long,
    locale: Locale,
    withUnit: (unit: SizeUnit, number: String) -> String,
): Pair<String, String> = bytesText(size, locale, withUnit) to bytesText(limit, locale, withUnit)

private fun bytesText(
    bytes: Long,
    locale: Locale,
    withUnit: (unit: SizeUnit, number: String) -> String,
): String = withUnit(SizeUnit.BYTES, plainFormat(locale).format(bytes))

private fun plainFormat(locale: Locale): NumberFormat {
    val format = NumberFormat.getNumberInstance(locale)
    format.isGroupingUsed = false
    return format
}

private fun formatShortNumber(
    value: Double,
    format: NumberFormat,
): String {
    val tenths = Math.round(value * 10)
    if (tenths < WHOLE_FROM_TENTHS) {
        format.minimumFractionDigits = 1
        format.maximumFractionDigits = 1
        return format.format(tenths / 10.0)
    }
    format.maximumFractionDigits = 0
    return format.format(Math.round(value))
}
