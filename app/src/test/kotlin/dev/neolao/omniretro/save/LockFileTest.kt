package dev.neolao.omniretro.save

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.channels.OverlappingFileLockException

class LockFileTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `acquire creates a missing lock file`() {
        val file = tmp.root.resolve("save.lock")
        LockFile(file).acquire().close()
        assertTrue(file.isFile)
    }

    @Test
    fun `acquire leaves the content of an existing file untouched`() {
        val file = tmp.root.resolve("save.lock")
        file.writeText("kept")
        LockFile(file).acquire().close()
        assertEquals("kept", file.readText())
    }

    @Test
    fun `acquire is refused while held and succeeds after close`() {
        val lockFile = LockFile(tmp.root.resolve("save.lock"))
        val held = lockFile.acquire()
        val second = runCatching { lockFile.acquire() }.exceptionOrNull()
        assertTrue(second is OverlappingFileLockException)
        held.close()
        lockFile.acquire().close()
    }
}
