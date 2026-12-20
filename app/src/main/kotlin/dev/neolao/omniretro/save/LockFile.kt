package dev.neolao.omniretro.save

import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile

/**
 * A lock on a file shared by every process of the app. A second lock in the same JVM throws
 * OverlappingFileLockException, so callers serialize their own threads first.
 */
class LockFile(
    private val file: File,
) {
    /** Waits for the lock; closing the returned handle releases it. */
    fun acquire(): Closeable {
        val channel = RandomAccessFile(file, "rw").channel
        try {
            channel.lock()
        } catch (failure: Exception) {
            channel.close()
            throw failure
        }
        return channel
    }
}
