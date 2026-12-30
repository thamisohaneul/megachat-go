package com.example.recovery

import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class RecoveryLocationPermissionState(val label: String) {
    ALWAYS("Always (Allow all the time)"),
    WHILE_IN_USE("While in use"),
    DENIED("Denied"),
    NOT_ASKED("Not asked")
}

enum class RecoveryMapMode(
    val key: String,
    val title: String,
    val subtitle: String,
    val supports3DBuildings: Boolean
) {
    MEGACHAT("megachat", "MegaChat", "Purple planet theme (day & night)", true),
    STANDARD("standard", "Standard", "Clean street & town vector map", true),
    SATELLITE("satellite", "Satellite", "Real aerial imagery", false),
    HYBRID("hybrid", "Hybrid", "Satellite imagery + street & place labels", false),
    TERRAIN("terrain", "Terrain", "Topographic elevation & contours", false);

    companion object {
        fun fromKey(raw: String?): RecoveryMapMode =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: MEGACHAT
    }
}

@Serializable
data class PhoneRecoverySettings(
    val userId: String = "",
    val enabled: Boolean = false,
    val lastTestAt: String? = null
)

@Serializable
data class PhoneRecoveryTrustedRow(
    val ownerId: String = "",
    val trustedId: String = ""
)

@Serializable
data class PhoneRecoverySession(
    val id: String = "",
    val ownerId: String = "",
    val startedBy: String = "",
    val status: String = "active",
    val startedAt: String? = null,
    val expiresAt: String? = null,
    val stoppedAt: String? = null,
    val lastLat: Double? = null,
    val lastLng: Double? = null,
    val lastBearing: Double? = null,
    val lastSpeed: Double? = null,
    val lastAccuracy: Double? = null,
    val lastBattery: Int? = null,
    val lastSeenAt: String? = null
)

@Serializable
data class PhoneRecoveryLocationPoint(
    val id: String = "",
    val sessionId: String = "",
    val ownerId: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val bearing: Double? = null,
    val speed: Double? = null,
    val accuracy: Double? = null,
    val battery: Int? = null,
    val recordedAt: String? = null
)

@Serializable
data class PhoneRecoveryCommand(
    val id: String = "",
    val sessionId: String = "",
    val ownerId: String = "",
    val createdBy: String = "",
    val type: String = "",
    val message: String? = null,
    val callNumber: String? = null,
    val status: String = "pending",
    val createdAt: String? = null
)

data class ReverseGeocodePlace(
    val bigPlace: String,
    val subPlace: String,
    val unavailable: Boolean = false
)

data class TrustedOwnerItem(
    val ownerId: String,
    val fullName: String,
    val handle: String,
    val avatarUrl: String,
    val hasActiveSession: Boolean = false
)

data class TrustedPeepCandidate(
    val userId: String,
    val fullName: String,
    val handle: String,
    val avatarUrl: String,
    val isTrusted: Boolean
)

data class RecoveryTestResult(
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Float,
    val batteryPercent: Int?,
    val capturedAtIso: String,
    val capturedAtDisplay: String,
    val place: ReverseGeocodePlace
)

object PhoneRecoveryFormatters {
    private val weakPins = setOf(
        "000000", "111111", "222222", "333333", "444444",
        "555555", "666666", "777777", "888888", "999999",
        "123456", "654321", "012345", "543210", "121212", "112233"
    )

    fun isWeakPin(pin: String): Boolean {
        val clean = pin.trim()
        if (clean.length != 6 || !clean.all { it.isDigit() }) return true
        if (clean in weakPins) return true
        if (clean.toSet().size == 1) return true
        val digits = clean.map { it.digitToInt() }
        val isAsc = (0 until 5).all { digits[it + 1] - digits[it] == 1 }
        val isDesc = (0 until 5).all { digits[it] - digits[it + 1] == 1 }
        return isAsc || isDesc
    }

    fun compassDirection(bearingDeg: Double?): String {
        if (bearingDeg == null || bearingDeg.isNaN()) return ""
        val norm = ((bearingDeg % 360.0) + 360.0) % 360.0
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = ((norm + 22.5) / 45.0).toInt() % 8
        return dirs[idx]
    }

    fun formatBearingDisplay(bearingDeg: Double?): String {
        if (bearingDeg == null || bearingDeg.isNaN()) return "--"
        val norm = (((bearingDeg % 360.0) + 360.0) % 360.0).roundToInt()
        return "$norm° ${compassDirection(bearingDeg)}"
    }

    fun formatSpeedKmh(speedMetersPerSec: Double?): String {
        if (speedMetersPerSec == null || speedMetersPerSec.isNaN() || speedMetersPerSec < 0.0) return "0 km/h"
        val kmh = (speedMetersPerSec * 3.6).roundToInt()
        return "$kmh km/h"
    }

    fun formatAccuracyMeters(accuracyMeters: Double?): String {
        if (accuracyMeters == null || accuracyMeters.isNaN() || accuracyMeters <= 0.0) return "--"
        return "${accuracyMeters.roundToInt()} m"
    }

    fun parseIsoEpochMs(rawIso: String?): Long {
        val clean = rawIso?.trim().orEmpty()
        if (clean.isBlank()) return 0L
        return runCatching { Instant.parse(clean).toEpochMilli() }.getOrElse { 0L }
    }

    fun formatRelativeTime(rawIso: String?, nowMs: Long = System.currentTimeMillis()): String {
        val epochMs = parseIsoEpochMs(rawIso)
        if (epochMs <= 0L) return "Never"
        val diffSec = ((nowMs - epochMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 12L -> "now"
            diffSec < 60L -> "${diffSec}s ago"
            diffSec < 3600L -> "${diffSec / 60L}m ago"
            diffSec < 86_400L -> "${diffSec / 3600L}h ago"
            else -> SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(epochMs))
        }
    }

    fun formatTimestampReadable(rawIso: String?): String {
        val epochMs = parseIsoEpochMs(rawIso)
        if (epochMs <= 0L) return "Never"
        return SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(epochMs))
    }

    fun formatCoordinatesClipboardText(
        ownerName: String,
        bigPlace: String,
        subPlace: String,
        lat: Double,
        lng: Double,
        bearingDeg: Double?,
        speedMps: Double?,
        accuracyM: Double?,
        lastSeenDisplay: String
    ): String {
        val latStr = String.format(Locale.US, "%.6f", lat)
        val lngStr = String.format(Locale.US, "%.6f", lng)
        val bearingPart = if (bearingDeg != null && !bearingDeg.isNaN()) {
            val deg = (((bearingDeg % 360.0) + 360.0) % 360.0).roundToInt()
            "$deg° ${compassDirection(bearingDeg)}"
        } else {
            "--"
        }
        val kmh = if (speedMps != null && !speedMps.isNaN() && speedMps >= 0.0) {
            "${(speedMps * 3.6).roundToInt()} km/h"
        } else {
            "0 km/h"
        }
        val acc = if (accuracyM != null && !accuracyM.isNaN() && accuracyM > 0.0) {
            "${accuracyM.roundToInt()}m"
        } else {
            "--"
        }
        val safePlace = bigPlace.ifBlank { "Place name unavailable" }
        val lines = mutableListOf(
            "${ownerName.ifBlank { "Owner" }}'s phone location",
            safePlace
        )
        if (subPlace.isNotBlank()) {
            lines.add(subPlace)
        }
        lines.add("Latitude: $latStr, Longitude: $lngStr")
        lines.add("Bearing: $bearingPart, Speed: $kmh, Accuracy: $acc")
        lines.add("Last seen: ${lastSeenDisplay.ifBlank { "now" }}")
        lines.add("Map: https://maps.google.com/?q=$latStr,$lngStr")
        return lines.joinToString("\n")
    }
}
