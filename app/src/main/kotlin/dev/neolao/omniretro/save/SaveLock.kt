package dev.neolao.omniretro.save

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Exclusive access to the saves: between the coroutines of the process, then between the processes of the app. */
class SaveLock {
    // The file lock blocks while another process holds it: it is taken and released off the caller's thread.
    private val mutex = Mutex()
    private var lockFile: LockFile? = null

    /** Makes the lock exclusive across processes; called once at app start. */
    fun useLockFile(file: File) {
        lockFile = LockFile(file)
    }

    suspend fun <T> withLock(block: suspend () -> T): T =
        mutex.withLock {
            val held = withContext(Dispatchers.IO + NonCancellable) { lockFile?.acquire() }
            try {
                block()
            } finally {
                withContext(Dispatchers.IO + NonCancellable) { held?.close() }
            }
        }
}
