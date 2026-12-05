package dev.neolao.omniretro.save

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/** Exclusive access to the saves: between the coroutines of the process, then between the processes of the app. */
class SaveLock {
    private val mutex = Mutex()
    private var lockFile: LockFile? = null

    /** Makes the lock exclusive across processes; called once at app start. */
    fun useLockFile(file: File) {
        lockFile = LockFile(file)
    }

    suspend fun <T> withLock(block: suspend () -> T): T =
        mutex.withLock {
            val held = lockFile?.acquire()
            try {
                block()
            } finally {
                held?.close()
            }
        }
}
