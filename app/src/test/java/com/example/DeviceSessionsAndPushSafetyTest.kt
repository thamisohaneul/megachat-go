package com.example

import android.app.Application
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.example.network.DeviceSessionRow
import com.example.network.GpsLocationDetails
import com.example.network.IpGeoInfo
import com.example.network.SecurityAuthApi
import com.example.network.SupabaseClient
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU])
class DeviceSessionsAndPushSafetyTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun stableDeviceIdPersistsAndMatchesAcrossCalls() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val first = SecurityAuthApi.getOrCreateStableDeviceId(context)
        val second = SecurityAuthApi.getOrCreateStableDeviceId(context)
        assertTrue(first.isNotBlank())
        assertEquals(first, second)
        assertEquals(first, UUID.fromString(first).toString())
    }

    @Test
    fun buildSessionDeviceTitleFormatsBrandAndModelCleanly() {
        assertEquals(
            "Infinix X6886",
            SecurityAuthApi.buildSessionDeviceTitle("Infinix", "X6886", "ignored")
        )
        assertEquals(
            "Infinix X6886",
            SecurityAuthApi.buildSessionDeviceTitle("Infinix", "Infinix X6886", null)
        )
        assertEquals(
            "SM-A546E",
            SecurityAuthApi.buildSessionDeviceTitle("", "SM-A546E", null)
        )
        assertEquals(
            "SM-A546E",
            SecurityAuthApi.buildSessionDeviceTitle("Unknown", "SM-A546E", null)
        )
        assertEquals(
            "Pixel 8",
            SecurityAuthApi.buildSessionDeviceTitle(null, null, "Pixel 8")
        )
        assertEquals(
            "Android device",
            SecurityAuthApi.buildSessionDeviceTitle("", "Unknown", "")
        )
    }

    @Test
    fun formatSessionLocationPrefersGpsTownOverIpCityAndHidesUnknownUnlessEmpty() {
        val gpsAndIp = DeviceSessionRow(
            city = "Gaborone",
            country = "Botswana",
            current_city = "Serowe",
            current_country = "Botswana"
        )
        assertEquals("Serowe, Botswana", SecurityAuthApi.formatSessionLocation(gpsAndIp))

        val gpsCityIpCountry = DeviceSessionRow(
            city = "Gaborone",
            country = "Botswana",
            current_city = "Palapye",
            current_country = null
        )
        assertEquals("Palapye, Botswana", SecurityAuthApi.formatSessionLocation(gpsCityIpCountry))

        val ipOnly = DeviceSessionRow(
            city = "Gaborone",
            country = "Botswana",
            current_city = null,
            current_country = null
        )
        assertEquals("Gaborone, Botswana", SecurityAuthApi.formatSessionLocation(ipOnly))

        val cityOnly = DeviceSessionRow(city = "Francistown", country = "")
        assertEquals("Francistown", SecurityAuthApi.formatSessionLocation(cityOnly))

        val countryOnly = DeviceSessionRow(city = "Unknown", country = "Botswana")
        assertEquals("Botswana", SecurityAuthApi.formatSessionLocation(countryOnly))

        val allMissing = DeviceSessionRow(
            city = "",
            country = "Unknown",
            current_city = null,
            current_country = "null"
        )
        assertEquals("Unknown location", SecurityAuthApi.formatSessionLocation(allMissing))
    }

    @Test
    fun filterVisibleDeviceSessionsHidesEmulatorsAndRevokedRows() {
        val currentId = "dev-current"
        val realCurrent = DeviceSessionRow(
            id = "1",
            device_id = currentId,
            device_brand = "Infinix",
            device_model = "X6886",
            is_current = true,
            is_revoked = false,
            last_seen_at = "2026-12-28T10:00:00Z"
        )
        val emulator1 = DeviceSessionRow(
            id = "2",
            device_id = "dev-emu-1",
            device_brand = "google",
            device_model = "sdk_gphone64_x86_64",
            is_current = false,
            is_revoked = false
        )
        val emulator2 = DeviceSessionRow(
            id = "3",
            device_id = "dev-emu-2",
            device_brand = "Google",
            device_model = "SDK_GPHONE_ARM64",
            is_current = false,
            is_revoked = false
        )
        val revoked = DeviceSessionRow(
            id = "4",
            device_id = "dev-old",
            device_brand = "Samsung",
            device_model = "SM-S918B",
            is_current = false,
            is_revoked = true
        )
        val otherPhone = DeviceSessionRow(
            id = "5",
            device_id = "dev-other",
            device_brand = "Samsung",
            device_model = "SM-A546E",
            is_current = false,
            is_revoked = false,
            last_seen_at = "2026-12-27T10:00:00Z"
        )

        val visible = SecurityAuthApi.filterVisibleDeviceSessions(
            listOf(emulator1, revoked, otherPhone, emulator2, realCurrent)
        )
        assertEquals(2, visible.size)
        assertEquals(currentId, visible[0].device_id)
        assertEquals("dev-other", visible[1].device_id)

        assertTrue(SecurityAuthApi.isCurrentDeviceSession(realCurrent, currentId))
        assertFalse(SecurityAuthApi.isCurrentDeviceSession(otherPhone, currentId))
        assertFalse(
            SecurityAuthApi.isCurrentDeviceSession(
                realCurrent.copy(is_current = false),
                currentId
            )
        )
    }

    @Test
    fun roundCoordinate3DecimalsRoundsProperly() {
        assertEquals(-22.388, SecurityAuthApi.roundCoordinate3Decimals(-22.387642), 0.0001)
        assertEquals(26.711, SecurityAuthApi.roundCoordinate3Decimals(26.710891), 0.0001)
    }

    @Test
    fun pushSubscriptionSafeUpdatesExistingByDeviceOrTokenWithoutDuplicating() = runBlocking {
        data class SubRow(
            val id: String,
            val userId: String,
            var deviceId: String?,
            var fcmToken: String,
            var deviceType: String
        )

        val uid = "11111111-1111-4111-8111-111111111111"
        val dev1 = "device-aaa-111"
        val dev2 = "device-bbb-222"
        val otherDeviceRow = SubRow("sub-other", uid, dev2, "other-token:APA91b_keep_untouched", "android")
        val rows = mutableListOf(
            SubRow("sub-1", uid, null, "tok-1:APA91b_shared_token", "android"),
            otherDeviceRow
        )

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/rest/v1/push_subscriptions") { ex ->
            val method = ex.requestMethod
            val query = java.net.URLDecoder.decode(ex.requestURI.rawQuery.orEmpty(), "UTF-8")
            val reqBody = ex.requestBody.bufferedReader().readText()
            when (method) {
                "GET" -> {
                    val matched = rows.filter { row ->
                        val matchUser = !query.contains("user_id=eq.") || query.contains("user_id=eq.${row.userId}")
                        val matchDev = !query.contains("device_id=eq.") || query.contains("device_id=eq.${row.deviceId}")
                        val matchTok = !query.contains("fcm_token=eq.") || query.contains("fcm_token=eq.${row.fcmToken}")
                        matchUser && matchDev && matchTok
                    }.take(1)
                    val jsonArr = matched.joinToString(",", "[", "]") { r ->
                        """{"id":"${r.id}","user_id":"${r.userId}","device_id":${r.deviceId?.let { "\"$it\"" } ?: "null"},"fcm_token":"${r.fcmToken}"}"""
                    }
                    val bytes = jsonArr.toByteArray()
                    ex.sendResponseHeaders(200, bytes.size.toLong())
                    ex.responseBody.use { it.write(bytes) }
                }
                "PATCH" -> {
                    val obj = json.decodeFromString<JsonObject>(reqBody)
                    val targetId = query.substringAfter("id=eq.").substringBefore("&")
                    rows.filter { it.id == targetId }.forEach { row ->
                        obj["device_id"]?.jsonPrimitive?.content?.let { row.deviceId = it }
                        obj["fcm_token"]?.jsonPrimitive?.content?.let { row.fcmToken = it }
                        obj["device_type"]?.jsonPrimitive?.content?.let { row.deviceType = it }
                    }
                    ex.sendResponseHeaders(204, -1)
                }
                "POST" -> {
                    val obj = json.decodeFromString<JsonObject>(reqBody)
                    rows.add(
                        SubRow(
                            id = "sub-${rows.size + 1}",
                            userId = obj["user_id"]!!.jsonPrimitive.content,
                            deviceId = obj["device_id"]?.jsonPrimitive?.content,
                            fcmToken = obj["fcm_token"]!!.jsonPrimitive.content,
                            deviceType = obj["device_type"]?.jsonPrimitive?.content ?: "android"
                        )
                    )
                    ex.sendResponseHeaders(201, -1)
                }
                else -> ex.sendResponseHeaders(405, -1)
            }
        }
        server.start()
        try {
            val base = "http://127.0.0.1:${server.address.port}"

            // Case 1: Existing row matches user_id + fcm_token (NULL device_id) -> must PATCH device_id, no duplicate
            val (ok1, err1) = SupabaseClient.upsertPushSubscriptionSafe(
                userId = uid,
                deviceId = dev1,
                validToken = "tok-1:APA91b_shared_token",
                baseUrlOverride = base,
                anonKeyOverride = "anon",
                bearerTokenOverride = "jwt"
            )
            assertTrue("Expected ok1 true, got err=$err1", ok1)
            assertEquals(2, rows.size)
            assertEquals(dev1, rows[0].deviceId)
            assertEquals("other-token:APA91b_keep_untouched", otherDeviceRow.fcmToken)

            // Case 2: Token rotates for same user_id + device_id -> must PATCH fcm_token on sub-1, still 2 rows
            val (ok2, err2) = SupabaseClient.upsertPushSubscriptionSafe(
                userId = uid,
                deviceId = dev1,
                validToken = "tok-2:APA91b_rotated_token",
                baseUrlOverride = base,
                anonKeyOverride = "anon",
                bearerTokenOverride = "jwt"
            )
            assertTrue("Expected ok2 true, got err=$err2", ok2)
            assertEquals(2, rows.size)
            assertEquals("tok-2:APA91b_rotated_token", rows[0].fcmToken)
            assertEquals(dev2, otherDeviceRow.deviceId)

            // Case 3: Blank token rejected cleanly without mutating DB
            val (okBlank, _) = SupabaseClient.upsertPushSubscriptionSafe(
                userId = uid,
                deviceId = dev1,
                validToken = "  ",
                baseUrlOverride = base,
                anonKeyOverride = "anon",
                bearerTokenOverride = "jwt"
            )
            assertFalse(okBlank)
            assertEquals("tok-2:APA91b_rotated_token", rows[0].fcmToken)

            // Case 4: Genuinely new device_id + new token inserts one row without touching existing devices
            val (ok3, _) = SupabaseClient.upsertPushSubscriptionSafe(
                userId = uid,
                deviceId = "device-ccc-333",
                validToken = "tok-3:APA91b_third_device",
                baseUrlOverride = base,
                anonKeyOverride = "anon",
                bearerTokenOverride = "jwt"
            )
            assertTrue(ok3)
            assertEquals(3, rows.size)
            assertEquals("tok-2:APA91b_rotated_token", rows[0].fcmToken)
            assertEquals("other-token:APA91b_keep_untouched", otherDeviceRow.fcmToken)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun deviceSessionUpsertPreventsDuplicatesPreservesGpsAndMarksLoggedOutOnExplicitLogout() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val currentDevId = SecurityAuthApi.getOrCreateStableDeviceId(context)
        val uid = "22222222-2222-4222-8222-222222222222"

        val sessions = mutableListOf(
            mutableMapOf<String, String?>(
                "id" to "sess-other",
                "user_id" to uid,
                "device_id" to "other-device-id",
                "is_current" to "true",
                "is_revoked" to "false",
                "city" to "Gaborone",
                "country" to "Botswana"
            )
        )

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/rest/v1/device_sessions") { ex ->
            val method = ex.requestMethod
            val query = java.net.URLDecoder.decode(ex.requestURI.rawQuery.orEmpty(), "UTF-8")
            val reqBody = ex.requestBody.bufferedReader().readText()
            when (method) {
                "GET" -> {
                    val didFilter = query.substringAfter("device_id=eq.", "").substringBefore("&")
                    val matched = sessions.filter { row ->
                        didFilter.isBlank() || row["device_id"] == didFilter
                    }.take(1)
                    val jsonArr = matched.joinToString(",", "[", "]") { row ->
                        val fields = row.entries.joinToString(",") { (k, v) ->
                            when {
                                v == null -> "\"$k\":null"
                                k == "is_current" || k == "is_revoked" || k == "latitude" || k == "longitude" -> "\"$k\":$v"
                                else -> "\"$k\":\"$v\""
                            }
                        }
                        "{$fields}"
                    }
                    val bytes = jsonArr.toByteArray()
                    ex.sendResponseHeaders(200, bytes.size.toLong())
                    ex.responseBody.use { it.write(bytes) }
                }
                "POST" -> {
                    val obj = json.decodeFromString<JsonObject>(reqBody)
                    val newRow = mutableMapOf<String, String?>(
                        "id" to "sess-${sessions.size + 1}"
                    )
                    obj.forEach { (k, v) ->
                        newRow[k] = v.jsonPrimitive.content
                    }
                    sessions.add(newRow)
                    ex.sendResponseHeaders(201, -1)
                }
                "PATCH" -> {
                    val obj = json.decodeFromString<JsonObject>(reqBody)
                    val targets = sessions.filter { row ->
                        when {
                            query.startsWith("id=eq.") || query.contains("&id=eq.") ->
                                row["id"] == query.substringAfter("id=eq.").substringBefore("&")
                            query.contains("device_id=neq.") ->
                                row["device_id"] != query.substringAfter("device_id=neq.").substringBefore("&")
                            query.contains("device_id=eq.") ->
                                row["device_id"] == query.substringAfter("device_id=eq.").substringBefore("&")
                            else -> false
                        }
                    }
                    targets.forEach { row ->
                        obj.forEach { (k, v) ->
                            row[k] = v.jsonPrimitive.content
                        }
                    }
                    ex.sendResponseHeaders(204, -1)
                }
                else -> ex.sendResponseHeaders(405, -1)
            }
        }
        server.start()
        try {
            val base = "http://127.0.0.1:${server.address.port}"

            // 1. First login on current device with IP + GPS -> inserts one row and marks other device is_current=false (not revoked)
            val okFirst = SecurityAuthApi.registerDeviceLogin(
                context = context,
                accessTokenOverride = "jwt",
                userIdOverride = uid,
                includeLocation = true,
                baseUrlOverride = base,
                anonKeyOverride = "anon",
                fcmTokenOverride = "tok-device-1",
                ipGeoOverride = IpGeoInfo(ipAddress = "102.1.2.3", city = "Gaborone", country = "Botswana"),
                gpsOverride = GpsLocationDetails(
                    currentCity = "Serowe",
                    currentArea = "Central District",
                    currentCountry = "Botswana",
                    latitude = -22.388,
                    longitude = 26.711,
                    locationSource = "gps"
                )
            )
            assertTrue(okFirst)
            assertEquals(2, sessions.size)
            val currentRow = sessions.first { it["device_id"] == currentDevId }
            val otherRow = sessions.first { it["device_id"] == "other-device-id" }
            assertEquals("true", currentRow["is_current"])
            assertEquals("false", otherRow["is_current"])
            assertEquals("false", otherRow["is_revoked"])
            assertEquals("Serowe", currentRow["current_city"])
            assertEquals("Botswana", currentRow["current_country"])
            assertEquals("gps", currentRow["location_source"])
            assertNotEquals(null, currentRow["logged_in_at"])
            val originalLoggedInAt = currentRow["logged_in_at"]

            // 2. Second resume/relogin without GPS -> must PATCH existing row (still 2 rows) and MUST NOT overwrite Serowe or logged_in_at
            val okSecond = SecurityAuthApi.registerDeviceLogin(
                context = context,
                accessTokenOverride = "jwt",
                userIdOverride = uid,
                includeLocation = false,
                baseUrlOverride = base,
                anonKeyOverride = "anon",
                fcmTokenOverride = "tok-device-1-refreshed",
                ipGeoOverride = IpGeoInfo(ipAddress = null, city = "Unknown", country = ""),
                gpsOverride = null
            )
            assertTrue(okSecond)
            assertEquals(2, sessions.size)
            assertEquals("Serowe", currentRow["current_city"])
            assertEquals("Gaborone", currentRow["city"])
            assertEquals("Botswana", currentRow["country"])
            assertEquals("gps", currentRow["location_source"])
            assertEquals("tok-device-1-refreshed", currentRow["fcm_token"])
            assertEquals(originalLoggedInAt, currentRow["logged_in_at"])

            // 3. Explicit logout -> marks ONLY current device is_current=false
            val okLogout = SecurityAuthApi.markCurrentSessionLoggedOutLocally(
                context = context,
                userIdOverride = uid,
                accessTokenOverride = "jwt",
                baseUrlOverride = base,
                anonKeyOverride = "anon"
            )
            assertTrue(okLogout)
            assertEquals("false", currentRow["is_current"])
            assertEquals("false", currentRow["is_revoked"])
            assertNull(otherRow["revoked_at"])
        } finally {
            server.stop(0)
        }
    }
}
