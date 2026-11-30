package dev.neolao.omniretro.library

enum class FolderOverlap { None, Same, Inside, Contains }

/**
 * How the folder id [added] relates to the [existing] ones, ids being `volume:path` document ids.
 * [FolderOverlap.Inside] means [added] is inside an existing folder, [FolderOverlap.Contains] that it holds one.
 */
fun overlapOf(
    existing: List<String>,
    added: String,
): FolderOverlap {
    for (other in existing) {
        if (other == added) {
            return FolderOverlap.Same
        }
        if (isInside(added, other)) {
            return FolderOverlap.Inside
        }
        if (isInside(other, added)) {
            return FolderOverlap.Contains
        }
    }
    return FolderOverlap.None
}

private fun isInside(
    child: String,
    parent: String,
): Boolean {
    if (!child.startsWith(parent) || child.length == parent.length) {
        return false
    }
    return parent.endsWith(":") || child[parent.length] == '/'
}
