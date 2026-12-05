package dev.neolao.omniretro.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class SettingsFileTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun open(legacy: () -> Map<String, String> = { emptyMap() }) =
        SettingsFile(tmp.root.resolve("settings.properties"), legacy)

    @Test
    fun `returns null for a key when the file does not exist`() {
        assertNull(open().get("missing"))
    }

    @Test
    fun `another instance on the same file sees the latest value`() {
        val first = open()
        val second = open()
        first.set("a", "1")
        assertEquals("1", second.get("a"))
        second.set("a", "2")
        assertEquals("2", first.get("a"))
    }

    @Test
    fun `two instances writing different keys keep both`() {
        val first = open()
        val second = open()
        first.set("a", "1")
        second.set("b", "2")
        first.set("c", "3")
        assertEquals(listOf("1", "2", "3"), listOf("a", "b", "c").map { open().get(it) })
    }

    @Test
    fun `setting null removes the key`() {
        val store = open()
        store.set("a", "1")
        store.set("a", null)
        assertNull(open().get("a"))
    }

    @Test
    fun `setAll writes every key together`() {
        val store = open()
        store.setAll(mapOf("a" to "1", "b" to "2"))
        assertEquals(listOf("1", "2"), listOf("a", "b").map { open().get(it) })
    }

    @Test
    fun `values with separators newlines and unicode round-trip`() {
        val value = "a=b:c\nd\\e é 日本 🎮  "
        open().set("k=ey:1", value)
        assertEquals(value, open().get("k=ey:1"))
    }

    @Test
    fun `imports the legacy values once on first access`() {
        var calls = 0
        val legacy = {
            calls += 1
            mapOf("flag" to "true", "opacity" to "0.5")
        }
        val store = open(legacy)
        assertEquals("true", store.get("flag"))
        store.set("flag", "false")
        assertEquals("false", open(legacy).get("flag"))
        assertEquals("0.5", open(legacy).get("opacity"))
        assertEquals(1, calls)
    }

    @Test
    fun `an empty legacy import is not retried`() {
        var calls = 0
        val legacy = {
            calls += 1
            emptyMap<String, String>()
        }
        open(legacy).get("a")
        open(legacy).get("a")
        assertEquals(1, calls)
    }

    @Test
    fun `a corrupt file reads as defaults and a write replaces it`() {
        tmp.root.resolve("settings.properties").writeText("a=\\uZZZZ")
        val store = open()
        assertNull(store.get("a"))
        store.set("b", "2")
        assertEquals("2", open().get("b"))
    }

    @Test
    fun `a failed legacy import leaves no file so it is retried`() {
        var fail = true
        val legacy = {
            check(!fail) { "preferences unreadable" }
            mapOf("a" to "1")
        }
        runCatching { open(legacy).get("a") }
        fail = false
        assertEquals("1", open(legacy).get("a"))
    }

    @Test
    fun `a read failure during a write leaves the other keys intact`() {
        val settings = open()
        settings.set("folder", "/roms")
        val file = tmp.root.resolve("settings.properties")
        file.setReadable(false)
        Assume.assumeFalse("file stays readable (running as root)", file.canRead())

        assertThrows(IOException::class.java) { settings.set("other", "1") }

        file.setReadable(true)
        assertEquals("/roms", open().get("folder"))
        assertNull(open().get("other"))
        assertFalse(tmp.root.resolve("settings.properties.tmp").exists())
    }

    @Test
    fun `a failed replace leaves no temp file`() {
        val settings = open()
        tmp.root.resolve("settings.properties").mkdir()

        assertThrows(IOException::class.java) { settings.set("a", "1") }

        assertFalse(tmp.root.resolve("settings.properties.tmp").exists())
    }

    @Test
    fun `update gives the function the value stored by another instance`() {
        val first = open()
        val second = open()
        first.set("a", "1")
        second.update("a") { old -> old + "+2" }
        assertEquals("1+2", first.get("a"))
    }

    @Test
    fun `update removes the key when the function returns null`() {
        val file = open()
        file.set("a", "1")
        file.update("a") { null }
        assertNull(file.get("a"))
    }

    @Test
    fun `an update waits for a running update of another instance and sees its value`() {
        val first = open()
        val second = open()
        val started = java.util.concurrent.CountDownLatch(1)
        val running =
            Thread {
                first.update("a") { old ->
                    started.countDown()
                    Thread.sleep(300)
                    old.orEmpty() + "x"
                }
            }
        running.start()
        started.await()
        second.update("a") { old -> old.orEmpty() + "y" }
        running.join()
        assertEquals("xy", first.get("a"))
    }
}
