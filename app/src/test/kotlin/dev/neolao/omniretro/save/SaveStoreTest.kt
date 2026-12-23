package dev.neolao.omniretro.save

import dev.neolao.omniretro.folder.Crash
import dev.neolao.omniretro.folder.Entry
import dev.neolao.omniretro.folder.FaultyFolder
import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.folder.Folder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/** Over an old save, a write makes six changes: create, write, three renames, backup delete. */
private const val LAST_CHANGE = 6

/** Performs every rename, then fails the one to [lateName]: the provider renamed, its answer failed. */
private class LateFailFolder(
    private val inner: Folder,
    private val lateName: String,
) : Folder by inner {
    override fun rename(
        entry: Entry,
        name: String,
    ): String {
        val given = inner.rename(entry, name)
        if (name == lateName) {
            throw IOException("failed after renaming to $name")
        }
        return given
    }
}

// 1970-01-02 01:01:01 UTC
private const val STARTED_AT = 90_061_000L
private const val ASIDE = "game.19700102-010101.srm"

class SaveStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val old = byteArrayOf(1, 1, 1)
    private val new = byteArrayOf(2, 2)

    private fun dir(name: String = "gba"): File = File(tmp.root, name).apply { mkdirs() }

    private fun folder(name: String = "gba") = FileFolder(dir(name))

    private fun files(name: String = "gba"): Set<String> = dir(name).list()!!.toSet()

    private fun loaded(
        folder: FileFolder,
        name: String = "game.srm",
    ): ByteArray = (readSave(folder, name) as SaveRead.Loaded).bytes

    @Test
    fun `reads back the exact bytes that were written`() {
        val bytes = byteArrayOf(0, 1, 2, -1, 127, -128)
        assertEquals(SaveWrite.Written, writeSave(folder(), "game.srm", bytes))
        assertArrayEquals(bytes, loaded(folder()))
    }

    @Test
    fun `reports a missing save as missing`() {
        assertEquals(SaveRead.Missing, readSave(folder(), "game.srm"))
    }

    @Test
    fun `a directory at the save path is unreadable, not missing`() {
        File(dir(), "game.srm").mkdirs()
        assertTrue(readSave(folder(), "game.srm") is SaveRead.Unreadable)
    }

    @Test
    fun `an unreadable listing is unreadable, not missing`() {
        val result = readSave(FaultyFolder(folder(), listingFails = true), "game.srm")
        assertTrue(result is SaveRead.Unreadable)
    }

    @Test
    fun `overwrites a previous save and leaves no scratch file`() {
        writeSave(folder(), "game.srm", old)
        writeSave(folder(), "game.srm", new)
        assertArrayEquals(new, File(dir(), "game.srm").readBytes())
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `scratch files are hidden from Syncthing and short enough for a long name`() {
        val name = "é".repeat(120) + ".srm"
        val spy = FaultyFolder(folder())
        assertEquals(SaveWrite.Written, writeSave(spy, name, new))
        assertArrayEquals(new, File(dir(), name).readBytes())
        val scratch = spy.namesGiven.filter { it != name }
        assertTrue(scratch.isNotEmpty())
        assertTrue(scratch.all { it.startsWith(".syncthing.") && it.toByteArray().size < 80 })
        assertEquals(setOf(name), files())
    }

    @Test
    fun `failed write in a read only folder keeps the previous save and leaves no scratch file`() {
        val target = File(dir(), "game.srm")
        target.writeBytes(old)
        try {
            dir().setWritable(false)
            Assume.assumeFalse("folder still writable (root?)", dir().canWrite())
            assertTrue(writeSave(folder(), "game.srm", new) is SaveWrite.Failed)
        } finally {
            dir().setWritable(true)
        }
        assertArrayEquals(old, target.readBytes())
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `write fails when the save folder is a regular file`() {
        val notADir = tmp.newFile("saves3")
        assertTrue(writeSave(FileFolder(notADir), "game.srm", new) is SaveWrite.Failed)
        assertTrue(notADir.isFile)
    }

    @Test
    fun `a sync conflict file is never read, modified or deleted`() {
        val conflict = File(dir(), "game.sync-conflict-20260101-120000-ABCDEFG.srm")
        conflict.writeBytes(byteArrayOf(7))
        assertEquals(SaveRead.Missing, readSave(folder(), "game.srm"))
        writeSave(folder(), "game.srm", old)
        writeSave(folder(), "game.srm", new)
        assertArrayEquals(byteArrayOf(7), conflict.readBytes())
        assertEquals(setOf("game.srm", conflict.name), files())
    }

    @Test
    fun `a write that fails or crashes at any step leaves exactly the old or the new save`() {
        for (crash in listOf(false, true)) {
            var step = 1
            while (true) {
                val root = dir("run-$crash-$step")
                File(root, "game.srm").writeBytes(old)
                val faulty = FaultyFolder(FileFolder(root), failAt = step, crash = crash)
                var result: SaveWrite? = null
                try {
                    result = writeSave(faulty, "game.srm", new)
                } catch (expected: Crash) {
                    assertTrue(crash)
                }
                val fired = faulty.changes >= step
                if (!crash) {
                    // Deleting the backup comes after the new save is in place: that failure is no failure.
                    val lastStep = fired && faulty.changes == step && step == LAST_CHANGE
                    val expected = if (fired && !lastStep) "Failed" else "Written"
                    assertEquals("step $step", expected, result?.let { it::class.simpleName })
                }
                val after = loaded(FileFolder(root))
                assertTrue(
                    "step $step crash=$crash gave ${after.toList()}",
                    after.contentEquals(old) || after.contentEquals(new),
                )
                assertEquals("step $step crash=$crash", setOf("game.srm"), root.list()!!.toSet())
                if (!fired) {
                    break
                }
                step++
            }
            assertTrue("protocol has several steps", step > 5)
        }
    }

    @Test
    fun `a failure at any step of a first write never leaves a partial save`() {
        var step = 1
        while (true) {
            val root = dir("first-$step")
            val faulty = FaultyFolder(FileFolder(root), failAt = step, crash = true)
            try {
                writeSave(faulty, "game.srm", new)
            } catch (expected: Crash) {
                // process died here
            }
            val after = readSave(FileFolder(root), "game.srm")
            assertTrue(after == SaveRead.Missing || (after as SaveRead.Loaded).bytes.contentEquals(new))
            if (faulty.changes < step) {
                break
            }
            step++
        }
    }

    @Test
    fun `a provider that renames to another name fails the write and leaves no stray document`() {
        File(dir(), "game.srm").writeBytes(old)
        val provider =
            FaultyFolder(folder(), renamedTo = { if (it == "game.srm") "game (1).srm" else it })
        assertTrue(writeSave(provider, "game.srm", new) is SaveWrite.Failed)
        // The provider also refuses the rollback: the complete copy and the backup stay for the next read.
        val after = loaded(folder())
        assertTrue(after.contentEquals(old) || after.contentEquals(new))
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `read restores the backup when the save is missing and no copy is complete`() {
        File(dir(), previousName("game.srm")).writeBytes(old)
        assertArrayEquals(old, loaded(folder()))
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `a crash after the old save moved to the backup gives the new bytes`() {
        File(dir(), "game.srm").writeBytes(old)
        try {
            writeSave(FaultyFolder(folder(), failAt = 5, crash = true), "game.srm", new)
        } catch (expected: Crash) {
            // died between the backup and the final rename
        }
        assertEquals(setOf(previousName("game.srm"), completeName("game.srm")), files())
        assertArrayEquals(new, loaded(folder()))
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `a complete copy alone gives the new bytes`() {
        File(dir(), completeName("game.srm")).writeBytes(new)
        assertArrayEquals(new, loaded(folder()))
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `a complete copy next to the save is dropped and the save stays`() {
        File(dir(), "game.srm").writeBytes(old)
        File(dir(), completeName("game.srm")).writeBytes(new)
        assertArrayEquals(old, loaded(folder()))
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `a lone temp file never marked complete is deleted and the save is missing`() {
        File(dir(), tempName("game.srm")).writeBytes(new)
        assertEquals(SaveRead.Missing, readSave(folder(), "game.srm"))
        assertEquals(emptySet<String>(), files())
    }

    @Test
    fun `a provider that renames the backup fails the write and keeps the old save`() {
        File(dir(), "game.srm").writeBytes(old)
        val backup = previousName("game.srm")
        val provider = FaultyFolder(folder(), renamedTo = { if (it == backup) "game (1).srm" else it })
        assertTrue(writeSave(provider, "game.srm", new) is SaveWrite.Failed)
        assertArrayEquals(old, loaded(folder()))
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `a provider that renames the complete copy fails the write and leaves no stray document`() {
        File(dir(), "game.srm").writeBytes(old)
        val complete = completeName("game.srm")
        val provider = FaultyFolder(folder(), renamedTo = { if (it == complete) "game (1).srm" else it })
        assertTrue(writeSave(provider, "game.srm", new) is SaveWrite.Failed)
        assertArrayEquals(old, loaded(folder()))
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `a provider that renames the restore target makes the read fail and loses nothing`() {
        File(dir(), previousName("game.srm")).writeBytes(old)
        val provider = FaultyFolder(folder(), renamedTo = { if (it == "game.srm") "game (1).srm" else it })
        assertTrue(readSave(provider, "game.srm") is SaveRead.Unreadable)
        assertEquals(setOf(previousName("game.srm")), files())
        assertArrayEquals(old, File(dir(), previousName("game.srm")).readBytes())
    }

    @Test
    fun `copy copies new saves, skips an existing same-name file untouched and ignores conflict and scratch files`() {
        val from = folder("from")
        val to = folder("to")
        writeSave(from, "a.srm", byteArrayOf(1))
        writeSave(from, "b.srm", byteArrayOf(2))
        File(dir("from"), "a.sync-conflict-20260101-120000-ABCDEFG.srm").writeBytes(byteArrayOf(3))
        File(dir("from"), ".syncthing.omniretro-12345678.tmp").writeBytes(byteArrayOf(4))
        File(dir("to"), "b.srm").writeBytes(byteArrayOf(9))

        val report = copySaves(from, to)

        assertEquals(listOf("a.srm"), report.copied)
        assertEquals(listOf("b.srm"), report.skipped)
        assertEquals(emptyList<String>(), report.failed)
        assertArrayEquals(byteArrayOf(1), File(dir("to"), "a.srm").readBytes())
        assertArrayEquals(byteArrayOf(9), File(dir("to"), "b.srm").readBytes())
        assertEquals(setOf("a.srm", "b.srm"), files("to"))
        assertEquals(
            setOf("a.srm", "b.srm"),
            files("from").filterNot { it.contains("conflict") || it.startsWith(".") }.toSet(),
        )
    }

    @Test
    fun `copy also carries state files, never overwrites one and leaves conflict copies and scratch files`() {
        val from = folder("from")
        val to = folder("to")
        File(dir("from"), "a.slot1.omstate").writeBytes(byteArrayOf(1))
        File(dir("from"), "a.auto.omstate").writeBytes(byteArrayOf(2))
        File(dir("from"), "a.slot1.sync-conflict-20261130-120000-ABCDEFG.omstate").writeBytes(byteArrayOf(3))
        File(dir("from"), ".syncthing.omniretro-12345678.new").writeBytes(byteArrayOf(4))
        File(dir("to"), "a.auto.omstate").writeBytes(byteArrayOf(9))

        val report = copySaves(from, to)

        assertEquals(listOf("a.slot1.omstate"), report.copied)
        assertEquals(listOf("a.auto.omstate"), report.skipped)
        assertArrayEquals(byteArrayOf(1), File(dir("to"), "a.slot1.omstate").readBytes())
        assertArrayEquals(byteArrayOf(9), File(dir("to"), "a.auto.omstate").readBytes())
        assertEquals(setOf("a.slot1.omstate", "a.auto.omstate"), files("to"))
    }

    @Test
    fun `count includes state files and not conflict copies`() {
        val root = folder("root")
        val system = dir("root/gba")
        File(system, "a.srm").writeBytes(byteArrayOf(1))
        File(system, "a.quick.omstate").writeBytes(byteArrayOf(2))
        File(system, "a.slot2.sync-conflict-20261130-120000-ABCDEFG.omstate").writeBytes(byteArrayOf(3))
        File(system, ".syncthing.omniretro-12345678.tmp").writeBytes(byteArrayOf(4))
        assertEquals(2, countSaves(root, listOf("gba")))
    }

    @Test
    fun `copy run again copies nothing`() {
        val from = folder("from")
        val to = folder("to")
        writeSave(from, "a.srm", byteArrayOf(1))
        copySaves(from, to)
        val second = copySaves(from, to)
        assertEquals(emptyList<String>(), second.copied)
        assertEquals(listOf("a.srm"), second.skipped)
    }

    @Test
    fun `copy reports a failed save and still copies the others`() {
        val from = folder("from")
        writeSave(from, "a.srm", byteArrayOf(1))
        writeSave(from, "c.srm", byteArrayOf(3))

        val report = copySaves(from, FaultyFolder(folder("to"), failAt = 1))

        assertEquals(listOf("c.srm"), report.copied)
        assertEquals(listOf("a.srm"), report.failed)
        assertArrayEquals(byteArrayOf(3), File(dir("to"), "c.srm").readBytes())
        assertArrayEquals(byteArrayOf(1), File(dir("from"), "a.srm").readBytes())
    }

    @Test
    fun `copy keeps a leftover complete copy of the destination instead of the older source`() {
        writeSave(folder("from"), "a.srm", old)
        File(dir("to"), completeName("a.srm")).writeBytes(new)

        val report = copySaves(folder("from"), folder("to"))

        assertEquals(listOf("a.srm"), report.skipped)
        assertArrayEquals(new, loaded(folder("to"), "a.srm"))
        assertArrayEquals(old, File(dir("from"), "a.srm").readBytes())
    }

    @Test
    fun `copy keeps a leftover backup of the destination instead of the older source`() {
        writeSave(folder("from"), "a.srm", old)
        File(dir("to"), previousName("a.srm")).writeBytes(new)

        val report = copySaves(folder("from"), folder("to"))

        assertEquals(listOf("a.srm"), report.skipped)
        assertArrayEquals(new, loaded(folder("to"), "a.srm"))
    }

    @Test
    fun `copy fails a save whose destination is unreadable and leaves the source untouched`() {
        writeSave(folder("from"), "a.srm", old)
        File(dir("to"), "a.srm").mkdirs()

        val report = copySaves(folder("from"), folder("to"))

        assertEquals(listOf("a.srm"), report.failed)
        assertArrayEquals(old, File(dir("from"), "a.srm").readBytes())
    }

    @Test
    fun `probe accepts a working folder and leaves nothing behind`() {
        assertTrue(probeFolder(folder()))
        assertEquals(emptySet<String>(), files())
    }

    @Test
    fun `probe refuses a folder whose renames give another name`() {
        assertFalse(probeFolder(FaultyFolder(folder(), renamedTo = { "$it (1)" })))
    }

    @Test
    fun `probe refuses a folder that cannot be written`() {
        assertFalse(probeFolder(FileFolder(tmp.newFile("plain"))))
    }

    private fun session(
        known: ByteArray?,
        startedAt: Long = STARTED_AT,
    ) = SaveSession(folder(), "game.srm", known, folder("aside"), folder("backups"), startedAt)

    @Test
    fun `session skips the write when bytes are unchanged since load`() {
        writeSave(folder(), "game.srm", byteArrayOf(1, 2))
        File(dir(), "game.srm").setLastModified(1_000_000L)
        assertEquals(SaveWrite.Skipped, session(byteArrayOf(1, 2)).save(byteArrayOf(1, 2)))
        assertEquals(1_000_000L, File(dir(), "game.srm").lastModified())
    }

    @Test
    fun `session skips the write when bytes are unchanged since last write`() {
        val session = session(null)
        assertEquals(SaveWrite.Written, session.save(byteArrayOf(5)))
        File(dir(), "game.srm").setLastModified(1_000_000L)
        assertEquals(SaveWrite.Skipped, session.save(byteArrayOf(5)))
        assertEquals(1_000_000L, File(dir(), "game.srm").lastModified())
    }

    @Test
    fun `session writes when bytes changed`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        assertEquals(SaveWrite.Written, session(byteArrayOf(1)).save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(2), File(dir(), "game.srm").readBytes())
    }

    @Test
    fun `session never writes an empty save memory`() {
        assertEquals(SaveWrite.Skipped, session(null).save(ByteArray(0)))
        assertFalse(File(dir(), "game.srm").exists())
    }

    @Test
    fun `session retries the same bytes after a failed write`() {
        val flaky = FaultyFolder(folder(), failAt = 1)
        val session = SaveSession(flaky, "game.srm", null, folder("aside"), folder("backups"))
        assertTrue(session.save(byteArrayOf(1)) is SaveWrite.Failed)
        assertFalse(File(dir(), "game.srm").exists())
        assertEquals(SaveWrite.Written, session.save(byteArrayOf(1)))
        assertArrayEquals(byteArrayOf(1), File(dir(), "game.srm").readBytes())
    }

    @Test
    fun `a conflict whose set-aside write fails fails, keeps the save and retries the set-aside later`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val aside = FaultyFolder(folder("aside"), failAt = 1)
        val session = SaveSession(folder(), "game.srm", byteArrayOf(1), aside, folder("backups"), STARTED_AT)
        writeSave(folder(), "game.srm", byteArrayOf(8))

        assertTrue(session.save(byteArrayOf(2)) is SaveWrite.Failed)
        assertArrayEquals(byteArrayOf(8), File(dir(), "game.srm").readBytes())
        assertFalse(File(dir("aside"), ASIDE).exists())

        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(8), File(dir(), "game.srm").readBytes())
        assertArrayEquals(byteArrayOf(2), File(dir("aside"), ASIDE).readBytes())
    }

    @Test
    fun `after keepOriginal the session never writes the original save and sets its bytes aside`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val session = session(byteArrayOf(1))
        session.keepOriginal()

        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(2)))
        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(3)))

        assertArrayEquals(byteArrayOf(1), File(dir(), "game.srm").readBytes())
        assertArrayEquals(byteArrayOf(3), File(dir("aside"), ASIDE).readBytes())
    }

    @Test
    fun `a session moved after keepOriginal does not write the save of the other folder`() {
        val other = FileFolder(dir("other"))
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val session = session(byteArrayOf(1))
        session.keepOriginal()
        val moved = session.movedTo(other)

        assertEquals(SaveWrite.Conflict, moved.save(byteArrayOf(2)))

        assertFalse(File(dir("other"), "game.srm").exists())
        assertArrayEquals(byteArrayOf(2), File(dir("aside"), ASIDE).readBytes())
    }

    @Test
    fun `a save changed by another app is kept and the session bytes are set aside`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val session = session(byteArrayOf(1))
        writeSave(folder(), "game.srm", byteArrayOf(8, 8))

        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(2)))

        assertArrayEquals(byteArrayOf(8, 8), File(dir(), "game.srm").readBytes())
        assertArrayEquals(byteArrayOf(2), File(dir("aside"), ASIDE).readBytes())
    }

    @Test
    fun `a save that appeared during a session that started without one is not replaced`() {
        val session = session(null)
        writeSave(folder(), "game.srm", byteArrayOf(8))
        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(8), File(dir(), "game.srm").readBytes())
    }

    @Test
    fun `after a conflict every later save of the session goes aside`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val session = session(byteArrayOf(1))
        writeSave(folder(), "game.srm", byteArrayOf(8))
        session.save(byteArrayOf(2))

        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(3)))

        assertArrayEquals(byteArrayOf(8), File(dir(), "game.srm").readBytes())
        assertArrayEquals(byteArrayOf(3), File(dir("aside"), ASIDE).readBytes())
    }

    @Test
    fun `session writes again when the save was deleted meanwhile`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val session = session(byteArrayOf(1))
        File(dir(), "game.srm").delete()
        assertEquals(SaveWrite.Written, session.save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(2), File(dir(), "game.srm").readBytes())
    }

    @Test
    fun `a session moved to a folder that holds another save of the game sets its bytes aside`() {
        writeSave(folder("other"), "game.srm", byteArrayOf(9))
        val moved = session(byteArrayOf(1)).movedTo(folder("other"))

        assertEquals(SaveWrite.Conflict, moved.save(byteArrayOf(2)))

        assertArrayEquals(byteArrayOf(9), File(dir("other"), "game.srm").readBytes())
        assertArrayEquals(byteArrayOf(2), File(dir("aside"), ASIDE).readBytes())
    }

    @Test
    fun `a session moved to an empty folder writes the bytes it already knew`() {
        val moved = session(byteArrayOf(1)).movedTo(folder("other"))
        assertEquals(SaveWrite.Written, moved.save(byteArrayOf(1)))
        assertArrayEquals(byteArrayOf(1), File(dir("other"), "game.srm").readBytes())
    }

    @Test
    fun `a session moved to a folder holding exactly its bytes skips without conflict`() {
        writeSave(folder("other"), "game.srm", byteArrayOf(1))
        val moved = session(byteArrayOf(1)).movedTo(folder("other"))
        assertEquals(SaveWrite.Skipped, moved.save(byteArrayOf(1)))
        assertTrue(files("aside").isEmpty())
    }

    @Test
    fun `a session moved back after a late failure does not see its own bytes as a conflict`() {
        writeSave(folder(), "game.srm", old)
        val session =
            SaveSession(LateFailFolder(folder(), "game.srm"), "game.srm", old, folder("aside"), folder("backups"))
        assertTrue(session.save(new) is SaveWrite.Failed)
        assertEquals(SaveWrite.Skipped, session.movedTo(folder()).save(new))
        assertTrue(files("aside").isEmpty())
    }

    @Test
    fun `a session moved to a folder without a save of the game writes there`() {
        val moved = session(byteArrayOf(1)).movedTo(folder("other"))
        assertEquals(SaveWrite.Written, moved.save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(2), File(dir("other"), "game.srm").readBytes())
    }

    @Test
    fun `session fails without writing when the current save is unreadable`() {
        File(dir(), "game.srm").mkdirs()
        assertTrue(session(byteArrayOf(1)).save(byteArrayOf(2)) is SaveWrite.Failed)
        assertFalse(File(dir("aside"), ASIDE).exists())
    }

    @Test
    fun `a backup that cannot be deleted after the new save is in place is still a written save`() {
        writeSave(folder(), "game.srm", old)
        val faulty = FaultyFolder(folder(), failAt = LAST_CHANGE)
        assertEquals(SaveWrite.Written, writeSave(faulty, "game.srm", new))
        assertArrayEquals(new, loaded(folder()))
        assertEquals(setOf("game.srm"), files())
    }

    @Test
    fun `a session whose backup could not be deleted does not see its own save as a foreign change`() {
        writeSave(folder(), "game.srm", old)
        val session =
            SaveSession(
                FaultyFolder(folder(), failAt = LAST_CHANGE),
                "game.srm",
                old,
                folder("aside"),
                folder("backups"),
            )
        assertEquals(SaveWrite.Written, session.save(new))
        assertEquals(SaveWrite.Written, session.save(byteArrayOf(9)))
        assertArrayEquals(byteArrayOf(9), loaded(folder()))
        assertTrue(files("aside").isEmpty())
    }

    @Test
    fun `a failed write that left its bytes in the folder is not a conflict at the next save`() {
        writeSave(folder(), "game.srm", old)
        val session =
            SaveSession(LateFailFolder(folder(), "game.srm"), "game.srm", old, folder("aside"), folder("backups"))
        assertTrue(session.save(new) is SaveWrite.Failed)
        assertArrayEquals(new, loaded(folder()))
        assertEquals(SaveWrite.Skipped, session.save(new))
        assertArrayEquals(new, loaded(folder()))
        assertTrue(files("aside").isEmpty())
    }

    @Test
    fun `a foreign change after a failed attempt is still a conflict`() {
        writeSave(folder(), "game.srm", old)
        val session =
            SaveSession(
                FaultyFolder(folder(), failAt = 1),
                "game.srm",
                old,
                folder("aside"),
                folder("backups"),
                STARTED_AT,
            )
        assertTrue(session.save(new) is SaveWrite.Failed)
        writeSave(folder(), "game.srm", byteArrayOf(7, 7, 7, 7))
        assertEquals(SaveWrite.Conflict, session.save(new))
        assertArrayEquals(byteArrayOf(7, 7, 7, 7), loaded(folder()))
        assertArrayEquals(new, loaded(folder("aside"), ASIDE))
    }

    @Test
    fun `two sessions of the same game each keep their own set-aside file`() {
        writeSave(folder(), "game.srm", byteArrayOf(8))
        val first = session(byteArrayOf(1), startedAt = STARTED_AT)
        val second = session(byteArrayOf(1), startedAt = STARTED_AT + 5_000L)
        assertEquals(SaveWrite.Conflict, first.save(byteArrayOf(2)))
        assertEquals(SaveWrite.Conflict, second.save(byteArrayOf(3)))
        assertEquals(setOf(ASIDE, "game.19700102-010106.srm"), files("aside"))
        assertArrayEquals(byteArrayOf(2), File(dir("aside"), ASIDE).readBytes())
        assertArrayEquals(byteArrayOf(3), File(dir("aside"), "game.19700102-010106.srm").readBytes())
    }

    @Test
    fun `a second set-aside of one session replaces only its own file`() {
        writeSave(folder(), "game.srm", byteArrayOf(8))
        File(dir("aside"), "game.19700101-000000.srm").writeBytes(byteArrayOf(5))
        val session = session(byteArrayOf(1))
        session.save(byteArrayOf(2))
        session.save(byteArrayOf(3))
        assertEquals(setOf(ASIDE, "game.19700101-000000.srm"), files("aside"))
        assertArrayEquals(byteArrayOf(3), File(dir("aside"), ASIDE).readBytes())
        assertArrayEquals(byteArrayOf(5), File(dir("aside"), "game.19700101-000000.srm").readBytes())
    }

    @Test
    fun `the set-aside name survives a move of the session`() {
        writeSave(folder("other"), "game.srm", byteArrayOf(9))
        val moved = session(byteArrayOf(1)).movedTo(folder("other"))
        moved.save(byteArrayOf(2))
        File(dir("other"), "game.srm").writeBytes(byteArrayOf(9, 9))
        moved.movedTo(folder("other")).save(byteArrayOf(3))
        assertEquals(setOf(ASIDE), files("aside"))
        assertArrayEquals(byteArrayOf(3), File(dir("aside"), ASIDE).readBytes())
    }

    @Test
    fun `a set-aside file of another session with the same time is not replaced`() {
        writeSave(folder(), "game.srm", byteArrayOf(8))
        File(dir("aside"), ASIDE).writeBytes(byteArrayOf(5))
        assertEquals(SaveWrite.Conflict, session(byteArrayOf(1)).save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(5), File(dir("aside"), ASIDE).readBytes())
        assertArrayEquals(byteArrayOf(2), File(dir("aside"), "game.19700102-010101-1.srm").readBytes())
    }

    @Test
    fun `deleteStateFile refuses every name that is not a state name and deletes nothing`() {
        val folder = folder()
        val refused =
            listOf(
                "game.srm",
                tempName("game.slot1.omstate"),
                completeName("game.slot1.omstate"),
                previousName("game.slot1.omstate"),
                ".syncthing.game.slot1.omstate",
                "game.slot1.sync-conflict-20261130-120000-ABCDEFG.omstate",
                "game.sync-conflict-20261130-120000-ABCDEFG.srm",
                "game.slot1.omstate.txt",
            )
        for (name in refused) {
            File(dir(), name).writeBytes(old)
        }
        val before = files()

        for (name in refused) {
            assertEquals(name, StateDeletion.Refused, deleteStateFile(folder, name))
        }

        assertEquals(before, files())
        assertArrayEquals(old, File(dir(), "game.srm").readBytes())
    }

    @Test
    fun `deleteStateFile deletes a state file`() {
        File(dir(), "game.auto.omstate").writeBytes(old)
        assertEquals(StateDeletion.Deleted, deleteStateFile(folder(), "game.auto.omstate"))
        assertEquals(emptySet<String>(), files())
    }

    private fun backupSession(
        known: ByteArray?,
        startedAt: Long = STARTED_AT,
        backups: Folder = folder("backups"),
    ) = SaveSession(folder(), "game.srm", known, folder("aside"), backups, startedAt)

    @Test
    fun `first write over an existing save backs up the previous bytes under a timestamped name`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        assertEquals(SaveWrite.Written, backupSession(byteArrayOf(1)).save(byteArrayOf(2)))
        assertEquals(setOf("game.19700102-010101.srm"), files("backups"))
        assertArrayEquals(byteArrayOf(1), File(dir("backups"), "game.19700102-010101.srm").readBytes())
        assertArrayEquals(byteArrayOf(2), File(dir(), "game.srm").readBytes())
    }

    @Test
    fun `a second write in the same session adds no backup`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val session = backupSession(byteArrayOf(1))
        session.save(byteArrayOf(2))
        assertEquals(SaveWrite.Written, session.save(byteArrayOf(3)))
        assertEquals(setOf("game.19700102-010101.srm"), files("backups"))
        assertArrayEquals(byteArrayOf(1), File(dir("backups"), "game.19700102-010101.srm").readBytes())
    }

    @Test
    fun `no backup when the save did not exist`() {
        assertEquals(SaveWrite.Written, backupSession(null).save(byteArrayOf(2)))
        assertEquals(emptySet<String>(), files("backups"))
    }

    @Test
    fun `keeps the 3 most recent backups of a save and deletes the oldest`() {
        writeSave(folder(), "game.srm", byteArrayOf(0))
        for (i in 1..4) {
            backupSession(byteArrayOf((i - 1).toByte()), STARTED_AT + i * 1000L).save(byteArrayOf(i.toByte()))
        }
        assertEquals(
            setOf("game.19700102-010103.srm", "game.19700102-010104.srm", "game.19700102-010105.srm"),
            files("backups"),
        )
        assertArrayEquals(byteArrayOf(1), File(dir("backups"), "game.19700102-010103.srm").readBytes())
    }

    @Test
    fun `backups of another save are neither counted nor deleted`() {
        File(dir("backups"), "other.19700101-000001.srm").writeBytes(byteArrayOf(9))
        writeSave(folder(), "game.srm", byteArrayOf(0))
        for (i in 1..4) {
            backupSession(byteArrayOf((i - 1).toByte()), STARTED_AT + i * 1000L).save(byteArrayOf(i.toByte()))
        }
        assertTrue(File(dir("backups"), "other.19700101-000001.srm").exists())
        assertEquals(4, files("backups").size)
    }

    @Test
    fun `a backup that cannot be written keeps the original and sets the progress aside`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val failing = FaultyFolder(folder("backups"), failAt = 1)
        val session = backupSession(byteArrayOf(1), backups = failing)
        assertEquals(SaveWrite.BackupFailed, session.save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(1), File(dir(), "game.srm").readBytes())
        assertArrayEquals(byteArrayOf(2), File(dir("aside"), ASIDE).readBytes())
        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(3)))
        assertArrayEquals(byteArrayOf(1), File(dir(), "game.srm").readBytes())
    }

    @Test
    fun `a session whose save changed elsewhere makes no backup`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val session = backupSession(byteArrayOf(1))
        writeSave(folder(), "game.srm", byteArrayOf(8))
        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(2)))
        assertEquals(emptySet<String>(), files("backups"))
    }

    @Test
    fun `a session whose original is kept makes no backup`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val session = backupSession(byteArrayOf(1))
        session.keepOriginal()
        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(2)))
        assertEquals(emptySet<String>(), files("backups"))
        assertArrayEquals(byteArrayOf(1), File(dir(), "game.srm").readBytes())
    }

    @Test
    fun `a backup failure whose set-aside write also fails is reported at the first set-aside that succeeds`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        val failingBackups = FaultyFolder(folder("backups"), failAt = 1)
        val failingAside = FaultyFolder(folder("aside"), failAt = 1)
        val session = SaveSession(folder(), "game.srm", byteArrayOf(1), failingAside, failingBackups, STARTED_AT)
        assertTrue(session.save(byteArrayOf(2)) is SaveWrite.Failed)
        assertArrayEquals(byteArrayOf(1), File(dir(), "game.srm").readBytes())
        assertEquals(SaveWrite.BackupFailed, session.save(byteArrayOf(3)))
        assertEquals(SaveWrite.Conflict, session.save(byteArrayOf(4)))
        assertArrayEquals(byteArrayOf(1), File(dir(), "game.srm").readBytes())
    }

    @Test
    fun `a moved session backs up the save it finds when it is the one it knows`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        writeSave(folder("other"), "game.srm", byteArrayOf(1))
        val moved = backupSession(byteArrayOf(1)).movedTo(folder("other"))
        assertEquals(SaveWrite.Written, moved.save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(1), File(dir("backups"), "game.19700102-010101.srm").readBytes())
    }

    @Test
    fun `a moved session leaves a different save in the new folder untouched and makes no backup`() {
        writeSave(folder(), "game.srm", byteArrayOf(1))
        writeSave(folder("other"), "game.srm", byteArrayOf(9))
        val moved = backupSession(byteArrayOf(1)).movedTo(folder("other"))
        assertEquals(SaveWrite.Conflict, moved.save(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(9), File(dir("other"), "game.srm").readBytes())
        assertEquals(emptySet<String>(), files("backups"))
    }

    @Test
    fun `a retry report adds what the first try copied and no longer lists it as already there`() {
        val first =
            CopyReport(copied = listOf("gba/a.srm"), skipped = listOf("gba/s.srm"), failed = listOf("gba/b.srm"))
        val retry =
            CopyReport(copied = listOf("gba/b.srm"), skipped = listOf("gba/s.srm", "gba/a.srm"), failed = emptyList())
        val merged = retry.joinedTo(first)
        assertEquals(listOf("gba/a.srm", "gba/b.srm"), merged.copied)
        assertEquals(listOf("gba/s.srm"), merged.skipped)
        assertEquals(emptyList<String>(), merged.failed)
    }

    @Test
    fun `a retry report keeps the failures of the retry only`() {
        val first =
            CopyReport(copied = listOf("gba/a.srm"), skipped = emptyList(), failed = listOf("gba/b.srm", "gba/c.srm"))
        val retry =
            CopyReport(copied = listOf("gba/b.srm"), skipped = listOf("gba/a.srm"), failed = listOf("gba/c.srm"))
        assertEquals(listOf("gba/c.srm"), retry.joinedTo(first).failed)
    }
}
