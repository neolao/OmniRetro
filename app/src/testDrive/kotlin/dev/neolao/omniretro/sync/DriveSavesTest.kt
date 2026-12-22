package dev.neolao.omniretro.sync

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FOLDER = "application/vnd.google-apps.folder"
private const val TIME = "2026-12-22T10:11:12.345Z"
private const val TIME_MS = 1_797_934_272_345L

/** A small Drive: what the client sends is read the way the documentation of Drive describes it. */
private class FakeDrive : Http {
    class Item(
        val id: String,
        val name: String,
        val type: String,
        val parents: List<String>,
        var content: ByteArray = ByteArray(0),
        var time: String = TIME,
    )

    val items = mutableListOf<Item>()
    val requests = mutableListOf<String>()
    var validToken = "good"
    var pageSize = 1000
    var refusal: HttpResponse? = null
    var noLocation = false
    var wrongChecksum = false
    private var pending: Item? = null
    private var lastId = 0

    fun add(
        name: String,
        type: String = "application/octet-stream",
        parent: String? = null,
        content: String = "",
        time: String = TIME,
    ): Item {
        val item = Item("id${++lastId}", name, type, listOfNotNull(parent), content.toByteArray(), time)
        items.add(item)
        return item
    }

    private fun json(value: JSONObject) = HttpResponse(200, value.toString().toByteArray())

    override fun send(request: HttpRequest): HttpResponse {
        requests.add("${request.method} ${request.url.substringBefore('?')}")
        if (request.headers["Authorization"] != "Bearer $validToken") {
            return HttpResponse(401)
        }
        refusal?.let { return it }
        val path = request.url.substringBefore('?').removePrefix("https://www.googleapis.com")
        val id = path.substringAfterLast('/')
        val about = request.body?.decodeToString().orEmpty()
        return when {
            request.method == "PUT" -> finishUpload(request.body!!)
            path.startsWith("/upload/") && request.headers["X-HTTP-Method-Override"] == "PATCH" ->
                startUpload(items.first { it.id == id }, JSONObject(about))
            path.startsWith("/upload/") -> startUpload(created(JSONObject(about)), JSONObject(about))
            request.method == "POST" -> json(JSONObject().put("id", created(JSONObject(about)).id))
            "alt=media" in request.url -> HttpResponse(200, items.first { it.id == id }.content)
            else -> list(request.url)
        }
    }

    private fun created(about: JSONObject): Item {
        val type = about.optString("mimeType", "application/octet-stream")
        val parent = about.optJSONArray("parents")?.getString(0)
        return add(about.getString("name"), type, parent)
    }

    private fun startUpload(
        item: Item,
        about: JSONObject,
    ): HttpResponse {
        item.time = about.optString("modifiedTime", TIME)
        pending = item
        if (noLocation) {
            return HttpResponse(200)
        }
        return HttpResponse(200, location = "https://www.googleapis.com/session")
    }

    private fun finishUpload(bytes: ByteArray): HttpResponse {
        pending!!.content = bytes
        if (wrongChecksum) {
            return json(JSONObject().put("md5Checksum", "0000"))
        }
        return json(JSONObject().put("md5Checksum", md5Of(bytes)))
    }

    private fun list(url: String): HttpResponse {
        val from =
            Regex("pageToken=(\\d+)")
                .find(url)
                ?.groupValues
                ?.get(1)
                ?.toInt() ?: 0
        val files = JSONArray()
        for (item in items.drop(from).take(pageSize)) {
            val file = JSONObject().put("id", item.id).put("name", item.name).put("mimeType", item.type)
            file.put("modifiedTime", item.time).put("parents", JSONArray(item.parents))
            if (!item.type.startsWith("application/vnd.google-apps")) {
                file.put("md5Checksum", md5Of(item.content))
            }
            files.put(file)
        }
        val answer = JSONObject().put("files", files)
        if (from + pageSize < items.size) {
            answer.put("nextPageToken", "${from + pageSize}")
        }
        return json(answer)
    }
}

class DriveSavesTest {
    private val drive = FakeDrive()
    private var tokensAsked = 0

    private fun saves(token: () -> String = { "good" }) =
        DriveSaves(drive, listOf("gba", "snes")) {
            tokensAsked++
            token()
        }

    private fun gbaFolder(): String {
        val root = drive.add("OmniRetro", FOLDER)
        return drive.add("gba", FOLDER, root.id).id
    }

    private fun problemOf(block: () -> Unit) = assertThrows(DriveException::class.java) { block() }.problem

    @Test
    fun `a sent save is listed and fetched back with its time, by another sync`() {
        val first = saves()
        first.list()
        first.upload(SavePath("gba", "Zelda.srm"), "z".toByteArray(), TIME_MS, null)

        val file = saves().list().single()

        assertEquals(listOf("gba", "Zelda.srm", md5Of("z".toByteArray())), listOf(file.system, file.name, file.md5))
        assertEquals(TIME_MS, file.modified)
        assertArrayEquals("z".toByteArray(), saves().download(file))
    }

    @Test
    fun `creates each folder once and asks for one access token per sync`() {
        val sync = saves()
        sync.list()
        sync.upload(SavePath("gba", "A.srm"), byteArrayOf(1), TIME_MS, null)
        sync.upload(SavePath("gba", "B.srm"), byteArrayOf(2), TIME_MS, null)
        sync.upload(SavePath("snes", "C.srm"), byteArrayOf(3), TIME_MS, null)

        assertEquals(listOf("OmniRetro", "gba", "snes"), drive.items.filter { it.type == FOLDER }.map { it.name })
        assertEquals(1, tokensAsked)
    }

    @Test
    fun `a newer save replaces the file instead of adding one`() {
        val old = drive.add("Zelda.srm", parent = gbaFolder(), content = "old")
        val sync = saves()

        sync.upload(SavePath("gba", "Zelda.srm"), "new".toByteArray(), TIME_MS, sync.list().single())

        assertEquals("new", old.content.decodeToString())
        assertEquals(1, drive.items.count { it.name == "Zelda.srm" })
    }

    @Test
    fun `reads every page of the list`() {
        drive.pageSize = 2
        val folder = gbaFolder()
        for (name in listOf("A.srm", "B.srm", "C.srm")) {
            drive.add(name, parent = folder, content = name)
        }

        assertEquals(setOf("A.srm", "B.srm", "C.srm"), saves().list().map { it.name }.toSet())
    }

    @Test
    fun `lists only saves and states of known systems, in the folder of the app`() {
        val folder = gbaFolder()
        drive.add("Zelda.slot1.omstate", parent = folder)
        drive.add("../Evil.srm", parent = folder)
        drive.add("notes.txt", parent = folder)
        drive.add("Notes.srm", "application/vnd.google-apps.document", folder)
        drive.add("Loose.srm")
        val unknown = drive.add("unknown", FOLDER, drive.items.first().id)
        drive.add("Game.srm", parent = unknown.id)

        assertEquals(listOf("Zelda.slot1.omstate"), saves().list().map { it.name })
    }

    @Test
    fun `takes the most recent of two files of the same name`() {
        val folder = gbaFolder()
        drive.add("Zelda.srm", parent = folder, content = "new", time = "2026-12-22T10:00:00.000Z")
        drive.add("Zelda.srm", parent = folder, content = "old", time = "2026-12-21T10:00:00.000Z")

        assertEquals(md5Of("new".toByteArray()), saves().list().single().md5)
    }

    @Test
    fun `asks for a new token when Drive refuses the current one`() {
        val tokens = mutableListOf("old", "good")
        assertTrue(saves { tokens.removeAt(0) }.list().isEmpty())
    }

    @Test
    fun `says that the access is lost when every token is refused`() {
        assertEquals(DriveProblem.AccessLost, problemOf { saves { "bad" }.list() })
        assertEquals(2, tokensAsked)
    }

    @Test
    fun `refuses an upload Drive gave no address for, or whose checksum is wrong`() {
        val sync = saves()
        sync.list()
        drive.noLocation = true
        assertEquals(
            DriveProblem.DriveError,
            problemOf {
                sync.upload(SavePath("gba", "A.srm"), byteArrayOf(1), TIME_MS, null)
            },
        )
        drive.noLocation = false
        drive.wrongChecksum = true
        assertEquals(
            DriveProblem.DriveError,
            problemOf {
                sync.upload(SavePath("gba", "A.srm"), byteArrayOf(1), TIME_MS, null)
            },
        )
    }

    @Test
    fun `tells a full Drive from another refusal`() {
        drive.refusal = HttpResponse(403, """{"error":{"errors":[{"reason":"storageQuotaExceeded"}]}}""".toByteArray())
        assertEquals(DriveProblem.StorageFull, problemOf { saves().list() })
        drive.refusal = HttpResponse(500)
        assertEquals(DriveProblem.DriveError, problemOf { saves().list() })
        drive.refusal = HttpResponse(200, "<html>".toByteArray())
        assertEquals(DriveProblem.DriveError, problemOf { saves().list() })
    }
}
