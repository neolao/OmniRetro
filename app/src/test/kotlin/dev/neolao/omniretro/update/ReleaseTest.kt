package dev.neolao.omniretro.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
        val release = parseLatestRelease(json())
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
        assertEquals(777L, parseLatestRelease(json(assets = assets))?.apkSize)
    }

    @Test
    fun `reads a null body as empty notes`() {
        assertEquals("", parseLatestRelease(json(body = "null"))?.notes)
    }

    @Test
    fun `reads an absent body as empty notes`() {
        val text = """{"tag_name":"v0.3.0","draft":false,"prerelease":false,"assets":[${asset(
            "OmniRetro-v0.3.0.apk",
        )}]}"""
        assertEquals("", parseLatestRelease(text)?.notes)
    }

    @Test
    fun `removes heading markers and surrounding blank lines from notes`() {
        val body = "\"\\n## What's new\\n- Faster\\n### Fixes\\n#tag stays\\n\\n\""
        assertEquals("What's new\n- Faster\nFixes\n#tag stays", parseLatestRelease(json(body = body))?.notes)
    }

    @Test
    fun `rejects a pre-release`() {
        assertNull(parseLatestRelease(json(prerelease = true)))
    }

    @Test
    fun `rejects a draft`() {
        assertNull(parseLatestRelease(json(draft = true)))
    }

    @Test
    fun `rejects a tag that is not a final version`() {
        val text = json(tag = "v0.3.0-rc.1", assets = asset("OmniRetro-v0.3.0-rc.1.apk"))
        assertNull(parseLatestRelease(text))
    }

    @Test
    fun `rejects a release without assets`() {
        assertNull(parseLatestRelease(json(assets = "")))
    }

    @Test
    fun `rejects an apk named for another tag`() {
        assertNull(parseLatestRelease(json(assets = asset("OmniRetro-v0.2.0.apk"))))
    }

    @Test
    fun `rejects a download url that is not https`() {
        val assets = asset("OmniRetro-v0.3.0.apk", url = "http://example.org/OmniRetro-v0.3.0.apk")
        assertNull(parseLatestRelease(json(assets = assets)))
    }

    @Test
    fun `rejects an empty or negative size`() {
        assertNull(parseLatestRelease(json(assets = asset("OmniRetro-v0.3.0.apk", size = 0))))
        assertNull(parseLatestRelease(json(assets = asset("OmniRetro-v0.3.0.apk", size = -5))))
    }

    @Test
    fun `rejects text that is not a release`() {
        assertNull(parseLatestRelease("not json"))
        assertNull(parseLatestRelease(""))
        assertNull(parseLatestRelease("""{"message":"Not Found"}"""))
        assertNull(parseLatestRelease("""{"tag_name":3,"assets":"x"}"""))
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
}
