package com.example

import com.example.orbit.OrbitApi
import com.example.orbit.OrbitMediaMetadata
import com.example.orbit.OrbitMediaSearchApi
import com.example.orbit.normalizeIntSeconds
import com.example.orbit.normalizeIntSecondsFromMs
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbitDurationNormalizeTest {

    @Test
    fun `normalizeIntSeconds handles floats ints strings nulls and invalid values`() {
        assertEquals(125, normalizeIntSeconds(125.0))
        assertEquals(125, normalizeIntSeconds(125))
        assertEquals(125, normalizeIntSeconds(125.4))
        assertEquals(126, normalizeIntSeconds(125.6))
        assertEquals(125, normalizeIntSeconds("125.0"))
        assertEquals(125, normalizeIntSeconds("125"))
        assertEquals(126, normalizeIntSeconds(" 125.5 "))
        assertEquals(0, normalizeIntSeconds(0.0))

        assertNull(normalizeIntSeconds(null as Number?))
        assertNull(normalizeIntSeconds(null as String?))
        assertNull(normalizeIntSeconds(""))
        assertNull(normalizeIntSeconds("abc"))
        assertNull(normalizeIntSeconds(-1.0))
        assertNull(normalizeIntSeconds("-125.0"))
        assertNull(normalizeIntSeconds(Double.NaN))
        assertNull(normalizeIntSeconds(Double.POSITIVE_INFINITY))
        assertNull(normalizeIntSeconds(Double.MAX_VALUE))
    }

    @Test
    fun `normalizeIntSecondsFromMs converts milliseconds cleanly`() {
        assertEquals(125, normalizeIntSecondsFromMs(125_000L))
        assertEquals(126, normalizeIntSecondsFromMs(125_600L))
        assertNull(normalizeIntSecondsFromMs(-500L))
        assertNull(normalizeIntSecondsFromMs(null))
    }

    @Test
    fun `parseIso8601DurationSeconds parses PT2M5S as integer 125`() {
        assertEquals(125, OrbitMediaSearchApi.parseIso8601DurationSeconds("PT2M5S"))
        assertEquals(3725, OrbitMediaSearchApi.parseIso8601DurationSeconds("PT1H2M5S"))
        assertEquals(45, OrbitMediaSearchApi.parseIso8601DurationSeconds("PT45S"))
        assertNull(OrbitMediaSearchApi.parseIso8601DurationSeconds(""))
        assertNull(OrbitMediaSearchApi.parseIso8601DurationSeconds(null))
    }

    @Test
    fun `user_media_library payload serializes Saudades 2_05 duration as JSON integer 125`() {
        val meta = OrbitMediaMetadata(
            url = "https://www.youtube.com/watch?v=saudades123",
            source = "youtube",
            title = "Saudades",
            artist = "Artist",
            externalId = "saudades123",
            thumbnailUrl = "https://i.ytimg.com/vi/saudades123/hqdefault.jpg",
            durationSeconds = 125.0
        )
        val payload = OrbitApi.buildUserLibraryPayload("11111111-1111-1111-1111-111111111111", meta)
        val rawJson = payload.toString()
        assertTrue("Expected integer duration_seconds:125 in $rawJson", rawJson.contains("\"duration_seconds\":125"))
        assertFalse("Must not emit float 125.0 in $rawJson", rawJson.contains("125.0"))
        assertEquals(125, payload["duration_seconds"]?.jsonPrimitive?.int)
    }

    @Test
    fun `user_media_library payload omits invalid or null duration_seconds`() {
        val meta = OrbitMediaMetadata(
            url = "https://www.youtube.com/watch?v=test",
            source = "youtube",
            title = "No Duration",
            externalId = "test",
            durationSeconds = Double.NaN
        )
        val payload = OrbitApi.buildUserLibraryPayload("11111111-1111-1111-1111-111111111111", meta)
        assertFalse(payload.containsKey("duration_seconds"))
    }
}
