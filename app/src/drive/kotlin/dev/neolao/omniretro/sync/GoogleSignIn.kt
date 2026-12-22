package dev.neolao.omniretro.sync

import kotlinx.coroutines.delay
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

private const val AUTH_URL = "https://oauth2.googleapis.com"

/** The only access asked for: the files this app created on the player's Drive. */
private const val SCOPE = "https://www.googleapis.com/auth/drive.file"
private const val DEVICE_GRANT = "urn:ietf:params:oauth:grant-type:device_code"
private const val SLOW_DOWN_MS = 5_000L

/** The Google client this build signs in with. */
class GoogleClient(
    val id: String,
    val secret: String,
)

/** What the player types ([userCode]) on the page [url], on any device. */
data class SignInCode(
    val userCode: String,
    val url: String,
)

sealed interface SignInResult {
    data class SignedIn(
        val refreshToken: String,
    ) : SignInResult

    /** The player refused the access. */
    data object Refused : SignInResult

    data object Expired : SignInResult

    data object NoNetwork : SignInResult

    /** Google does not accept this build, or answered something unknown. */
    data object Rejected : SignInResult
}

/** Why Drive could not be used. */
enum class DriveProblem { NoNetwork, AccessLost, StorageFull, DriveError }

class DriveException(
    val problem: DriveProblem,
    message: String,
) : IOException(message)

/**
 * Signs in by a code typed on another screen, the way made for televisions: it needs no Google library and no browser on
 * the device (ADR 044).
 */
class GoogleSignIn(
    private val http: Http,
    private val client: GoogleClient,
    private val now: () -> Long = System::currentTimeMillis,
    private val pause: suspend (Long) -> Unit = { delay(it) },
) {
    /** Gives the code to [onCode], then waits for the player to enter it. */
    suspend fun signIn(onCode: (SignInCode) -> Unit): SignInResult {
        val answer: HttpResponse
        try {
            answer = http.send(formPost("$AUTH_URL/device/code", mapOf("client_id" to client.id, "scope" to SCOPE)))
        } catch (e: DriveException) {
            return SignInResult.NoNetwork
        }
        if (!answer.isSuccess) {
            return SignInResult.Rejected
        }
        try {
            val json = JSONObject(answer.text())
            onCode(SignInCode(json.getString("user_code"), json.getString("verification_url")))
            val expiresAt = now() + json.getLong("expires_in") * 1000
            return waitForPlayer(json.getString("device_code"), json.getLong("interval") * 1000, expiresAt)
        } catch (e: JSONException) {
            return SignInResult.Rejected
        }
    }

    private suspend fun waitForPlayer(
        deviceCode: String,
        interval: Long,
        expiresAt: Long,
    ): SignInResult {
        var wait = interval
        while (true) {
            pause(wait)
            if (now() >= expiresAt) {
                return SignInResult.Expired
            }
            val answer: HttpResponse
            try {
                answer = http.send(tokenRequest(mapOf("grant_type" to DEVICE_GRANT, "device_code" to deviceCode)))
            } catch (e: DriveException) {
                // The network may drop while the player is in the browser: the code stays good until it expires.
                continue
            }
            if (answer.isSuccess) {
                return SignInResult.SignedIn(JSONObject(answer.text()).getString("refresh_token"))
            }
            when (errorOf(answer)) {
                "authorization_pending" -> Unit
                "slow_down" -> wait += SLOW_DOWN_MS
                "access_denied" -> return SignInResult.Refused
                "expired_token" -> return SignInResult.Expired
                else -> return SignInResult.Rejected
            }
        }
    }

    /** A new access token for a signed-in player; throws [DriveException] when Google gives none. */
    fun accessToken(refreshToken: String): String {
        val answer = http.send(tokenRequest(mapOf("grant_type" to "refresh_token", "refresh_token" to refreshToken)))
        if (errorOf(answer) == "invalid_grant") {
            throw DriveException(DriveProblem.AccessLost, "The access to Drive was revoked or expired")
        }
        if (!answer.isSuccess) {
            throw DriveException(DriveProblem.DriveError, "Google answered ${answer.status} to the token request")
        }
        try {
            return JSONObject(answer.text()).getString("access_token")
        } catch (e: JSONException) {
            throw DriveException(DriveProblem.DriveError, "Google gave no access token")
        }
    }

    /** Tells Google to forget [refreshToken]; false when it could not be told. */
    fun revoke(refreshToken: String): Boolean {
        try {
            return http.send(formPost("$AUTH_URL/revoke", mapOf("token" to refreshToken))).isSuccess
        } catch (e: DriveException) {
            return false
        }
    }

    private fun tokenRequest(fields: Map<String, String>): HttpRequest =
        formPost("$AUTH_URL/token", mapOf("client_id" to client.id, "client_secret" to client.secret) + fields)

    /** The error code of a refused request: null on success or a body that is not JSON, empty when the body names none. */
    private fun errorOf(answer: HttpResponse): String? {
        if (answer.isSuccess) {
            return null
        }
        try {
            return JSONObject(answer.text()).optString("error")
        } catch (e: JSONException) {
            return null
        }
    }
}
