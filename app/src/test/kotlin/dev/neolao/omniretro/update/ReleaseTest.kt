package dev.neolao.omniretro.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class ReleaseTest {
    private fun json(
        tag: String = "v0.3.0",
        body: String = "\"Fixes\"",
        draft: Boolean = false,
        prerelease: Boolean = false,
        assets: String = asset("OmniRetro-v0.3.0.apk"),
    ) = """{"tag_name":"$tag","body":$body,"draft":$draft,"prerelease":$prerelease,"assets":[$assets]}"""

    private fun asset(
        name: String,
        url: String = "https://github.com/neolao/OmniRetro/releases/download/v0.3.0/$name",
        size: Long = 12345,
    ) = """{"name":"$name","browser_download_url":"$url","size":$size}"""

    @Test
    fun `reads the latest release of GitHub`() {
        val release = parseLatestRelease(json(), DeviceAbi.With64Bit)
        assertEquals(
            Release(
                Version(0, 3, 0),
                "Fixes",
                "https://github.com/neolao/OmniRetro/releases/download/v0.3.0/OmniRetro-v0.3.0.apk",
                12345,
            ),
            release,
        )
    }

    @Test
    fun `picks the apk among other assets`() {
        val assets = asset("notes.txt") + "," + asset("OmniRetro-v0.3.0.apk", size = 777)
        assertEquals(777L, parseLatestRelease(json(assets = assets), DeviceAbi.With64Bit)?.apkSize)
    }

    @Test
    fun `reads a null body as empty notes`() {
        assertEquals("", parseLatestRelease(json(body = "null"), DeviceAbi.With64Bit)?.notes)
    }

    @Test
    fun `reads an absent body as empty notes`() {
        val text = """{"tag_name":"v0.3.0","draft":false,"prerelease":false,"assets":[${asset(
            "OmniRetro-v0.3.0.apk",
        )}]}"""
        assertEquals("", parseLatestRelease(text, DeviceAbi.With64Bit)?.notes)
    }

    @Test
    fun `removes heading markers and surrounding blank lines from notes`() {
        val body = "\"\\n## What's new\\n- Faster\\n### Fixes\\n#tag stays\\n\\n\""
        assertEquals(
            "What's new\n- Faster\nFixes\n#tag stays",
            parseLatestRelease(json(body = body), DeviceAbi.With64Bit)?.notes,
        )
    }

    @Test
    fun `rejects a pre-release`() {
        assertNull(parseLatestRelease(json(prerelease = true), DeviceAbi.With64Bit))
    }

    @Test
    fun `rejects a draft`() {
        assertNull(parseLatestRelease(json(draft = true), DeviceAbi.With64Bit))
    }

    @Test
    fun `rejects a tag that is not a final version`() {
        val text = json(tag = "v0.3.0-rc.1", assets = asset("OmniRetro-v0.3.0-rc.1.apk"))
        assertNull(parseLatestRelease(text, DeviceAbi.With64Bit))
    }

    @Test
    fun `rejects a release without assets`() {
        assertNull(parseLatestRelease(json(assets = ""), DeviceAbi.With64Bit))
    }

    @Test
    fun `rejects an apk named for another tag`() {
        assertNull(parseLatestRelease(json(assets = asset("OmniRetro-v0.2.0.apk")), DeviceAbi.With64Bit))
    }

    @Test
    fun `rejects a download url that is not https`() {
        val assets = asset("OmniRetro-v0.3.0.apk", url = "http://example.org/OmniRetro-v0.3.0.apk")
        assertNull(parseLatestRelease(json(assets = assets), DeviceAbi.With64Bit))
    }

    @Test
    fun `rejects an empty or negative size`() {
        assertNull(parseLatestRelease(json(assets = asset("OmniRetro-v0.3.0.apk", size = 0)), DeviceAbi.With64Bit))
        assertNull(parseLatestRelease(json(assets = asset("OmniRetro-v0.3.0.apk", size = -5)), DeviceAbi.With64Bit))
    }

    @Test
    fun `rejects text that is not a release`() {
        assertNull(parseLatestRelease("not json", DeviceAbi.With64Bit))
        assertNull(parseLatestRelease("", DeviceAbi.With64Bit))
        assertNull(parseLatestRelease("""{"message":"Not Found"}""", DeviceAbi.With64Bit))
        assertNull(parseLatestRelease("""{"tag_name":3,"assets":"x"}""", DeviceAbi.With64Bit))
    }

    @Test
    fun `decodes what encode wrote`() {
        val release = Release(Version(1, 2, 3), "Line one\nLine \"two\"", "https://example.org/a.apk", 99)
        assertEquals(release, decodeRelease(encode(release)))
    }

    @Test
    fun `decodes nothing from null or garbage`() {
        assertNull(decodeRelease(null))
        assertNull(decodeRelease("garbage"))
        assertNull(decodeRelease("{}"))
        assertNull(decodeRelease("""{"version":"x","notes":"","apkUrl":"https://a","apkSize":1}"""))
    }

    @Test
    fun `decodes nothing when the url is not https or the size is not positive`() {
        val http = """{"version":"1.2.3","notes":"","apkUrl":"http://a/b.apk","apkSize":5}"""
        val empty = """{"version":"1.2.3","notes":"","apkUrl":"https://a/b.apk","apkSize":0}"""
        val ok = """{"version":"1.2.3","notes":"","apkUrl":"https://a/b.apk","apkSize":5}"""
        assertNull(decodeRelease(http))
        assertNull(decodeRelease(empty))
        assertEquals(5L, decodeRelease(ok)?.apkSize)
    }

    private val bothApks =
        asset("OmniRetro-v0.3.0.apk", url = "https://example.com/64.apk", size = 100) + "," +
            asset("OmniRetro-v0.3.0-32bit.apk", url = "https://example.com/32.apk", size = 60)

    @Test
    fun `a device without a 64-bit ABI gets the 32-bit apk`() {
        val release = parseLatestRelease(json(assets = bothApks), DeviceAbi.Only32Bit)
        assertEquals("https://example.com/32.apk", release?.apkUrl)
        assertEquals(60L, release?.apkSize)
    }

    @Test
    fun `a device with a 64-bit ABI gets the plain apk whatever the asset order`() {
        val reversed =
            bothApks
                .replace("},{", "}|{")
                .split("|")
                .reversed()
                .joinToString(",")
        for (assets in listOf(bothApks, reversed)) {
            val release = parseLatestRelease(json(assets = assets), DeviceAbi.With64Bit)
            assertEquals("https://example.com/64.apk", release?.apkUrl)
            assertEquals(100L, release?.apkSize)
        }
    }

    @Test
    fun `the release workflow publishes the apk each device looks for`() {
        // The tests run in the app module directory.
        val workflow = File("../.github/workflows/build-apk.yml").readText()
        val published =
            Regex("""^ +apk(?:32)?="[$]RUNNER_TEMP/(.+)"$""", RegexOption.MULTILINE)
                .findAll(workflow)
                .map { it.groupValues[1].replace("\$TAG", "v0.3.0") }
                .toList()
        assertEquals(2, published.size)
        val assets = published.joinToString(",") { asset(it, url = "https://example.com/$it") }
        assertEquals(
            "https://example.com/OmniRetro-v0.3.0.apk",
            parseLatestRelease(json(assets = assets), DeviceAbi.With64Bit)?.apkUrl,
        )
        assertEquals(
            "https://example.com/OmniRetro-v0.3.0-32bit.apk",
            parseLatestRelease(json(assets = assets), DeviceAbi.Only32Bit)?.apkUrl,
        )
    }

    @Test
    fun `a 32-bit device is offered nothing when the 32-bit apk is missing`() {
        assertNull(parseLatestRelease(json(), DeviceAbi.Only32Bit))
    }

    @Test
    fun `a 64-bit device is offered nothing when only the 32-bit apk exists`() {
        val assets = asset("OmniRetro-v0.3.0-32bit.apk")
        assertNull(parseLatestRelease(json(assets = assets), DeviceAbi.With64Bit))
    }
}
