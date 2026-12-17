package dev.neolao.omniretro.library

import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

/** A tree whose ids say nothing of the names, as a provider's may. */
private class OpaqueTree(
    private val dirs: Map<String, List<TreeNode>>,
) : ReadTree {
    override val rootId = "r"

    override fun children(dirId: String): List<TreeNode> = dirs[dirId] ?: throw IOException("cannot list $dirId")

    override fun open(id: String): InputStream = ByteArrayInputStream(ByteArray(0))
}

private fun node(
    name: String,
    id: String,
    isFolder: Boolean = false,
) = TreeNode(name, id, isFolder, 0, 0)

class GamePathTest {
    private val tree =
        OpaqueTree(
            mapOf(
                "r" to listOf(node("top.gba", "7"), node("GBA", "12", true)),
                "12" to listOf(node("Hacks", "31", true), node("zelda.gba", "40")),
                "31" to listOf(node("mario.gba", "55")),
            ),
        )

    @Test
    fun `finds a file at the root`() {
        assertEquals("7", findGame(tree, "top.gba")?.id)
    }

    @Test
    fun `finds a file in nested folders by walking names`() {
        assertEquals("55", findGame(tree, "GBA/Hacks/mario.gba")?.id)
    }

    @Test
    fun `a missing last segment is not found`() {
        assertNull(findGame(tree, "GBA/Hacks/gone.gba"))
    }

    @Test
    fun `a missing folder segment is not found`() {
        assertNull(findGame(tree, "GBA/Other/mario.gba"))
    }

    @Test
    fun `a folder named like the file is not a game`() {
        assertNull(findGame(tree, "GBA/Hacks"))
    }

    @Test
    fun `a file used as a folder is not found`() {
        assertNull(findGame(tree, "top.gba/mario.gba"))
    }

    @Test
    fun `a listing failure is an IOException and not a missing game`() {
        val broken = OpaqueTree(mapOf("r" to listOf(node("GBA", "12", true))))
        try {
            findGame(broken, "GBA/zelda.gba")
            fail("expected an IOException")
        } catch (expected: IOException) {
            assertEquals("cannot list 12", expected.message)
        }
    }

    @Test
    fun `siblings of a root file are the root children`() {
        assertEquals(listOf("7", "12"), siblingsOf(tree, "top.gba").map { it.id })
    }

    @Test
    fun `siblings of a nested file are the children of its folder`() {
        assertEquals(listOf("31", "40"), siblingsOf(tree, "GBA/zelda.gba").map { it.id })
    }

    @Test
    fun `a missing folder has no siblings`() {
        assertEquals(emptyList<String>(), siblingsOf(tree, "GBA/Other/mario.gba"))
    }

    @Test
    fun `ignores a Syncthing conflict copy, a dot file and an eaDir folder`() {
        assertTrue(isIgnoredName("Game.sync-conflict-20260101-120000-ABCDEFG.m3u"))
        assertTrue(isIgnoredName(".Game.m3u"))
        assertTrue(isIgnoredName("@eaDir"))
    }

    @Test
    fun `keeps a normal disc list name`() {
        assertFalse(isIgnoredName("Game.m3u"))
    }
}
