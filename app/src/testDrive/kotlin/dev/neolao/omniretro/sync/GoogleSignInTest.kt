package dev.neolao.omniretro.sync

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CODE =
    """{"device_code":"dev-1","user_code":"ABCD-EFGH","verification_url":"https://www.google.com/device",
        "expires_in":60,"interval":5}"""

/** Answers the requests with [answers] in turn; null for no network. */
private class ScriptedHttp(
    vararg answers: HttpResponse?,
) : Http {
    private val left = answers.toMutableList()
    val bodies = mutableListOf<String>()

    override fun send(request: HttpRequest): HttpResponse {
        bodies.add(request.body?.decodeToString().orEmpty())
        val answer = left.removeAt(0)
        if (answer == null) {
            throw DriveException(DriveProblem.NoNetwork, "No network")
        }
        return answer
    }
}

private fun answer(
    status: Int,
    json: String,
) = HttpResponse(status, json.toByteArray())

private fun error(
    status: Int,
    code: String,
) = answer(status, """{"error":"$code"}""")

class GoogleSignInTest {
    private var time = 0L
    private val pauses = mutableListOf<Long>()
    private val codes = mutableListOf<SignInCode>()

    private fun signIn(http: Http) =
        GoogleSignIn(http, GoogleClient("id", "secret"), { time }) {
            pauses.add(it)
            time += it
        }

    private fun result(vararg answers: HttpResponse?): SignInResult =
        runBlocking { signIn(ScriptedHttp(*answers)).signIn { codes.add(it) } }

    @Test
    fun `shows the code, waits for the player and signs in`() {
        val http =
            ScriptedHttp(
                answer(200, CODE),
                error(428, "authorization_pending"),
                answer(200, """{"access_token":"a","refresh_token":"r"}"""),
            )

        val result = runBlocking { signIn(http).signIn { codes.add(it) } }

        assertEquals(SignInResult.SignedIn("r"), result)
        assertEquals(listOf(SignInCode("ABCD-EFGH", "https://www.google.com/device")), codes)
        assertEquals(listOf(5000L, 5000L), pauses)
        assertTrue(http.bodies[0], "scope=https%3A%2F%2Fwww.googleapis.com%2Fauth%2Fdrive.file" in http.bodies[0])
        assertTrue(http.bodies[1], "device_code=dev-1" in http.bodies[1])
    }

    @Test
    fun `asks less often when Google says so`() {
        result(answer(200, CODE), error(403, "slow_down"), error(403, "access_denied"))
        assertEquals(listOf(5000L, 10_000L), pauses)
    }

    @Test
    fun `says that the player refused`() {
        assertEquals(SignInResult.Refused, result(answer(200, CODE), error(403, "access_denied")))
    }

    @Test
    fun `expires with the code`() {
        val waiting = Array(20) { error(428, "authorization_pending") }
        assertEquals(SignInResult.Expired, result(answer(200, CODE), *waiting))
        assertEquals(60_000L, time)
    }

    @Test
    fun `survives a network cut while the player is in the browser`() {
        assertEquals(
            SignInResult.SignedIn("r"),
            result(answer(200, CODE), null, answer(200, """{"refresh_token":"r"}""")),
        )
    }

    @Test
    fun `tells no network from a client Google does not know`() {
        assertEquals(SignInResult.NoNetwork, result(null))
        assertEquals(SignInResult.Rejected, result(error(401, "invalid_client")))
        assertEquals(SignInResult.Rejected, result(answer(200, "<html>")))
    }

    @Test
    fun `gives an access token from the refresh token`() {
        val http = ScriptedHttp(answer(200, """{"access_token":"fresh"}"""))
        assertEquals("fresh", signIn(http).accessToken("r"))
        assertTrue("refresh_token=r" in http.bodies.single())
    }

    @Test
    fun `tells a lost access from a Google failure`() {
        val lost =
            assertThrows(DriveException::class.java) {
                signIn(ScriptedHttp(error(400, "invalid_grant"))).accessToken("r")
            }
        assertEquals(DriveProblem.AccessLost, lost.problem)
        val down =
            assertThrows(DriveException::class.java) { signIn(ScriptedHttp(answer(503, "oops"))).accessToken("r") }
        assertEquals(DriveProblem.DriveError, down.problem)
    }

    @Test
    fun `a revocation that cannot be sent is told`() {
        assertTrue(signIn(ScriptedHttp(answer(200, ""))).revoke("r"))
        assertFalse(signIn(ScriptedHttp(null)).revoke("r"))
    }
}
