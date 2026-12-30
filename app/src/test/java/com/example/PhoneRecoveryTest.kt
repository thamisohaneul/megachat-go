package com.example

import com.example.recovery.PhoneRecoveryFormatters
import com.example.recovery.PhoneRecoveryLocationHelper
import com.example.recovery.RecoveryMapMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneRecoveryTest {

    @Test
    fun weakPinValidation_blocksRepeatingSequentialAndCommonPins() {
        val weakSamples = listOf(
            "000000", "111111", "222222", "123456", "654321",
            "012345", "543210", "121212", "112233", "999999",
            "12345", "1234567", "12ab56", ""
        )
        weakSamples.forEach { pin ->
            assertTrue("Expected weak pin to be rejected: $pin", PhoneRecoveryFormatters.isWeakPin(pin))
        }

        val strongSamples = listOf("482917", "904153", "738291", "258147")
        strongSamples.forEach { pin ->
            assertFalse("Expected strong pin to be accepted: $pin", PhoneRecoveryFormatters.isWeakPin(pin))
        }
    }

    @Test
    fun bearingAndSpeedFormatting_returnsCompassDirectionsAndKmh() {
        assertEquals("0° N", PhoneRecoveryFormatters.formatBearingDisplay(0.0))
        assertEquals("45° NE", PhoneRecoveryFormatters.formatBearingDisplay(45.0))
        assertEquals("90° E", PhoneRecoveryFormatters.formatBearingDisplay(90.0))
        assertEquals("225° SW", PhoneRecoveryFormatters.formatBearingDisplay(225.0))
        assertEquals("315° NW", PhoneRecoveryFormatters.formatBearingDisplay(-45.0))
        assertEquals("--", PhoneRecoveryFormatters.formatBearingDisplay(null))

        assertEquals("0 km/h", PhoneRecoveryFormatters.formatSpeedKmh(null))
        assertEquals("36 km/h", PhoneRecoveryFormatters.formatSpeedKmh(10.0))
        assertEquals("14 m", PhoneRecoveryFormatters.formatAccuracyMeters(13.8))
    }

    @Test
    fun clipboardText_matchesExactStructuredFormat() {
        val text = PhoneRecoveryFormatters.formatCoordinatesClipboardText(
            ownerName = "Lesego",
            bigPlace = "Block 8, Gaborone",
            subPlace = "Botswana",
            lat = -24.628200,
            lng = 25.923100,
            bearingDeg = 180.0,
            speedMps = 5.0,
            accuracyM = 12.0,
            lastSeenDisplay = "now"
        )
        val lines = text.lines()
        assertEquals("Lesego's phone location", lines[0])
        assertEquals("Block 8, Gaborone", lines[1])
        assertEquals("Botswana", lines[2])
        assertEquals("Latitude: -24.628200, Longitude: 25.923100", lines[3])
        assertEquals("Bearing: 180° S, Speed: 18 km/h, Accuracy: 12m", lines[4])
        assertEquals("Last seen: now", lines[5])
        assertEquals("Map: https://maps.google.com/?q=-24.628200,25.923100", lines[6])
    }

    @Test
    fun mapModesAndHaversineDistance_behavePredictably() {
        assertEquals(RecoveryMapMode.MEGACHAT, RecoveryMapMode.fromKey(null))
        assertEquals(RecoveryMapMode.STANDARD, RecoveryMapMode.fromKey("standard"))
        assertEquals(RecoveryMapMode.SATELLITE, RecoveryMapMode.fromKey("satellite"))
        assertEquals(RecoveryMapMode.HYBRID, RecoveryMapMode.fromKey("hybrid"))
        assertEquals(RecoveryMapMode.TERRAIN, RecoveryMapMode.fromKey("terrain"))

        assertTrue(RecoveryMapMode.MEGACHAT.supports3DBuildings)
        assertTrue(RecoveryMapMode.STANDARD.supports3DBuildings)
        assertFalse(RecoveryMapMode.SATELLITE.supports3DBuildings)
        assertFalse(RecoveryMapMode.HYBRID.supports3DBuildings)
        assertFalse(RecoveryMapMode.TERRAIN.supports3DBuildings)

        // Approximate 111.19 km per 1 degree latitude
        val distMeters = PhoneRecoveryLocationHelper.haversineMeters(-24.0, 25.0, -25.0, 25.0)
        assertTrue("Expected ~111km between 1 deg lat points, got $distMeters", distMeters in 110_000.0..112_500.0)
    }
}
