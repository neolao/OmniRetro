package dev.neolao.omniretro.save

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppFoldersTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `the backups folder a game creates is the one the library finds`() {
        assertNull(backupsFolder(tmp.root, "gba", create = false))
        backupsFolder(tmp.root, "gba", create = true)!!.create("x.srm")
        assertNotNull(backupsFolder(tmp.root, "gba", create = false)!!.find("x.srm"))
    }

    @Test
    fun `set-aside and backups are separate folders of the app`() {
        setAsideFolder(tmp.root, "gba")!!.create("a.srm")
        backupsFolder(tmp.root, "gba", create = true)!!.create("b.srm")
        assertEquals(listOf("a.srm"), File(tmp.root, "set-aside/gba").list()!!.toList())
        assertEquals(listOf("b.srm"), File(tmp.root, "backups/gba").list()!!.toList())
    }
}
