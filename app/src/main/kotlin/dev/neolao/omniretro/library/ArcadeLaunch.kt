package dev.neolao.omniretro.library

import dev.neolao.omniretro.bios.NEOGEO_BIOS_FILE
import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import dev.neolao.omniretro.rom.ARCADE_SYSTEM
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.RomResolution
import dev.neolao.omniretro.rom.baseName
import java.io.File
import java.io.IOException

private const val ZIP_SUFFIX = ".zip"
private const val NEOGEO_BIOS = "neogeo"

/** What an arcade game needs next to it to start. */
sealed interface ArcadePlan {
    /** Nothing is missing; [parent] is the sibling zip of the parent romset, null for a game without one. */
    data class Ready(
        val parent: TreeNode?,
    ) : ArcadePlan

    data class MissingParent(
        val fileName: String,
    ) : ArcadePlan

    data class MissingBios(
        val fileName: String,
    ) : ArcadePlan
}

/**
 * What [game] (null when the list does not know it) needs among the [siblings] of its zip. [biosPresent] tells whether
 * [NEOGEO_BIOS_FILE] is among the BIOS files; any other BIOS romset is left to the core.
 */
fun planArcade(
    game: ArcadeGame?,
    siblings: List<TreeNode>,
    biosPresent: Boolean,
): ArcadePlan {
    if (game == null) {
        return ArcadePlan.Ready(null)
    }
    var parent: TreeNode? = null
    if (game.parent.isNotEmpty()) {
        val parentName = game.parent + ZIP_SUFFIX
        parent = siblings.firstOrNull { !it.isFolder && it.name.equals(parentName, ignoreCase = true) }
        if (parent == null) {
            return ArcadePlan.MissingParent(parentName)
        }
    }
    if (game.bios == NEOGEO_BIOS && !biosPresent) {
        return ArcadePlan.MissingBios(NEOGEO_BIOS_FILE)
    }
    return ArcadePlan.Ready(parent)
}

/**
 * Copies the arcade zip [file], and its parent romset when [game] has one, into [targetDir] for the FBNeo core, which
 * finds the parent next to the game under its lowercase name. Zips left there by a previous launch are deleted first. A
 * provider failure (IOException, SecurityException, IllegalArgumentException) is passed to [onError] and gives
 * [RomResolution.Failure.Unreadable].
 */
fun prepareArcade(
    tree: ReadTree,
    file: TreeNode,
    siblings: List<TreeNode>,
    game: ArcadeGame?,
    biosPresent: Boolean,
    targetDir: File,
    onError: (Exception) -> Unit,
): RomResolution {
    val plan = planArcade(game, siblings, biosPresent)
    if (plan is ArcadePlan.MissingParent) {
        return RomResolution.Failure.MissingParent(file.name, plan.fileName)
    }
    if (plan is ArcadePlan.MissingBios) {
        return RomResolution.Failure.MissingBios(file.name, listOf(plan.fileName))
    }
    val parent = (plan as ArcadePlan.Ready).parent
    try {
        targetDir.mkdirs()
        targetDir
            .listFiles {
                _,
                name,
                ->
                name.endsWith(ZIP_SUFFIX, ignoreCase = true)
            }.orEmpty()
            .forEach { it.delete() }
        val copy = copyNode(tree, file, romsetZip(file.name), targetDir)
        if (copy.length() == 0L) {
            copy.delete()
            return RomResolution.Failure.Empty(file.name)
        }
        if (parent != null) {
            copyNode(tree, parent, romsetZip(parent.name), targetDir)
        }
        return RomResolution.Prepared(copy, Core.FBNEO, ARCADE_SYSTEM)
    } catch (e: IOException) {
        onError(e)
        return RomResolution.Failure.Unreadable(file.name)
    } catch (e: SecurityException) {
        onError(e)
        return RomResolution.Failure.Unreadable(file.name)
    } catch (e: IllegalArgumentException) {
        onError(e)
        return RomResolution.Failure.Unreadable(file.name)
    }
}

/** The file name FBNeo reads the romset name from: the lowercase name of the zip. */
private fun romsetZip(zipName: String): String = baseName(zipName).lowercase()

private fun copyNode(
    tree: ReadTree,
    node: TreeNode,
    fileName: String,
    targetDir: File,
): File {
    val target = File(targetDir, fileName)
    try {
        tree.open(node.id).use { input -> target.outputStream().use { input.copyTo(it) } }
    } catch (e: IOException) {
        target.delete()
        throw e
    }
    return target
}
