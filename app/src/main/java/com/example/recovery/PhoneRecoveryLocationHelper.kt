package com.example.recovery

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object PhoneRecoveryLocationHelper {
    private val callbackExecutor = Executors.newSingleThreadExecutor()

    @Volatile
    private var cachedLat: Double = Double.NaN
    @Volatile
    private var cachedLng: Double = Double.NaN
    @Volatile
    private var cachedAtMs: Long = 0L
    @Volatile
    private var cachedPlace: ReverseGeocodePlace? = null

    fun hasForegroundLocationPermission(context: Context): Boolean {
        val appCtx = context.applicationContext
        val fine = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasBackgroundLocationPermission(context: Context): Boolean {
        if (!hasForegroundLocationPermission(context)) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context.applicationContext,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getPermissionState(context: Context): RecoveryLocationPermissionState {
        val hasFg = hasForegroundLocationPermission(context)
        if (hasFg) {
            return if (hasBackgroundLocationPermission(context)) {
                RecoveryLocationPermissionState.ALWAYS
            } else {
                RecoveryLocationPermissionState.WHILE_IN_USE
            }
        }
        return if (PhoneRecoveryApi.hasAskedLocationPermissionBefore(context)) {
            RecoveryLocationPermissionState.DENIED
        } else {
            RecoveryLocationPermissionState.NOT_ASKED
        }
    }

    fun getBatteryPercent(context: Context): Int? {
        return runCatching {
            val bm = context.applicationContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val prop = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (prop != null && prop in 0..100) return@runCatching prop
            val intent = context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else null
        }.getOrNull()
    }

    fun isGpsOrNetworkEnabled(context: Context): Boolean {
        val lm = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lm.isProviderEnabled(LocationManager.FUSED_PROVIDER))
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    suspend fun captureSingleFix(context: Context, allowCoarseFallback: Boolean = false): Location? = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!hasForegroundLocationPermission(appCtx)) return@withContext null

        // 1. Try FusedLocationProviderClient first
        val fusedLoc = withTimeoutOrNull(7500L) {
            suspendCancellableCoroutine<Location?> { cont ->
                runCatching {
                    val client = LocationServices.getFusedLocationProviderClient(appCtx)
                    val cts = CancellationTokenSource()
                    cont.invokeOnCancellation { runCatching { cts.cancel() } }
                    val priority = if (ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        Priority.PRIORITY_HIGH_ACCURACY
                    } else {
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY
                    }
                    client.getCurrentLocation(priority, cts.token)
                        .addOnSuccessListener { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
        if (fusedLoc != null) return@withContext fusedLoc

        // 2. Fallback to Android LocationManager
        val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@withContext null
        val hasFine = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val providers = buildList {
            if (hasFine && runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            for (provider in providers) {
                val fresh = withTimeoutOrNull(5000L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val cancelSignal = CancellationSignal()
                        cont.invokeOnCancellation { runCatching { cancelSignal.cancel() } }
                        runCatching {
                            lm.getCurrentLocation(provider, cancelSignal, callbackExecutor) { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (fresh != null) return@withContext fresh
            }
        } else {
            val primary = providers.firstOrNull()
            if (primary != null) {
                val single = withTimeoutOrNull(5000L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val listener = object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                runCatching { lm.removeUpdates(this) }
                                if (cont.isActive) cont.resume(location)
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                            override fun onProviderEnabled(provider: String) {}
                            override fun onProviderDisabled(provider: String) {}
                        }
                        cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
                        runCatching {
                            @Suppress("DEPRECATION")
                            lm.requestSingleUpdate(primary, listener, Looper.getMainLooper())
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (single != null) return@withContext single
            }
        }

        if (allowCoarseFallback) {
            val lastProviders = buildList {
                if (hasFine) add(LocationManager.GPS_PROVIDER)
                add(LocationManager.NETWORK_PROVIDER)
                add(LocationManager.PASSIVE_PROVIDER)
            }
            return@withContext lastProviders.mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }.maxByOrNull { it.time }
        }
        null
    }

    /**
     * Reverse geocodes coordinates with caching + move/time throttling (25m OR 60s).
     * Never returns a fake place name if Geocoder fails or is unavailable.
     */
    suspend fun reverseGeocode(
        context: Context,
        lat: Double,
        lng: Double,
        forceRefresh: Boolean = false
    ): ReverseGeocodePlace = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val prev = cachedPlace
        if (!forceRefresh && prev != null && !prev.unavailable && !cachedLat.isNaN() && !cachedLng.isNaN()) {
            val movedMeters = haversineMeters(cachedLat, cachedLng, lat, lng)
            val ageMs = nowMs - cachedAtMs
            if (movedMeters < 25.0 && ageMs < 60_000L) {
                return@withContext prev
            }
        }

        val appCtx = context.applicationContext
        if (!Geocoder.isPresent()) {
            return@withContext ReverseGeocodePlace(
                bigPlace = "Place name unavailable",
                subPlace = "",
                unavailable = true
            )
        }
        val geocoder = Geocoder(appCtx, Locale.getDefault())
        val addr: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(4500L) {
                suspendCancellableCoroutine<Address?> { cont ->
                    runCatching {
                        geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }
                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            withTimeoutOrNull(4500L) {
                runCatching {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                }.getOrNull()
            }
        }

        val formatted = formatAddress(addr)
        if (!formatted.unavailable) {
            cachedLat = lat
            cachedLng = lng
            cachedAtMs = nowMs
            cachedPlace = formatted
        }
        formatted
    }

    private fun formatAddress(addr: Address?): ReverseGeocodePlace {
        if (addr == null) {
            return ReverseGeocodePlace("Place name unavailable", "", unavailable = true)
        }
        fun clean(raw: String?): String? =
            raw?.trim()?.takeIf { it.isNotBlank() && !it.equals("null", true) && !it.equals("Unnamed Road", true) }

        val locality = clean(addr.locality) ?: clean(addr.subAdminArea)
        val district = clean(addr.subAdminArea)?.takeIf { !it.equals(locality, ignoreCase = true) }
            ?: clean(addr.adminArea)?.takeIf { !it.equals(locality, ignoreCase = true) }
        val country = clean(addr.countryName)

        val bigParts = listOfNotNull(locality, district, country).distinct()
        if (bigParts.isEmpty()) {
            return ReverseGeocodePlace("Place name unavailable", "", unavailable = true)
        }

        val subLocality = clean(addr.subLocality)
        val thoroughfare = clean(addr.thoroughfare)
        val feature = clean(addr.featureName)?.takeIf {
            !it.equals(locality, ignoreCase = true) &&
                !it.equals(thoroughfare, ignoreCase = true) &&
                it.length > 2 &&
                !it.all { ch -> ch.isDigit() }
        }
        val subParts = buildList {
            if (feature != null) add("Near $feature")
            if (subLocality != null && !subLocality.equals(locality, ignoreCase = true)) add(subLocality)
            if (thoroughfare != null) add(thoroughfare)
        }.distinct()

        return ReverseGeocodePlace(
            bigPlace = bigParts.joinToString(", "),
            subPlace = subParts.joinToString(", "),
            unavailable = false
        )
    }

    fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
