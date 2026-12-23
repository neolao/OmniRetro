package dev.neolao.omniretro.rom

const val SECTOR_DATA_SIZE = 2048

private const val CHD = "chd"

/** The files whose own bytes [openDiscImage] reads as a disc; a `.cue` is read through its first track. */
val DISC_IMAGE_EXTENSIONS = setOf(CHD, "iso")

/** The first data track of a disc image, read one sector at a time. */
interface DiscImage {
    /**
     * The 2048 bytes of user data of [sector], or null when the image says it holds none there or cannot be read.
     * Fails with an end of file when the file ends before the sector: it may be a copy still going on.
     */
    fun userData(sector: Int): ByteArray?
}

/** The image in the file [fileName]: a `.chd`, else a raw or cooked track. Null when the format is not one this reads. */
fun openDiscImage(
    fileName: String,
    open: OpenFile,
): DiscImage? {
    if (extensionOf(fileName) == CHD) {
        return ChdDiscImage.open(open)
    }
    return RawDiscImage.open(open)
}
