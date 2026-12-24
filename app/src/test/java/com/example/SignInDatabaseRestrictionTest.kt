package com.example

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.data.Profile
import com.example.network.SupabaseAuthUser
import com.example.network.SupabaseClient
import com.example.viewmodel.MegaViewModel
import com.sun.net.httpserver.HttpServer
import io.github.`jan-tennert`.supabase.auth.providers.builtin.Email
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SignInDatabaseRestrictionTest {

    private lateinit var context: Context
    private lateinit var server: HttpServer
    private val recordedPaths = CopyOnWriteArrayList<String>()

    private fun buildJwt(payloadJson: String): String {
        val header = Base64.encodeToString(
            """{"alg":"HS256","typ":"JWT"}""".toByteArray(),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        val payload = Base64.encodeToString(
            payloadJson.toByteArray(),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return "$header.$payload.sig"
    }

    private fun awaitLatchPumpingMainLooper(latch: CountDownLatch, timeoutMs: Long = 10_000L): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (latch.count > 0 && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (latch.await(25, TimeUnit.MILLISECONDS)) {
                break
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        return latch.count == 0L
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: ShadowNetwork.newInstance(100)
        val caps = cm.getNetworkCapabilities(network) ?: ShadowNetworkCapabilities.newInstance()
        Shadows.shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        Shadows.shadowOf(cm).setNetworkCapabilities(network, caps)

        recordedPaths.clear()
        SupabaseClient.clearActiveSession(context)
        SupabaseClient.initSessionContext(context)
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        SupabaseClient.setTestBaseUrlOverrideForTesting("http://127.0.0.1:${server.address.port}")
    }

    @After
    fun tearDown() {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        SupabaseClient.setTestBaseUrlOverrideForTesting(null)
        SupabaseClient.clearActiveSession(context)
        runCatching { server.stop(0) }
    }

    @Test
    fun `signInWith never calls signup when login credentials are rejected`() = runBlocking {
        server.createContext("/auth/v1/token") { ex ->
            recordedPaths.add("${ex.requestMethod} ${ex.requestURI.path}")
            val err = """{"error":"invalid_grant","error_description":"Invalid login credentials"}"""
            val bytes = err.toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(400, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.createContext("/auth/v1/signup") { ex ->
            recordedPaths.add("${ex.requestMethod} ${ex.requestURI.path}")
            val bytes = """{"user":{"id":"11111111-1111-1111-1111-111111111111","email":"new@example.com"}}""".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()

        var thrownMsg: String? = null
        try {
            SupabaseClient.auth.signInWith(Email) {
                email = "nevercreated@example.com"
                password = "Password123!"
            }
        } catch (e: Exception) {
            thrownMsg = e.message
        }

        assertNotNull(thrownMsg)
        assertTrue(recordedPaths.any { it.contains("/auth/v1/token") })
        assertFalse("Sign in must never call /auth/v1/signup", recordedPaths.any { it.contains("/auth/v1/signup") })
        assertNull(SupabaseClient.auth.currentUserOrNull())
        assertNull(SupabaseClient.currentAccessToken)
    }

    @Test
    fun `signInWith rejects anonymous auth user and anonymous jwt`() = runBlocking {
        val anonUid = "22222222-2222-2222-2222-222222222222"
        val anonJwt = buildJwt("""{"sub":"$anonUid","role":"authenticated","is_anonymous":true,"amr":[{"method":"anonymous"}]}""")
        server.createContext("/auth/v1/token") { ex ->
            recordedPaths.add("${ex.requestMethod} ${ex.requestURI.path}")
            val body = """
                {
                  "access_token": "$anonJwt",
                  "refresh_token": "ref_anon",
                  "expires_in": 3600,
                  "user": {
                    "id": "$anonUid",
                    "email": "",
                    "is_anonymous": true,
                    "role": "anon"
                  }
                }
            """.trimIndent().toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.start()

        var rejectedMessage: String? = null
        try {
            SupabaseClient.auth.signInWith(Email) {
                email = "anon_attempt@example.com"
                password = "Password123!"
            }
        } catch (e: Exception) {
            rejectedMessage = e.message
        }

        assertNotNull(rejectedMessage)
        assertTrue(rejectedMessage!!.contains("Anonymous", ignoreCase = true))
        assertNull(SupabaseClient.auth.currentUserOrNull())
        assertNull(SupabaseClient.currentAccessToken)
    }

    @Test
    fun `isAnonymousAuthSession detects anon flags and jwt claims`() {
        assertTrue(
            SupabaseClient.isAnonymousAuthSession(
                user = SupabaseAuthUser(id = "u1", email = null, is_anonymous = true),
                accessToken = null
            )
        )
        assertTrue(
            SupabaseClient.isAnonymousAuthSession(
                user = SupabaseAuthUser(id = "u1", email = "a@b.com", role = "anon"),
                accessToken = null
            )
        )
        assertTrue(
            SupabaseClient.isAnonymousAuthSession(
                user = SupabaseAuthUser(
                    id = "u1",
                    email = "a@b.com",
                    app_metadata = buildJsonObject { put("provider", JsonPrimitive("anonymous")) }
                ),
                accessToken = null
            )
        )
        val anonJwt = buildJwt("""{"sub":"u1","is_anonymous":true,"role":"authenticated"}""")
        assertTrue(SupabaseClient.isAnonymousAuthSession(user = null, accessToken = anonJwt))

        val normalJwt = buildJwt("""{"sub":"u1","email":"valid@example.com","is_anonymous":false,"role":"authenticated"}""")
        assertFalse(
            SupabaseClient.isAnonymousAuthSession(
                user = SupabaseAuthUser(id = "u1", email = "valid@example.com", is_anonymous = false, role = "authenticated"),
                accessToken = normalJwt
            )
        )
    }

    @Test
    fun `fetchExistingDatabaseProfileForSignIn and decodeSingle never auto-create missing profile`() = runBlocking {
        val uid = "33333333-3333-3333-3333-333333333333"
        server.createContext("/rest/v1/profiles") { ex ->
            recordedPaths.add("${ex.requestMethod} ${ex.requestURI.path}")
            val bytes = "[]".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()

        val result = SupabaseClient.fetchExistingDatabaseProfileForSignIn(uid, "ghost@example.com")
        assertTrue(result is SupabaseClient.ProfileLookupResult.NotFound)

        var decodeThrew = false
        try {
            SupabaseClient.from("profiles")
                .select { filter { eq("id", uid) } }
                .decodeSingle<Profile>()
        } catch (_: Exception) {
            decodeThrew = true
        }
        assertTrue(decodeThrew)
        assertFalse(
            "Must never POST/auto-create profile on sign-in lookup",
            recordedPaths.any { it.startsWith("POST ") || it.startsWith("PATCH ") }
        )
    }

    @Test
    fun `wireLogin rejects authenticated user missing from profiles database table`() {
        val uid = "44444444-4444-4444-4444-444444444444"
        val email = "authonly@example.com"
        val jwt = buildJwt("""{"sub":"$uid","email":"$email","is_anonymous":false,"role":"authenticated"}""")
        server.createContext("/auth/v1/token") { ex ->
            recordedPaths.add("${ex.requestMethod} ${ex.requestURI.path}")
            val body = """
                {
                  "access_token": "$jwt",
                  "refresh_token": "ref_valid",
                  "expires_in": 3600,
                  "user": {
                    "id": "$uid",
                    "email": "$email",
                    "is_anonymous": false,
                    "role": "authenticated"
                  }
                }
            """.trimIndent().toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.createContext("/rest/v1/profiles") { ex ->
            recordedPaths.add("${ex.requestMethod} ${ex.requestURI.path}")
            val bytes = "[]".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.createContext("/rest/v1/app_config") { ex ->
            val bytes = """[{"maintenance_mode":false}]""".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()

        val vm = MegaViewModel(context as Application)
        val latch = CountDownLatch(1)
        var succeeded = false
        var errorMessage: String? = null

        vm.wireLogin(
            context = context,
            email = email,
            password = "Password123!",
            onSuccess = {
                succeeded = true
                latch.countDown()
            },
            onError = { msg ->
                errorMessage = msg
                latch.countDown()
            }
        )

        assertTrue(awaitLatchPumpingMainLooper(latch))
        assertFalse(succeeded)
        assertNotNull(errorMessage)
        assertTrue("Expected No account found message, got: $errorMessage", errorMessage!!.contains("No account found", ignoreCase = true))
        assertTrue(recordedPaths.any { it == "POST /auth/v1/token" })
        assertTrue(recordedPaths.any { it == "GET /rest/v1/profiles" })
        assertFalse(vm.userProfile.value.isAuthenticated)
        assertNull(SupabaseClient.auth.currentUserOrNull())
        assertFalse(
            "wireLogin must never POST/upsert missing profile",
            recordedPaths.any { it == "POST /rest/v1/profiles" || it == "PATCH /rest/v1/profiles" }
        )
    }

    @Test
    fun `wireLogin succeeds only when user authenticates and exists in profiles database`() {
        val uid = "55555555-5555-5555-5555-555555555555"
        val email = "registered@example.com"
        val jwt = buildJwt("""{"sub":"$uid","email":"$email","is_anonymous":false,"role":"authenticated"}""")
        server.createContext("/auth/v1/token") { ex ->
            recordedPaths.add("${ex.requestMethod} ${ex.requestURI.path}")
            val body = """
                {
                  "access_token": "$jwt",
                  "refresh_token": "ref_valid",
                  "expires_in": 3600,
                  "user": {
                    "id": "$uid",
                    "email": "$email",
                    "is_anonymous": false,
                    "role": "authenticated"
                  }
                }
            """.trimIndent().toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.createContext("/rest/v1/profiles") { ex ->
            recordedPaths.add("${ex.requestMethod} ${ex.requestURI.path}")
            val query = ex.requestURI.rawQuery.orEmpty()
            val body = if (query.contains("id=eq.$uid") && ex.requestMethod == "GET") {
                """[{"id":"$uid","email":"$email","full_name":"Kabo Kgosi","username":"@kabo_kgosi","country":"Botswana","is_deleted":false}]"""
            } else {
                "[]"
            }
            val bytes = body.toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.createContext("/rest/v1/app_config") { ex ->
            val bytes = """[{"maintenance_mode":false}]""".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()

        val vm = MegaViewModel(context as Application)
        val latch = CountDownLatch(1)
        var signedInProfile: Profile? = null
        var errorMessage: String? = null

        vm.wireLogin(
            context = context,
            email = email,
            password = "Password123!",
            onSuccess = { prof ->
                signedInProfile = prof
                latch.countDown()
            },
            onError = { msg ->
                errorMessage = msg
                latch.countDown()
            }
        )

        assertTrue(awaitLatchPumpingMainLooper(latch))
        assertNull(errorMessage)
        assertNotNull(signedInProfile)
        assertEquals(uid, signedInProfile?.id)
        assertEquals("@kabo_kgosi", signedInProfile?.username)
        assertTrue(vm.userProfile.value.isAuthenticated)
    }

    @Test
    fun `completePhoneAuth rejects unauthenticated passwordless login attempt`() {
        val vm = MegaViewModel(context as Application)
        val latch = CountDownLatch(1)
        var result: Boolean? = null

        vm.completePhoneAuth(
            phoneOrEmail = "random_peep@example.com",
            name = "Random User",
            bio = "",
            avatarResName = "MC",
            password = ""
        ) { ok ->
            result = ok
            latch.countDown()
        }

        assertTrue(awaitLatchPumpingMainLooper(latch, timeoutMs = 5_000L))
        assertEquals(false, result)
        assertFalse(vm.userProfile.value.isAuthenticated)
    }
}
