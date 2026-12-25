package dev.neolao.omniretro.cover

import dev.neolao.omniretro.rom.KNOWN_SYSTEMS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ScreenScraperTest {
    private val noAccount = ScreenScraperAccount("", "")
    private val developer = ScreenScraperDeveloper("dev", "secret")
    private val access = ScreenScraperAccess(developer, noAccount)

    private fun json(vararg medias: String) = """{"response":{"jeu":{"medias":[${medias.joinToString(",")}]}}}"""

    private fun coverAddressIn(json: String): String? {
        val result = resultOfLookup(200) { json }
        if (result is ScreenScraperResult.Found) {
            return result.coverAddress
        }
        assertEquals(ScreenScraperResult.NoCover, result)
        return null
    }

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
    fun `the developer access of the build is read back whatever its characters`() {
        // Base64 of "omni" and of "p'a\s@&é".
        assertEquals(ScreenScraperDeveloper("omni", "p'a\\s@&é"), developerOfBuild("b21uaQ==", "cCdhXHNAJsOp"))
    }

    @Test
    fun `a build without the whole developer access has none`() {
        assertNull(developerOfBuild("", ""))
        assertNull(developerOfBuild("b21uaQ==", ""))
        assertNull(developerOfBuild("", "b21uaQ=="))
    }

    @Test
    fun `an account is whole or absent, not half typed`() {
        assertTrue(ScreenScraperAccount("me", "pw").isWholeOrAbsent)
        assertTrue(noAccount.isWholeOrAbsent)
        assertFalse(ScreenScraperAccount("me", "").isWholeOrAbsent)
        assertFalse(ScreenScraperAccount("", "pw").isWholeOrAbsent)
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
        val address =
            lookupAddress(
                ScreenScraperAccess(ScreenScraperDeveloper("d&v", "p w"), ScreenScraperAccount("me", "a=b")),
                "nes",
                1,
            )
        assertEquals(
            "https://www.screenscraper.fr/api2/jeuInfos.php?devid=d%26v&devpassword=p%20w&softname=OmniRetro" +
                "&output=json&crc=00000001&systemeid=3&romtype=rom&ssid=me&sspassword=a%3Db",
            address,
        )
    }

    @Test
    fun `lookup address is null for an unknown system`() {
        assertNull(lookupAddress(access, "unknown", 1))
    }

    @Test
    fun `cover address prefers the world box then Europe then the United States`() {
        val world = media("box-2D", "wor", "https://x/wor.png")
        val europe = media("box-2D", "eu", "https://x/eu.png")
        val us = media("box-2D", "us", "https://x/us.png")
        val japan = media("box-2D", "jp", "https://x/jp.png")
        assertEquals("https://x/wor.png", coverAddressIn(json(japan, us, europe, world)))
        assertEquals("https://x/eu.png", coverAddressIn(json(japan, us, europe)))
        assertEquals("https://x/us.png", coverAddressIn(json(japan, us)))
        assertEquals("https://x/jp.png", coverAddressIn(json(japan)))
    }

    @Test
    fun `cover address ignores other media types`() {
        val screenshot = media("ss", "wor", "https://x/ss.png")
        val back = media("box-2D-back", "wor", "https://x/back.png")
        assertNull(coverAddressIn(json(screenshot, back)))
        assertEquals("https://x/jp.png", coverAddressIn(json(screenshot, media("box-2D", "jp", "https://x/jp.png"))))
    }

    @Test
    fun `a 200 with a box is found and without one is no cover`() {
        val body = json(media("box-2D", "eu", "https://x/eu.png"))
        assertEquals(ScreenScraperResult.Found("https://x/eu.png"), resultOfLookup(200) { body })
        assertEquals(ScreenScraperResult.NoCover, resultOfLookup(200) { json() })
    }

    @Test
    fun `a 200 that is not the expected JSON is no answer, not no cover`() {
        assertEquals(ScreenScraperResult.NoAnswer, resultOfLookup(200) { "" })
        assertEquals(ScreenScraperResult.NoAnswer, resultOfLookup(200) { "<html>Maintenance</html>" })
        assertEquals(ScreenScraperResult.NoAnswer, resultOfLookup(200) { "{}" })
        assertEquals(ScreenScraperResult.NoAnswer, resultOfLookup(200) { """{"response":{}}""" })
        assertEquals(ScreenScraperResult.NoAnswer, resultOfLookup(200) { """{"response":{"jeu":[]}}""" })
    }

    @Test
    fun `a 200 with a game but no medias or no front cover is no cover`() {
        assertEquals(ScreenScraperResult.NoCover, resultOfLookup(200) { """{"response":{"jeu":{}}}""" })
        val back = media("box-2D-back", "wor", "https://x/back.png")
        assertEquals(ScreenScraperResult.NoCover, resultOfLookup(200) { json(back) })
    }

    @Test
    fun `a 404 is no cover`() {
        assertEquals(ScreenScraperResult.NoCover, resultOfLookup(404) { error("body must not be read") })
    }

    @Test
    fun `429 is too fast`() {
        assertEquals(ScreenScraperResult.TooFast, resultOfLookup(429) { "" })
    }

    @Test
    fun `430 and 431 are the daily limit`() {
        assertEquals(ScreenScraperResult.DailyLimit, resultOfLookup(430) { "" })
        assertEquals(ScreenScraperResult.DailyLimit, resultOfLookup(431) { "" })
    }

    @Test
    fun `refusals of the developer pair or the software are refused`() {
        for (status in listOf(403, 426)) {
            assertEquals(status.toString(), ScreenScraperResult.Refused, resultOfLookup(status) { "" })
        }
    }

    @Test
    fun `other statuses are no answer`() {
        for (status in listOf(400, 500, 503)) {
            assertEquals(status.toString(), ScreenScraperResult.NoAnswer, resultOfLookup(status) { "" })
        }
    }

    @Test
    fun `a read timeout is no answer and another network failure is unreachable`() {
        assertEquals(ScreenScraperResult.NoAnswer, resultOfLookup(200) { throw SocketTimeoutException("slow") })
        assertEquals(ScreenScraperResult.Unreachable, resultOfLookup(200) { throw IOException("cut") })
        assertEquals(ScreenScraperResult.NoAnswer, resultOfReadFailure(SocketTimeoutException("Read timed out")))
        assertEquals(ScreenScraperResult.Unreachable, resultOfReadFailure(UnknownHostException("host")))
    }

    @Test
    fun `a closed API is unreachable`() {
        assertEquals(ScreenScraperResult.Unreachable, resultOfLookup(423) { "" })
    }

    @Test
    fun `a space in a cover address is escaped`() {
        assertEquals("https://x/a%20b", coverAddressIn(json(media("box-2D", "wor", "https://x/a b"))))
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
        val printed = ScreenScraperAccess(developer, ScreenScraperAccount("me", "hidden")).toString()
        assertFalse(printed.contains("secret"))
        assertFalse(printed.contains("hidden"))
    }

    @Test
    fun `an access is wanted only with covers on, ScreenScraper on and a developer access in the build`() {
        val account = ScreenScraperAccount("me", "pw")
        assertEquals(ScreenScraperAccess(developer, account), wantedAccess(true, true, developer, account))
        assertEquals(access, wantedAccess(true, true, developer, noAccount))
        assertNull(wantedAccess(false, true, developer, account))
        assertNull(wantedAccess(true, false, developer, account))
        assertNull(wantedAccess(true, true, null, account))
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

    private val imageBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1)

    @Test
    fun `a 200 with image bytes is the image`() {
        val result = resultOfImage(200) { imageBytes }
        assertTrue(result is ImageResult.Image)
        assertEquals(imageBytes.toList(), (result as ImageResult.Image).bytes.toList())
    }

    @Test
    fun `a 404 or a 200 that is not an image is no image`() {
        assertEquals(ImageResult.NoImage, resultOfImage(404) { error("body must not be read") })
        assertEquals(ImageResult.NoImage, resultOfImage(200) { "Image non trouvée".toByteArray() })
        assertEquals(ImageResult.NoImage, resultOfImage(200) { byteArrayOf() })
    }

    @Test
    fun `an image answer of 429 is too fast and of 430 or 431 the daily limit`() {
        assertEquals(ImageResult.TooFast, resultOfImage(429) { error("body must not be read") })
        assertEquals(ImageResult.DailyLimit, resultOfImage(430) { error("body must not be read") })
        assertEquals(ImageResult.DailyLimit, resultOfImage(431) { error("body must not be read") })
    }

    @Test
    fun `other image statuses and a failed read are a failure`() {
        for (status in listOf(301, 401, 403, 500, 503)) {
            assertEquals(
                status.toString(),
                ImageResult.Failed,
                resultOfImage(status) { error("body must not be read") },
            )
        }
        assertEquals(ImageResult.Failed, resultOfImage(200) { throw IOException("too large") })
    }

    private fun searchJson(vararg games: String) = """{"response":{"jeux":[${games.joinToString(",")}]}}"""

    private fun name(
        region: String,
        text: String,
    ) = """{"region":"$region","text":"$text"}"""

    private fun game(
        names: List<String>,
        medias: List<String>,
        console: String = "Game Boy Advance",
    ) = """{"noms":[${names.joinToString(
        ",",
    )}],"systeme":{"id":12,"text":"$console"},"medias":[${medias.joinToString(",")}]}"""

    private fun gamesIn(json: String): List<FoundGame> {
        val result = resultOfSearch(200) { json }
        assertTrue(result.toString(), result is SearchResult.Games)
        return (result as SearchResult.Games).games
    }

    @Test
    fun `search address carries the text, the system id and the account, encoded`() {
        val address =
            searchAddress(
                ScreenScraperAccess(ScreenScraperDeveloper("dev", "secret"), ScreenScraperAccount("me", "a=b")),
                "gba",
                "Pokémon & Co",
            )
        assertEquals(
            "https://www.screenscraper.fr/api2/jeuRecherche.php?devid=dev&devpassword=secret&softname=OmniRetro" +
                "&output=json&recherche=Pok%C3%A9mon%20%26%20Co&systemeid=12&ssid=me&sspassword=a%3Db",
            address,
        )
    }

    @Test
    fun `search address leaves out the system id of a system that has none`() {
        assertEquals(
            "https://www.screenscraper.fr/api2/jeuRecherche.php?devid=dev&devpassword=secret&softname=OmniRetro" +
                "&output=json&recherche=pacman",
            searchAddress(access, "arcade", "pacman"),
        )
    }

    @Test
    fun `search finds each game with its name, console and front cover`() {
        val body =
            searchJson(
                game(listOf(name("us", "Metroid Fusion")), listOf(media("box-2D", "us", "https://x/a b.png"))),
                game(listOf(name("eu", "Metroid")), listOf(media("box-2D", "eu", "https://x/b.png")), "NES"),
            )
        assertEquals(
            listOf(
                FoundGame("Metroid Fusion", "Game Boy Advance", "https://x/a%20b.png"),
                FoundGame("Metroid", "NES", "https://x/b.png"),
            ),
            gamesIn(body),
        )
    }

    @Test
    fun `search names a game from the world, Europe, United States, ScreenScraper then any region`() {
        val cover = listOf(media("box-2D", "wor", "https://x/a.png"))
        val names =
            listOf(
                name("jp", "Japan"),
                name("ss", "Own"),
                name("us", "States"),
                name("eu", "Europe"),
                name("wor", "World"),
            )
        assertEquals("World", gamesIn(searchJson(game(names, cover))).single().name)
        assertEquals("Europe", gamesIn(searchJson(game(names.dropLast(1), cover))).single().name)
        assertEquals("States", gamesIn(searchJson(game(names.dropLast(2), cover))).single().name)
        assertEquals("Own", gamesIn(searchJson(game(names.dropLast(3), cover))).single().name)
        assertEquals("Japan", gamesIn(searchJson(game(names.take(1), cover))).single().name)
    }

    @Test
    fun `search skips a game with no name, no front cover or nothing at all`() {
        val cover = listOf(media("box-2D", "wor", "https://x/a.png"))
        val body =
            searchJson(
                game(emptyList(), cover),
                game(listOf(name("us", "")), cover),
                game(listOf(name("us", "No cover")), listOf(media("ss", "us", "https://x/ss.png"))),
                "{}",
                "5",
                game(listOf(name("us", "Kept")), cover),
            )
        assertEquals(listOf("Kept"), gamesIn(body).map { it.name })
    }

    @Test
    fun `search finds nothing when the games are missing, empty or all unusable`() {
        assertEquals(emptyList<FoundGame>(), gamesIn("""{"response":{}}"""))
        assertEquals(emptyList<FoundGame>(), gamesIn("""{"response":{"jeux":[]}}"""))
        assertEquals(emptyList<FoundGame>(), gamesIn(searchJson("{}", "{}")))
        assertEquals(SearchResult.Games(emptyList()), resultOfSearch(404) { error("body must not be read") })
    }

    @Test
    fun `search shows an empty console when the service gives none`() {
        val body =
            searchJson("""{"noms":[${name("us", "Solo")}],"medias":[${media("box-2D", "us", "https://x/a.png")}]}""")
        assertEquals(FoundGame("Solo", "", "https://x/a.png"), gamesIn(body).single())
    }

    @Test
    fun `search answers that are not the expected JSON are a problem`() {
        for (text in listOf("", "<html>Maintenance</html>", "{}", "[]")) {
            assertEquals(text, SearchResult.Problem(FetchProblem.Unreachable), resultOfSearch(200) { text })
        }
    }

    @Test
    fun `search statuses are the problems of a lookup`() {
        val unread = { error("body must not be read") }
        assertEquals(SearchResult.Problem(FetchProblem.TooFast), resultOfSearch(429, unread))
        assertEquals(SearchResult.Problem(FetchProblem.DailyLimit), resultOfSearch(430, unread))
        assertEquals(SearchResult.Problem(FetchProblem.DailyLimit), resultOfSearch(431, unread))
        assertEquals(SearchResult.Problem(FetchProblem.Refused), resultOfSearch(403, unread))
        assertEquals(SearchResult.Problem(FetchProblem.Refused), resultOfSearch(426, unread))
        assertEquals(SearchResult.Problem(FetchProblem.Unreachable), resultOfSearch(401, unread))
        assertEquals(SearchResult.Problem(FetchProblem.Unreachable), resultOfSearch(423, unread))
        assertEquals(SearchResult.Problem(FetchProblem.Unreachable), resultOfSearch(500, unread))
    }

    @Test
    fun `a search read that fails is a problem whatever its kind`() {
        assertEquals(
            SearchResult.Problem(FetchProblem.Unreachable),
            resultOfSearch(200) { throw SocketTimeoutException("slow") },
        )
        assertEquals(
            SearchResult.Problem(FetchProblem.Unreachable),
            resultOfSearch(200) { throw UnknownHostException("offline") },
        )
    }

    @Test
    fun `search keeps at most 30 games of an answer`() {
        val cover = listOf(media("box-2D", "wor", "https://x/a.png"))
        val body = searchJson(*Array(31) { game(listOf(name("wor", "Game $it")), cover) })
        assertEquals((0 until 30).map { "Game $it" }, gamesIn(body).map { it.name })
    }
}
