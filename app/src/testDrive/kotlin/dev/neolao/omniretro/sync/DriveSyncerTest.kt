package dev.neolao.omniretro.sync

import dev.neolao.omniretro.folder.FileFolder
import dev.neolao.omniretro.save.SaveLock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CountDownLatch

private const val NOW = 1_800_000_000_000L

/** Google with an empty Drive unless [listed] fills it. */
private class FakeGoogle : Http {
    var tokenAnswer = HttpResponse(200, """{"access_token":"a","refresh_token":"r"}""".toByteArray())
    var offline = false

    /** The files of the list, as JSON, and the content of each. */
    var listed = ""
    var content = ""
    var listing: CountDownLatch? = null
    val urls = mutableListOf<String>()

    override fun send(request: HttpRequest): HttpResponse {
        synchronized(urls) { urls.add(request.url.substringBefore('?')) }
        if (offline) {
            throw DriveException(DriveProblem.NoNetwork, "No network")
        }
        val url = request.url
        return when {
            url.endsWith("/device/code") -> HttpResponse(200, CODE_ANSWER.toByteArray())
            url.endsWith("/token") -> tokenAnswer
            url.endsWith("/revoke") -> HttpResponse(200)
            "alt=media" in url -> HttpResponse(200, content.toByteArray())
            request.method == "GET" -> {
                listing?.await()
                HttpResponse(200, """{"files":[$listed]}""".toByteArray())
            }
            request.method == "PUT" -> HttpResponse(200, """{"md5Checksum":"${md5Of(request.body!!)}"}""".toByteArray())
            else -> HttpResponse(200, """{"id":"folder"}""".toByteArray(), location = "https://session")
        }
    }

    fun uploads() = synchronized(urls) { urls.count { it == "https://session" } }
}

private const val CODE_ANSWER =
    """{"device_code":"d","user_code":"ABCD","verification_url":"https://page","expires_in":60,"interval":0}"""

class DriveSyncerTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val google = FakeGoogle()
    private var saveFolderReachable = true
    private lateinit var saves: File
    private lateinit var files: DriveFiles

    @Before
    fun prepare() {
        saves = temporary.newFolder("saves")
        files = DriveFiles(File(temporary.root, "drive"))
    }

    @After
    fun stop() = scope.cancel()

    private fun syncer(
        client: GoogleClient? = GoogleClient("id", "secret"),
        gameWaitMs: Long = 10_000,
    ) = DriveSyncer(files, client, listOf("gba"), google, scope, { NOW }, gameWaitMs) {
        if (saveFolderReachable) {
            OpenedSaves(
                "app",
                LocalSaves(FileFolder(saves), listOf("gba"), SaveLock()) {
                    FileFolder(temporary.root).subfolder("backups", true)!!
                },
            )
        } else {
            null
        }
    }

    private fun signedIn(gameWaitMs: Long = 10_000): DriveSyncer {
        files.keepAccount(DriveAccount("r"))
        return syncer(gameWaitMs = gameWaitMs)
    }

    private fun DriveSyncer.waitFor(condition: (DriveStatus) -> Boolean): DriveStatus =
        runBlocking { withTimeout(10_000) { status.first(condition) } }

    private fun writeSave() = File(File(saves, "gba").apply { mkdirs() }, "Zelda.srm").writeText("z")

    @Test
    fun `a build without a client cannot sign in`() {
        val syncer = syncer(client = null)
        syncer.startSignIn()
        assertEquals(SignInState.NotConfigured, syncer.status.value.signIn)
    }

    @Test
    fun `signs in, syncs at once and stays signed in after a restart`() {
        writeSave()
        val syncer = syncer()

        syncer.startSignIn()

        assertEquals(NOW, syncer.waitFor { it.lastSyncAt != null }.lastSyncAt)
        assertEquals(1, google.uploads())
        assertEquals(DriveStatus(SignInState.SignedIn, lastSyncAt = NOW), syncer().status.value)
    }

    @Test
    fun `signing in forgets what was synced with another account`() {
        writeSave()
        val syncer = signedIn()
        syncer.syncAll()
        syncer.waitFor { it.lastSyncAt != null }

        syncer.startSignIn()

        syncer.waitFor { it.lastSyncAt == null }
        syncer.waitFor { it.lastSyncAt != null }
        assertEquals(2, google.uploads())
    }

    @Test
    fun `a refusal by the player signs nobody in`() {
        google.tokenAnswer = HttpResponse(403, """{"error":"access_denied"}""".toByteArray())
        val syncer = syncer()
        syncer.startSignIn()
        syncer.waitFor { it.signIn == SignInState.SignedOut(SignInResult.Refused) }
        assertNull(files.account())
    }

    @Test
    fun `reports a missing network, and clears the report at the next sync that works`() {
        val syncer = signedIn()
        google.offline = true
        syncer.syncAll()
        assertNull(syncer.waitFor { it.problem == SyncProblem.NoNetwork }.lastSyncAt)

        google.offline = false
        syncer.syncAll()
        syncer.waitFor { it.problem == null && it.lastSyncAt == NOW }
    }

    @Test
    fun `asks to sign in again once the access is revoked`() {
        google.tokenAnswer = HttpResponse(400, """{"error":"invalid_grant"}""".toByteArray())
        val syncer = signedIn()
        syncer.syncAll()
        val status = syncer.waitFor { it.problem == SyncProblem.AccessLost }
        assertEquals(SignInState.SignedOut(), status.signIn)
        assertNull(files.account())
    }

    @Test
    fun `reports a save folder that cannot be reached`() {
        saveFolderReachable = false
        val syncer = signedIn()
        syncer.syncAll()
        syncer.waitFor { it.problem == SyncProblem.SaveFolder }
    }

    @Test
    fun `the game starts without waiting for a Drive too slow, and nothing is sent after`() {
        writeSave()
        val answer = CountDownLatch(1)
        google.listing = answer
        val syncer = signedIn(gameWaitMs = 50)

        runBlocking { withTimeout(5_000) { syncer.beforeGame(GameFiles("gba", "Zelda")) } }

        assertEquals(SyncProblem.TooSlow, syncer.status.value.problem)
        assertFalse(syncer.status.value.waitingForGame)
        answer.countDown()
        assertEquals(SyncProblem.TooSlow, syncer.waitFor { !it.syncing }.problem)
        assertEquals(0, google.uploads())
    }

    @Test
    fun `a game is synced before it starts`() {
        writeSave()
        val syncer = signedIn()
        runBlocking { syncer.beforeGame(GameFiles("gba", "Zelda")) }
        assertEquals(1, google.uploads())
        assertNull(syncer.status.value.problem)
    }

    @Test
    fun `signing out forgets the account and tells Google, without touching the saves`() {
        writeSave()
        val syncer = signedIn()

        syncer.signOut()

        assertEquals(SignInState.SignedOut(), syncer.status.value.signIn)
        assertNull(files.account())
        assertTrue(File(saves, "gba/Zelda.srm").exists())
        runBlocking {
            withTimeout(5_000) {
                while (google.urls.none { it.endsWith("/revoke") }) {
                    delay(5)
                }
            }
        }
    }

    @Test
    fun `a conflict found just before a game starts is still told after it, and dropped at the next game`() {
        writeSave()
        google.listed = """{"id":"root","name":"OmniRetro","mimeType":"application/vnd.google-apps.folder",
            "modifiedTime":"2020-01-01T00:00:00.000Z"},{"id":"gba","name":"gba","parents":["root"],
            "mimeType":"application/vnd.google-apps.folder","modifiedTime":"2020-01-01T00:00:00.000Z"},
            {"id":"s","name":"Zelda.srm","parents":["gba"],"mimeType":"application/octet-stream",
            "modifiedTime":"2020-01-01T00:00:00.000Z","md5Checksum":"${md5Of("old".toByteArray())}"}"""
        google.content = "old"
        val syncer = signedIn()
        val conflict = listOf(SavePath("gba", "Zelda.srm"))
        syncer.syncAll()
        syncer.waitFor { it.lastSyncAt != null && it.conflicts == conflict }

        runBlocking { syncer.beforeGame(GameFiles("gba", "Other")) }
        assertEquals(conflict, syncer.status.value.conflicts)

        runBlocking { syncer.beforeGame(GameFiles("gba", "Other")) }
        assertEquals(emptyList<SavePath>(), syncer.status.value.conflicts)
    }

    @Test
    fun `an unexpected failure is reported and no longer crashes the app`() {
        files.keepAccount(DriveAccount("r"))
        val syncer =
            DriveSyncer(files, GoogleClient("id", "secret"), listOf("gba"), google, scope, { NOW }, 10_000) {
                throw SecurityException("grant taken back")
            }
        syncer.syncAll()
        val status = syncer.waitFor { it.problem == SyncProblem.SaveFolder }
        assertFalse(status.syncing)
    }

    @Test
    fun `signing out during a sync leaves no account, no record and a signed out state`() {
        writeSave()
        val answer = CountDownLatch(1)
        google.listing = answer
        val syncer = signedIn()
        syncer.syncAll()
        syncer.waitFor { it.syncing }

        syncer.signOut()
        answer.countDown()
        Thread.sleep(300)

        assertEquals(SignInState.SignedOut(), syncer.status.value.signIn)
        assertNull(files.account())
        assertFalse(File(temporary.root, "drive/record.json").exists())
    }

    @Test
    fun `a garbled account file reads as signed out, and a failed write is told`() {
        val dir = File(temporary.root, "drive2").apply { mkdirs() }
        File(dir, "account.json").writeText("{oops")
        assertNull(DriveFiles(dir).account())

        File(dir, "account.json").delete()
        File(dir, "account.json").mkdirs()
        File(File(dir, "account.json"), "x").writeText("x")
        assertThrows(java.io.IOException::class.java) { DriveFiles(dir).keepAccount(DriveAccount("r")) }
    }

    @Test
    fun `signed out, a game starts without any request`() {
        runBlocking { syncer().beforeGame(GameFiles("gba", "Zelda")) }
        assertTrue(google.urls.isEmpty())
    }
}
