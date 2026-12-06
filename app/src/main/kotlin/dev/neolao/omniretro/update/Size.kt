package dev.neolao.omniretro.update

private const val MEGABYTE = 1024.0 * 1024.0

/** The size of a download in megabytes: one decimal below 10 MB, whole above. */
fun formatSize(bytes: Long): String {
    val megabytes = bytes / MEGABYTE
    val tenths = Math.round(megabytes * 10)
    if (tenths < 100) {
        return "${tenths / 10}.${tenths % 10} MB"
    }
    return "${Math.round(megabytes)} MB"
}
