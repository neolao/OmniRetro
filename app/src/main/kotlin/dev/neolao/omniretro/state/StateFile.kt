package dev.neolao.omniretro.state

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest

/**
 * One save state: the emulator [state] with its [png] screenshot (empty when none), taken at [takenAt]
 * (epoch milliseconds) by core [coreId]. [srmAtStart] and [srmAtWrite] are the SHA-256 of the save RAM
 * when the session started and when this state was written; null when there was no save RAM.
 */
class StateFile(
    val coreId: String,
    val takenAt: Long,
    val srmAtStart: ByteArray?,
    val srmAtWrite: ByteArray?,
    val png: ByteArray,
    val state: ByteArray,
)

sealed interface StateDecode {
    data class Valid(
        val file: StateFile,
    ) : StateDecode

    data class Invalid(
        val reason: String,
    ) : StateDecode
}

private const val MAGIC = "OMNISTATE"
private const val VERSION = 1
private const val HASH_SIZE = 32

/** SHA-256 of save RAM bytes, as stored in a [StateFile]. */
fun saveRamHash(bytes: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(bytes)

/**
 * Layout, big-endian: magic, u16 version, u16 core id length + UTF-8 core id, i64 takenAt, then for
 * each hash a u8 length (0 or 32) and the hash, u32 png length + png, u32 state length + state, and
 * the SHA-256 of everything before it.
 */
fun encodeStateFile(file: StateFile): ByteArray {
    val bytes = ByteArrayOutputStream()
    val out = DataOutputStream(bytes)
    out.write(MAGIC.toByteArray(Charsets.US_ASCII))
    out.writeShort(VERSION)
    val core = file.coreId.toByteArray(Charsets.UTF_8)
    out.writeShort(core.size)
    out.write(core)
    out.writeLong(file.takenAt)
    writeHash(out, file.srmAtStart)
    writeHash(out, file.srmAtWrite)
    out.writeInt(file.png.size)
    out.write(file.png)
    out.writeInt(file.state.size)
    out.write(file.state)
    val body = bytes.toByteArray()
    return body + saveRamHash(body)
}

private fun writeHash(
    out: DataOutputStream,
    hash: ByteArray?,
) {
    if (hash == null) {
        out.writeByte(0)
        return
    }
    out.writeByte(HASH_SIZE)
    out.write(hash)
}

/** The state in [bytes], or [StateDecode.Invalid] for anything that is not a whole, known container. */
fun decodeStateFile(bytes: ByteArray): StateDecode {
    if (bytes.size < MAGIC.length + HASH_SIZE) {
        return StateDecode.Invalid("too short")
    }
    val bodySize = bytes.size - HASH_SIZE
    val footer = bytes.copyOfRange(bodySize, bytes.size)
    if (!MessageDigest.isEqual(footer, saveRamHash(bytes.copyOf(bodySize)))) {
        return StateDecode.Invalid("checksum mismatch")
    }
    val cursor = Cursor(ByteBuffer.wrap(bytes, 0, bodySize))
    if (!cursor.take(MAGIC.length).contentEquals(MAGIC.toByteArray(Charsets.US_ASCII))) {
        return StateDecode.Invalid("not a state file")
    }
    if (cursor.unsigned(Short.SIZE_BYTES) != VERSION) {
        return StateDecode.Invalid("unknown version")
    }
    val coreId = cursor.take(cursor.unsigned(Short.SIZE_BYTES)).toString(Charsets.UTF_8)
    val takenAt = cursor.long()
    val srmAtStart = cursor.hash()
    val srmAtWrite = cursor.hash()
    val png = cursor.take(cursor.unsigned(Int.SIZE_BYTES))
    val state = cursor.take(cursor.unsigned(Int.SIZE_BYTES))
    if (!cursor.endedExactly()) {
        return StateDecode.Invalid("bad lengths")
    }
    return StateDecode.Valid(StateFile(coreId, takenAt, srmAtStart, srmAtWrite, png, state))
}

/**
 * Reads [body] front to back. Every length is checked against what remains before anything is
 * allocated; a read past the end or a bad hash length marks the cursor failed and returns an empty value.
 */
private class Cursor(
    private val body: ByteBuffer,
) {
    private var failed = false

    fun take(length: Int): ByteArray {
        if (length < 0 || length > body.remaining()) {
            failed = true
            return ByteArray(0)
        }
        val bytes = ByteArray(length)
        body.get(bytes)
        return bytes
    }

    /** A big-endian integer of [size] bytes (1, 2 or 4), unsigned below 4; negative when cut or when 4 bytes exceed an Int. */
    fun unsigned(size: Int): Int {
        if (size > body.remaining()) {
            failed = true
            return -1
        }
        if (size == Byte.SIZE_BYTES) {
            return body.get().toInt() and 0xFF
        }
        if (size == Short.SIZE_BYTES) {
            return body.getShort().toInt() and 0xFFFF
        }
        return body.getInt()
    }

    fun long(): Long {
        if (Long.SIZE_BYTES > body.remaining()) {
            failed = true
            return 0
        }
        return body.getLong()
    }

    fun hash(): ByteArray? {
        val length = unsigned(Byte.SIZE_BYTES)
        if (length == 0) {
            return null
        }
        if (length != HASH_SIZE) {
            failed = true
            return null
        }
        return take(HASH_SIZE)
    }

    fun endedExactly(): Boolean = !failed && !body.hasRemaining()
}
