package dev.neolao.omniretro.sync

import dev.neolao.omniretro.save.isSaveName
import dev.neolao.omniretro.save.isStateName
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.HttpURLConnection
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val FILES_URL = "https://www.googleapis.com/drive/v3/files"
private const val UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
private const val ROOT_FOLDER = "OmniRetro"
private const val FOLDER_TYPE = "application/vnd.google-apps.folder"
private const val LIST_FIELDS = "nextPageToken,files(id,name,mimeType,md5Checksum,modifiedTime,parents)"
private const val JSON_TYPE = "application/json; charset=UTF-8"

/** One file or folder of the list of Drive. */
private class DriveItem(
    val id: String,
    val name: String,
    val parents: List<String>,
    /** Null for a folder. */
    val md5: String?,
    val modified: Long,
)

/**
 * The saves in the folder `OmniRetro/<system>/` of the player's Drive, of the given [systems]. One instance serves one
 * sync: it lists Drive once, and asks [accessToken] for a token on first use and again when Drive refuses it.
 */
class DriveSaves(
    private val http: Http,
    private val systems: Collection<String>,
    private val accessToken: () -> String,
) : RemoteSaves {
    private var token: String? = null
    private var rootId: String? = null
    private val systemIds = mutableMapOf<String, String>()

    override fun list(): List<RemoteFile> {
        val items = listItems()
        val folders = items.filter { it.md5 == null }
        // Two devices syncing for the first time together may each create a folder: both are read, the first is written to.
        val roots = folders.filter { it.name == ROOT_FOLDER }.sortedBy { it.id }
        val rootIds = roots.map { it.id }.toSet()
        rootId = roots.firstOrNull()?.id
        val systemOf = mutableMapOf<String, String>()
        for (folder in folders.sortedBy { it.id }) {
            if (folder.name in systems && folder.parents.any { it in rootIds }) {
                systemOf[folder.id] = folder.name
                if (folder.name !in systemIds) {
                    systemIds[folder.name] = folder.id
                }
            }
        }
        val newest = mutableMapOf<SavePath, RemoteFile>()
        for (item in items) {
            val system = item.parents.firstNotNullOfOrNull { systemOf[it] }
            if (system != null && item.md5 != null && isSyncedName(item.name)) {
                val file = RemoteFile(item.id, system, item.name, item.md5, item.modified)
                val path = SavePath(system, item.name)
                val other = newest[path]
                if (other == null || file.modified > other.modified) {
                    newest[path] = file
                }
            }
        }
        return newest.values.toList()
    }

    // Drive accepts any name, even a path: only a plain save or state name becomes a file here.
    private fun isSyncedName(name: String): Boolean =
        '/' !in name && '\\' !in name && (isSaveName(name) || isStateName(name))

    private fun listItems(): List<DriveItem> {
        val items = mutableListOf<DriveItem>()
        var page: String? = null
        do {
            var url = "$FILES_URL?q=${urlEncoded("trashed=false")}&pageSize=1000&fields=${urlEncoded(LIST_FIELDS)}"
            if (page != null) {
                url += "&pageToken=${urlEncoded(page)}"
            }
            val json = jsonOf(call(HttpRequest("GET", url)))
            page = readPage(json, items)
        } while (page != null)
        return items
    }

    /** Adds the files of [json] to [items]; the token of the next page, null after the last one. */
    private fun readPage(
        json: JSONObject,
        items: MutableList<DriveItem>,
    ): String? {
        try {
            val files = json.getJSONArray("files")
            for (index in 0 until files.length()) {
                val file = files.getJSONObject(index)
                val isFolder = file.getString("mimeType") == FOLDER_TYPE
                // A Google document moved into the folder has no checksum: it is no save.
                if (isFolder || file.has("md5Checksum")) {
                    items.add(itemOf(file, isFolder))
                }
            }
            if (json.has("nextPageToken")) {
                return json.getString("nextPageToken")
            }
            return null
        } catch (e: JSONException) {
            throw unreadable()
        } catch (e: ParseException) {
            throw unreadable()
        }
    }

    private fun itemOf(
        file: JSONObject,
        isFolder: Boolean,
    ): DriveItem {
        val parents = mutableListOf<String>()
        val listed = file.optJSONArray("parents")
        if (listed != null) {
            for (index in 0 until listed.length()) {
                parents.add(listed.getString(index))
            }
        }
        var md5: String? = null
        if (!isFolder) {
            md5 = file.getString("md5Checksum")
        }
        val modified = driveTimeFormat().parse(file.getString("modifiedTime"))!!.time
        return DriveItem(file.getString("id"), file.getString("name"), parents, md5, modified)
    }

    override fun download(file: RemoteFile): ByteArray =
        call(HttpRequest("GET", "$FILES_URL/${file.id}?alt=media")).body

    override fun upload(
        path: SavePath,
        bytes: ByteArray,
        modified: Long?,
        replaced: RemoteFile?,
    ) {
        val about = JSONObject()
        if (modified != null) {
            about.put("modifiedTime", driveTimeFormat().format(Date(modified)))
        }
        val headers = mutableMapOf("Content-Type" to JSON_TYPE)
        var url = UPLOAD_URL
        if (replaced == null) {
            about.put("name", path.name).put("parents", JSONArray(listOf(systemFolder(path.system))))
        } else {
            url += "/${replaced.id}"
            // HttpURLConnection refuses PATCH; Google reads the method from this header.
            headers["X-HTTP-Method-Override"] = "PATCH"
        }
        val opened = call(HttpRequest("POST", "$url?uploadType=resumable&fields=md5Checksum", headers, about.bytes()))
        val session = opened.location
        if (session == null) {
            throw DriveException(DriveProblem.DriveError, "Drive gave no upload address")
        }
        val sent = call(HttpRequest("PUT", session, body = bytes))
        if (jsonOf(sent).optString("md5Checksum") != md5Of(bytes)) {
            throw DriveException(DriveProblem.DriveError, "${path.name} was damaged on its way to Drive")
        }
    }

    private fun systemFolder(system: String): String {
        val known = systemIds[system]
        if (known != null) {
            return known
        }
        var root = rootId
        if (root == null) {
            root = createFolder(ROOT_FOLDER, null)
            rootId = root
        }
        val created = createFolder(system, root)
        systemIds[system] = created
        return created
    }

    private fun createFolder(
        name: String,
        parent: String?,
    ): String {
        val about = JSONObject().put("name", name).put("mimeType", FOLDER_TYPE)
        if (parent != null) {
            about.put("parents", JSONArray(listOf(parent)))
        }
        val headers = mapOf("Content-Type" to JSON_TYPE)
        val created = jsonOf(call(HttpRequest("POST", "$FILES_URL?fields=id", headers, about.bytes())))
        try {
            return created.getString("id")
        } catch (e: JSONException) {
            throw unreadable()
        }
    }

    /** Sends [request] with the access token, with a new one when Drive refuses it; throws on any answer but a success. */
    private fun call(request: HttpRequest): HttpResponse {
        var answer = http.send(authorized(request))
        if (answer.status == HttpURLConnection.HTTP_UNAUTHORIZED) {
            token = null
            answer = http.send(authorized(request))
        }
        if (answer.isSuccess) {
            return answer
        }
        if (answer.status == HttpURLConnection.HTTP_UNAUTHORIZED) {
            throw DriveException(DriveProblem.AccessLost, "Drive refuses the access token")
        }
        if (answer.status == HttpURLConnection.HTTP_FORBIDDEN && "storageQuotaExceeded" in answer.text()) {
            throw DriveException(DriveProblem.StorageFull, "The Drive of the player is full")
        }
        throw DriveException(DriveProblem.DriveError, "Drive answered ${answer.status}")
    }

    private fun authorized(request: HttpRequest): HttpRequest {
        var current = token
        if (current == null) {
            current = accessToken()
            token = current
        }
        val headers = request.headers + ("Authorization" to "Bearer $current")
        return HttpRequest(request.method, request.url, headers, request.body)
    }
}

private fun unreadable() = DriveException(DriveProblem.DriveError, "Drive gave an unreadable answer")

private fun jsonOf(answer: HttpResponse): JSONObject {
    try {
        return JSONObject(answer.text())
    } catch (e: JSONException) {
        throw unreadable()
    }
}

private fun JSONObject.bytes() = toString().toByteArray()

/** The time format of Drive, always UTC with milliseconds. */
private fun driveTimeFormat(): SimpleDateFormat {
    val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT)
    format.timeZone = TimeZone.getTimeZone("UTC")
    return format
}
