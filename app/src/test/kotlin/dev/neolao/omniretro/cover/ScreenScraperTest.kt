package dev.neolao.omniretro.cover

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ScreenScraperTest {
    private val access = ScreenScraperAccess("dev", "secret", "", "")

    private fun json(vararg medias: String) = """{"response":{"jeu":{"medias":[${medias.joinToString(",")}]}}}"""

    private fun media(
        type: String,
        region: String,
        url: String,
    ) = """{"type":"$type","region":"$region","url":"$url","format":"png"}"""

    @Test
    fun `every known system but arcade has a ScreenScraper id`() {
        for (system in KNOWN_SYSTEMS - "arcade") {
            assertNotNull(system, screenScraperSystemId(system))
        }
    }

    @Test
    fun `a system id is the one of the service`() {
        assertEquals(12, screenScraperSystemId("gba"))
        assertEquals(1, screenScraperSystemId("md"))
        assertNull(screenScraperSystemId("unknown"))
        assertNull(screenScraperSystemId("arcade"))
    }

    @Test
    fun `access without developer password is incomplete`() {
        assertTrue(access.isComplete)
        assertFalse(ScreenScraperAccess("dev", "", "", "").isComplete)
        assertFalse(ScreenScraperAccess("", "secret", "", "").isComplete)
    }

    @Test
    fun `access with only half of the account is incomplete`() {
        assertTrue(ScreenScraperAccess("dev", "secret", "me", "pw").isComplete)
        assertFalse(ScreenScraperAccess("dev", "secret", "me", "").isComplete)
        assertFalse(ScreenScraperAccess("dev", "secret", "", "pw").isComplete)
    }

    @Test
    fun `lookup address carries the crc in upper case and the system id`() {
        val address = lookupAddress(access, "gba", 0xABCDEFL)
        assertEquals(
            "https://www.screenscraper.fr/api2/jeuInfos.php?devid=dev&devpassword=secret&softname=OmniRetro" +
                "&output=json&crc=00ABCDEF&systemeid=12&romtype=rom",
            address,
        )
    }

    @Test
    fun `lookup address adds the account when there is one and encodes values`() {
        val address = lookupAddress(ScreenScraperAccess("d&v", "p w", "me", "a=b"), "nes", 1)
        assertEquals(
            "https://www.screenscraper.fr/api2/jeuInfos.php?devid=d%26v&devpassword=p%20w&softname=OmniRetro" +
                "&output=json&crc=00000001&systemeid=3&romtype=rom&ssid=me&sspassword=a%3Db",
            address,
        )
    }

    @Test
    fun `lookup address is null for an unknown system or an incomplete access`() {
        assertNull(lookupAddress(access, "unknown", 1))
        assertNull(lookupAddress(ScreenScraperAccess("", "", "", ""), "gba", 1))
    }

    @Test
    fun `cover address prefers the world box then Europe then the United States`() {
        val world = media("box-2D", "wor", "https://x/wor.png")
        val europe = media("box-2D", "eu", "https://x/eu.png")
        val us = media("box-2D", "us", "https://x/us.png")
        val japan = media("box-2D", "jp", "https://x/jp.png")
        assertEquals("https://x/wor.png", parseCoverAddress(json(japan, us, europe, world)))
        assertEquals("https://x/eu.png", parseCoverAddress(json(japan, us, europe)))
        assertEquals("https://x/us.png", parseCoverAddress(json(japan, us)))
        assertEquals("https://x/jp.png", parseCoverAddress(json(japan)))
    }

    @Test
    fun `cover address ignores other media types`() {
        val screenshot = media("ss", "wor", "https://x/ss.png")
        val back = media("box-2D-back", "wor", "https://x/back.png")
        assertNull(parseCoverAddress(json(screenshot, back)))
        assertEquals("https://x/jp.png", parseCoverAddress(json(screenshot, media("box-2D", "jp", "https://x/jp.png"))))
    }

    @Test
    fun `cover address is null for garbled, empty or unexpected JSON`() {
        assertNull(parseCoverAddress(""))
        assertNull(parseCoverAddress("Erreur : jeu non trouvée"))
        assertNull(parseCoverAddress("{}"))
        assertNull(parseCoverAddress("""{"response":{"jeu":{}}}"""))
        assertNull(parseCoverAddress(json()))
    }

    @Test
    fun `a 200 with a box is found and without one is no cover`() {
        val body = json(media("box-2D", "eu", "https://x/eu.png"))
        assertEquals(ScreenScraperResult.Found("https://x/eu.png"), resultOfLookup(200) { body })
        assertEquals(ScreenScraperResult.NoCover, resultOfLookup(200) { json() })
    }

    @Test
    fun `a 404 is no cover`() {
        assertEquals(ScreenScraperResult.NoCover, resultOfLookup(404) { error("body must not be read") })
    }

    @Test
    fun `limits are over quota`() {
        assertEquals(ScreenScraperResult.OverQuota, resultOfLookup(429) { "" })
        assertEquals(ScreenScraperResult.OverQuota, resultOfLookup(430) { "" })
    }

    @Test
    fun `refusals of the developer pair or the software are refused`() {
        for (status in listOf(403, 426)) {
            assertEquals(status.toString(), ScreenScraperResult.Refused, resultOfLookup(status) { "" })
        }
    }

    @Test
    fun `other statuses and unreadable bodies are unreachable`() {
        assertEquals(ScreenScraperResult.Unreachable, resultOfLookup(500) { "" })
        assertEquals(ScreenScraperResult.Unreachable, resultOfLookup(200) { throw IOException("cut") })
    }

    @Test
    fun `a space in a cover address is escaped`() {
        assertEquals("https://x/a%20b", parseCoverAddress(json(media("box-2D", "wor", "https://x/a b"))))
    }

    @Test
    fun `only the start of a PNG, JPEG or WebP file is an image`() {
        assertTrue(isImage(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1)))
        assertTrue(isImage(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 1)))
        assertTrue(isImage("RIFF1234WEBPVP8".toByteArray()))
        assertFalse(isImage("NOMEDIA".toByteArray()))
        assertFalse(isImage(byteArrayOf()))
    }

    @Test
    fun `a 401 is a pause that can pass and a 403 or 426 is a refusal`() {
        assertEquals(ScreenScraperResult.Unreachable, resultOfLookup(401) { "" })
        assertEquals(ScreenScraperResult.Refused, resultOfLookup(403) { "" })
        assertEquals(ScreenScraperResult.Refused, resultOfLookup(426) { "" })
    }

    @Test
    fun `the printed access never shows a password`() {
        val printed = ScreenScraperAccess("dev", "secret", "me", "hidden").toString()
        assertFalse(printed.contains("secret"))
        assertFalse(printed.contains("hidden"))
    }

    @Test
    fun `an access is empty only when its four texts are`() {
        assertTrue(ScreenScraperAccess("", "", "", "").isEmpty)
        assertFalse(ScreenScraperAccess("d", "", "", "").isEmpty)
        assertFalse(ScreenScraperAccess("", "", "", "p").isEmpty)
    }

    @Test
    fun `an access is wanted only with covers on, ScreenScraper on and a complete access`() {
        assertEquals(access, wantedAccess(true, true, access))
        assertNull(wantedAccess(false, true, access))
        assertNull(wantedAccess(true, false, access))
        assertNull(wantedAccess(true, true, ScreenScraperAccess("dev", "", "", "")))
    }

    @Test
    fun `reading stops past 5 MiB and keeps exactly 5 MiB`() {
        val limit = 5 * 1024 * 1024
        assertEquals(limit, readCapped(java.io.ByteArrayInputStream(ByteArray(limit))).size)
        assertTrue(
            runCatching {
                readCapped(java.io.ByteArrayInputStream(ByteArray(limit + 1)))
            }.exceptionOrNull() is IOException,
        )
    }
}
