package dev.neolao.omniretro.save

import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.channels.OverlappingFileLockException

class SaveLockTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `lock file is held while the block runs and released after`() {
        val lockFile = LockFile(tmp.root.resolve("save.lock"))
        val saveLock = SaveLock()
        saveLock.useLockFile(tmp.root.resolve("save.lock"))
        var heldInside = false
        runBlocking {
            saveLock.withLock {
                heldInside = runCatching { lockFile.acquire() }.exceptionOrNull() is OverlappingFileLockException
            }
        }
        assertTrue(heldInside)
        lockFile.acquire().close()
    }

    @Test
    fun `lock file is released when the block throws`() {
        val lockFile = LockFile(tmp.root.resolve("save.lock"))
        val saveLock = SaveLock()
        saveLock.useLockFile(tmp.root.resolve("save.lock"))
        runCatching { runBlocking { saveLock.withLock { error("boom") } } }
        lockFile.acquire().close()
    }

    @Test
    fun `blocks never overlap in one process`() {
        val saveLock = SaveLock()
        saveLock.useLockFile(tmp.root.resolve("save.lock"))
        val events = mutableListOf<String>()
        runBlocking {
            val first =
                async {
                    saveLock.withLock {
                        events.add("a in")
                        delay(50)
                        events.add("a out")
                    }
                }
            val second =
                async {
                    saveLock.withLock {
                        events.add("b in")
                        delay(10)
                        events.add("b out")
                    }
                }
            first.await()
            second.await()
        }
        assertEquals(listOf("a in", "a out", "b in", "b out"), events)
    }

    @Test
    fun `works without a lock file`() {
        val result = runBlocking { SaveLock().withLock { 7 } }
        assertEquals(7, result)
    }
}
