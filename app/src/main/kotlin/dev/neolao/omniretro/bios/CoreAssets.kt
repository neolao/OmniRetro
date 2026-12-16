package dev.neolao.omniretro.bios

import dev.neolao.omniretro.folder.SCRATCH_PREFIX
import dev.neolao.omniretro.rom.AssetsFailure
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

private const val VERSION_MARKER = ".assets-version"

/**
 * Puts the bundled files [assets] in `<systemDir>/<folder>`. Nothing is done when that folder already holds the marker of
 * the same version. Otherwise the folder is rebuilt: the archive read from [open] is unpacked into a scratch folder of
 * [systemDir], renamed into place, and the marker is written last, so an interrupted run is redone. [usableSpace] gives
 * the free bytes under a folder. Returns null once the files are in place.
 */
fun prepareAssets(
    assets: CoreRequirement.BundledAssets,
    systemDir: File,
    open: () -> InputStream,
    usableSpace: (File) -> Long = { it.usableSpace },
): AssetsFailure? {
    val target = File(systemDir, assets.folder)
    val marker = File(target, VERSION_MARKER)
    if (marker.isFile && marker.readText() == assets.version) {
        return null
    }
    val scratch = File(systemDir, "$SCRATCH_PREFIX${assets.folder}.assets")
    try {
        target.deleteRecursively()
        scratch.deleteRecursively()
        systemDir.mkdirs()
        if (usableSpace(systemDir) < assets.unpackedBytes) {
            return AssetsFailure.NoSpace
        }
        if (!unpack(open, scratch)) {
            scratch.deleteRecursively()
            return AssetsFailure.Rejected
        }
        if (!File(scratch, assets.folder).renameTo(target)) {
            throw IOException("cannot rename to ${target.name}")
        }
        scratch.deleteRecursively()
        marker.writeText(assets.version)
        return null
    } catch (e: IOException) {
        scratch.deleteRecursively()
        return AssetsFailure.Io
    }
}

/** Unpacks the zip read from [open] into [scratch]; false when an entry would leave it. */
private fun unpack(
    open: () -> InputStream,
    scratch: File,
): Boolean {
    scratch.mkdirs()
    val root = scratch.canonicalPath + File.separator
    ZipInputStream(open()).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: return true
            val file = File(scratch, entry.name)
            if (entry.name.startsWith("/") || !file.canonicalPath.startsWith(root)) {
                return false
            }
            if (entry.isDirectory) {
                file.mkdirs()
            } else {
                file.parentFile!!.mkdirs()
                file.outputStream().use { zip.copyTo(it) }
            }
        }
    }
}
