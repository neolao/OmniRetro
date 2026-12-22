package dev.neolao.omniretro.sync

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val TIMEOUT_MS = 15_000

class HttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val body: ByteArray? = null,
)

class HttpResponse(
    val status: Int,
    val body: ByteArray = ByteArray(0),
    val location: String? = null,
) {
    val isSuccess get() = status in 200..299

    fun text() = body.decodeToString()
}

/** Sends one request, blocking; throws a [DriveException] when no answer comes, whatever its status otherwise. */
fun interface Http {
    fun send(request: HttpRequest): HttpResponse
}

class NetworkHttp : Http {
    override fun send(request: HttpRequest): HttpResponse {
        try {
            return exchange(request)
        } catch (e: IOException) {
            throw DriveException(DriveProblem.NoNetwork, "No answer: $e")
        }
    }

    private fun exchange(request: HttpRequest): HttpResponse {
        val connection = URL(request.url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.requestMethod = request.method
            connection.setRequestProperty("User-Agent", "OmniRetro")
            for ((name, value) in request.headers) {
                connection.setRequestProperty(name, value)
            }
            if (request.body != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(request.body.size)
                connection.outputStream.use { it.write(request.body) }
            }
            val status = connection.responseCode
            val stream = if (status < 400) connection.inputStream else connection.errorStream
            val body = stream?.use { it.readBytes() }
            return HttpResponse(status, body ?: ByteArray(0), connection.getHeaderField("Location"))
        } finally {
            connection.disconnect()
        }
    }
}

/** A form post of [fields], as the Google sign-in endpoints read it. */
fun formPost(
    url: String,
    fields: Map<String, String>,
): HttpRequest {
    val body = fields.entries.joinToString("&") { "${it.key}=${urlEncoded(it.value)}" }
    val headers = mapOf("Content-Type" to "application/x-www-form-urlencoded")
    return HttpRequest("POST", url, headers, body.toByteArray())
}

fun urlEncoded(text: String): String = URLEncoder.encode(text, "UTF-8")
