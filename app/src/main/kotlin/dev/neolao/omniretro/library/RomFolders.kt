package dev.neolao.omniretro.library

/**
 * [uris] with [added] at the end, or null when it is, is inside or holds a folder already there.
 * [idOf] gives the id of a folder URI that [overlapOf] compares.
 */
fun addRomFolder(
    uris: List<String>,
    added: String,
    idOf: (String) -> String,
): List<String>? {
    if (overlapOf(uris.map(idOf), idOf(added)) != FolderOverlap.None) {
        return null
    }
    return uris + added
}

/** [uris] with [replaced] swapped for [added] in place, or null when [added] overlaps another folder. */
fun replaceRomFolder(
    uris: List<String>,
    replaced: String,
    added: String,
    idOf: (String) -> String,
): List<String>? {
    val others = uris - replaced
    if (overlapOf(others.map(idOf), idOf(added)) != FolderOverlap.None) {
        return null
    }
    return uris.map { if (it == replaced) added else it }
}

/**
 * Whether the read grant of the folder [removed] can be released: neither a folder of [remaining] nor
 * the [saveFolder] (which holds a read and write grant) is the same tree.
 */
fun isGrantUnused(
    removed: String,
    remaining: List<String>,
    saveFolder: String?,
    idOf: (String) -> String,
): Boolean {
    val id = idOf(removed)
    if (remaining.any { idOf(it) == id }) {
        return false
    }
    return saveFolder == null || idOf(saveFolder) != id
}
