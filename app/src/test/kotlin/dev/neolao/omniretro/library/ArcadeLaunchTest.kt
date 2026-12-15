package dev.neolao.omniretro.library

import dev.neolao.omniretro.folder.ReadTree
import dev.neolao.omniretro.folder.TreeNode
import dev.neolao.omniretro.rom.Core
import dev.neolao.omniretro.rom.RomResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ArcadeLaunchTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun game(
        parent: String = "",
        bios: String = "",
    ) = ArcadeGame("Title", "clone", parent, bios, 320, 224, false)

    private fun node(name: String) = TreeNode(name, "roms/$name", false, 3, 1)

    private val gameBytes = byteArrayOf(80, 75, 3, 4, 1, 2, 3)
    private val parentBytes = byteArrayOf(80, 75, 3, 4, 9, 8)

    @Test
    fun `a clone starts with its parent romset next to it`() {
        val parent = node("parent.zip")

        val plan = planArcade(game(parent = "parent"), listOf(node("clone.zip"), parent), biosPresent = false)

        assertEquals(ArcadePlan.Ready(parent), plan)
    }

    @Test
    fun `a clone without its parent romset names the parent file`() {
        val plan =
            planArcade(game(parent = "parent"), listOf(node("clone.zip"), node("other.zip")), biosPresent = false)

        assertEquals(ArcadePlan.MissingParent("parent.zip"), plan)
    }

    @Test
    fun `the parent romset is found whatever the case of its file name`() {
        val parent = node("SF2.ZIP")

        val plan = planArcade(game(parent = "sf2"), listOf(parent), biosPresent = false)

        assertEquals(ArcadePlan.Ready(parent), plan)
    }

    @Test
    fun `a parent romset starts alone`() {
        val plan = planArcade(game(), listOf(node("clone.zip"), node("other.zip")), biosPresent = false)

        assertEquals(ArcadePlan.Ready(null), plan)
    }

    @Test
    fun `a neo geo game starts when its bios is present`() {
        val plan = planArcade(game(bios = "neogeo"), emptyList(), biosPresent = true)

        assertEquals(ArcadePlan.Ready(null), plan)
    }

    @Test
    fun `a neo geo game without its bios names neogeo zip`() {
        val plan = planArcade(game(bios = "neogeo"), emptyList(), biosPresent = false)

        assertEquals(ArcadePlan.MissingBios("neogeo.zip"), plan)
    }

    @Test
    fun `a game with another bios romset is not checked here`() {
        val plan = planArcade(game(bios = "pgm"), emptyList(), biosPresent = false)

        assertEquals(ArcadePlan.Ready(null), plan)
    }

    @Test
    fun `a game unknown to the list starts alone`() {
        val plan = planArcade(null, listOf(node("x.zip")), biosPresent = false)

        assertEquals(ArcadePlan.Ready(null), plan)
    }

    private fun tree() =
        FakeReadTree().apply {
            put("roms/clone.zip", gameBytes)
            put("roms/Parent.ZIP", parentBytes)
        }

    private fun prepare(
        tree: FakeReadTree,
        game: ArcadeGame?,
        dir: File,
        biosPresent: Boolean = true,
    ): RomResolution {
        val siblings = tree.children("roms")
        val file = siblings.single { it.name == "clone.zip" }
        return prepareArcade(tree, file, siblings, game, biosPresent, dir) {}
    }

    @Test
    fun `an arcade zip is copied as it is and plays on the fbneo core`() {
        val dir = temp.newFolder("rom")

        val result = prepare(tree(), game(), dir)

        val prepared = result as RomResolution.Prepared
        assertEquals(File(dir, "clone.zip"), prepared.file)
        assertEquals(Core.FBNEO, prepared.core)
        assertEquals("arcade", prepared.system)
        assertTrue(gameBytes.contentEquals(prepared.file.readBytes()))
    }

    @Test
    fun `the parent zip is copied next to the game under its lowercase romset name`() {
        val dir = temp.newFolder("rom")

        prepare(tree(), game(parent = "parent"), dir)

        assertTrue(parentBytes.contentEquals(File(dir, "parent.zip").readBytes()))
    }

    @Test
    fun `a missing parent fails the launch and writes nothing`() {
        val dir = temp.newFolder("rom")
        val alone = FakeReadTree().apply { put("roms/clone.zip", gameBytes) }

        val result = prepare(alone, game(parent = "parent"), dir)

        assertEquals(RomResolution.Failure.MissingParent("clone.zip", "parent.zip"), result)
        assertEquals(emptyList<String>(), dir.list().orEmpty().toList())
    }

    @Test
    fun `a missing bios fails the launch and names it`() {
        val dir = temp.newFolder("rom")

        val result = prepare(tree(), game(bios = "neogeo"), dir, biosPresent = false)

        assertEquals(RomResolution.Failure.MissingBios("clone.zip", listOf("neogeo.zip")), result)
    }

    @Test
    fun `the parent of a previous launch is not left for another game`() {
        val dir = temp.newFolder("rom")
        prepare(tree(), game(parent = "parent"), dir)

        prepare(tree(), game(), dir)

        assertEquals(listOf("clone.zip"), dir.list().orEmpty().toList())
    }

    @Test
    fun `an unreadable zip is reported as unreadable`() {
        val dir = temp.newFolder("rom")
        val broken = tree().apply { unreadable += "roms/clone.zip" }

        val result = prepare(broken, game(), dir)

        assertEquals(RomResolution.Failure.Unreadable("clone.zip"), result)
    }

    @Test
    fun `a game zip is copied under its lowercase romset name`() {
        val dir = temp.newFolder("rom")
        val upper = FakeReadTree().apply { put("roms/MSLUG.zip", gameBytes) }
        val siblings = upper.children("roms")

        val result = prepareArcade(upper, siblings.single(), siblings, game(), true, dir) {}

        assertEquals(File(dir, "mslug.zip"), (result as RomResolution.Prepared).file)
        assertEquals(listOf("mslug.zip"), dir.list().orEmpty().toList())
    }

    @Test
    fun `an empty game zip fails the launch and leaves no file`() {
        val dir = temp.newFolder("rom")
        val empty = tree().apply { put("roms/clone.zip", ByteArray(0)) }

        val result = prepare(empty, game(parent = "parent"), dir)

        assertEquals(RomResolution.Failure.Empty("clone.zip"), result)
        assertEquals(emptyList<String>(), dir.list().orEmpty().toList())
    }

    @Test
    fun `a parent copy that breaks fails the launch and leaves no partial parent`() {
        val dir = temp.newFolder("rom")
        val broken = tree().apply { breaksAfter["roms/Parent.ZIP"] = 2 }
        val errors = mutableListOf<Exception>()
        val siblings = broken.children("roms")
        val file = siblings.single { it.name == "clone.zip" }

        val result = prepareArcade(broken, file, siblings, game(parent = "parent"), true, dir) { errors += it }

        assertEquals(RomResolution.Failure.Unreadable("clone.zip"), result)
        assertEquals(1, errors.size)
        assertTrue(!File(dir, "parent.zip").exists())
    }

    @Test
    fun `a provider security error is reported as unreadable`() {
        val dir = temp.newFolder("rom")
        val inner = tree()
        val denied =
            object : ReadTree by inner {
                override fun open(id: String) = throw SecurityException("permission revoked")
            }
        val siblings = inner.children("roms")
        val file = siblings.single { it.name == "clone.zip" }
        val errors = mutableListOf<Exception>()

        val result = prepareArcade(denied, file, siblings, game(), true, dir) { errors += it }

        assertEquals(RomResolution.Failure.Unreadable("clone.zip"), result)
        assertEquals(1, errors.size)
    }
}
