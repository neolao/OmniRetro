package dev.neolao.omniretro.update

import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.coroutines.cancellation.CancellationException

class GitHubReleasesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val body =
        """{"tag_name":"v0.3.0","body":"Fixes","draft":false,"prerelease":false,"assets":[""" +
            """{"name":"OmniRetro-v0.3.0.apk","browser_download_url":"https://example.org/a.apk","size":5}]}"""

    private fun target() = File(folder.root, "OmniRetro-update.apk")

    private fun save(
        bytes: ByteArray,
        size: Long,
        progress: MutableList<Long> = mutableListOf(),
    ) = runBlocking { saveStream(ByteArrayInputStream(bytes), size, target()) { progress.add(it) } }

    @Test
    fun `a body is saved into a folder that does not exist yet`() {
        val nested = File(folder.root, "shared/OmniRetro-update.apk")
        val saved = runBlocking { saveStream(ByteArrayInputStream(byteArrayOf(1, 2, 3)), 3, nested) {} }
        assertTrue(saved)
        assertArrayEquals(byteArrayOf(1, 2, 3), nested.readBytes())
    }

    @Test
    fun `a 200 with a release body is fetched`() {
        val expected = Release(Version(0, 3, 0), "Fixes", "https://example.org/a.apk", 5)
        assertEquals(Fetch.Fetched(expected), fetchResult(200, DeviceAbi.With64Bit) { body })
    }

    @Test
    fun `a 200 without the apk of this device has no release`() {
        assertEquals(Fetch.Fetched(null), fetchResult(200, DeviceAbi.Only32Bit) { body })
    }

    @Test
    fun `a 200 with an unreadable body has no release`() {
        assertEquals(Fetch.Fetched(null), fetchResult(200, DeviceAbi.With64Bit) { "garbage" })
    }

    @Test
    fun `a 404 has no release`() {
        assertEquals(Fetch.Fetched(null), fetchResult(404, DeviceAbi.With64Bit) { error("not read") })
    }

    @Test
    fun `a 403 or a 500 is unreachable`() {
        assertEquals(Fetch.Unreachable, fetchResult(403, DeviceAbi.With64Bit) { body })
        assertEquals(Fetch.Unreachable, fetchResult(500, DeviceAbi.With64Bit) { body })
    }

    @Test
    fun `a body read failing is unreachable`() {
        assertEquals(Fetch.Unreachable, fetchResult(200, DeviceAbi.With64Bit) { throw IOException("reset") })
    }

    @Test
    fun `saves a body of the expected size`() {
        val bytes = byteArrayOf(1, 2, 3, 4, 5)
        assertTrue(save(bytes, 5))
        assertArrayEquals(bytes, target().readBytes())
        assertEquals(listOf("OmniRetro-update.apk"), folder.root.list()!!.toList())
    }

    @Test
    fun `a short body saves nothing`() {
        assertFalse(save(byteArrayOf(1, 2, 3), 5))
        assertEquals(emptyList<String>(), folder.root.list()!!.toList())
    }

    @Test
    fun `a long body saves nothing`() {
        assertFalse(save(byteArrayOf(1, 2, 3, 4, 5, 6), 5))
        assertEquals(emptyList<String>(), folder.root.list()!!.toList())
    }

    @Test
    fun `reports the increasing byte counts`() {
        val progress = mutableListOf<Long>()
        val bytes = ByteArray(150_000) { it.toByte() }
        assertTrue(save(bytes, 150_000, progress))
        assertTrue(progress.size > 1)
        assertEquals(progress.sorted().distinct(), progress)
        assertEquals(150_000L, progress.last())
    }

    @Test
    fun `an old target is replaced on success`() {
        target().writeBytes(byteArrayOf(9, 9, 9))
        assertTrue(save(byteArrayOf(1, 2), 2))
        assertArrayEquals(byteArrayOf(1, 2), target().readBytes())
    }

    @Test
    fun `an old target is removed when the new body fails`() {
        target().writeBytes(byteArrayOf(9, 9, 9))
        assertFalse(save(byteArrayOf(1), 2))
        assertEquals(emptyList<String>(), folder.root.list()!!.toList())
    }

    @Test
    fun `a read failing saves nothing`() {
        val broken =
            object : InputStream() {
                override fun read(): Int = throw IOException("reset")
            }
        val saved = runBlocking { saveStream(broken, 5, target()) {} }
        assertFalse(saved)
        assertEquals(emptyList<String>(), folder.root.list()!!.toList())
    }

    @Test
    fun `a cancelled save leaves no file and propagates the cancellation`() {
        val cancelled =
            runCatching {
                runBlocking {
                    val job = coroutineContext.job
                    val cancelling =
                        object : InputStream() {
                            override fun read(): Int = 1

                            override fun read(
                                buffer: ByteArray,
                                offset: Int,
                                length: Int,
                            ): Int {
                                job.cancel()
                                return 1
                            }
                        }
                    saveStream(cancelling, 10, target()) {}
                }
            }.exceptionOrNull()
        assertTrue(cancelled is CancellationException)
        assertEquals(emptyList<String>(), folder.root.list()!!.toList())
    }
}
