package com.example.services

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.network.SupabaseClient
import com.example.recovery.PhoneRecoveryAlertManager
import com.example.recovery.PhoneRecoveryApi
import com.example.recovery.PhoneRecoveryFormatters
import com.example.recovery.PhoneRecoveryLocationHelper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground Location Service (`foregroundServiceType="location"`) that streams location
 * ONLY while an active `phone_recovery_sessions` row exists for the signed-in owner.
 *
 * Platform honesty:
 * - While running as a foreground service, updates continue when the screen locks or app is backgrounded.
 * - If the user only granted "While in use" (not "Allow all the time") and starts recovery while backgrounded,
 *   or if the OS/OEM force-kills the app process, Android stops location updates until app/service resumes.
 */
class PhoneRecoveryLocationService : Service() {

    companion object {
        private const val TAG = "PhoneRecoveryLocSvc"
        const val CHANNEL_RECOVERY_FG = "megachat_phone_recovery_fg"
        const val NOTIF_ID_FG = 94100
        const val ACTION_START_RECOVERY_SHARING = "com.example.ACTION_START_RECOVERY_SHARING"
        const val ACTION_STOP_RECOVERY_SHARING = "com.example.ACTION_STOP_RECOVERY_SHARING"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_OWNER_ID = "extra_owner_id"

        fun startSharing(context: Context, sessionId: String, ownerId: String) {
            val appCtx = context.applicationContext
            val hasLoc = PhoneRecoveryLocationHelper.hasForegroundLocationPermission(appCtx)
            if (!hasLoc) return
            val intent = Intent(appCtx, PhoneRecoveryLocationService::class.java).apply {
                action = ACTION_START_RECOVERY_SHARING
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_OWNER_ID, ownerId)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appCtx.startForegroundService(intent)
                } else {
                    appCtx.startService(intent)
                }
            }.onFailure { err ->
                Log.w(TAG, "Unable to start location foreground service: ${err.message}")
            }
        }

        fun stopSharing(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, PhoneRecoveryLocationService::class.java).apply {
                action = ACTION_STOP_RECOVERY_SHARING
            }
            runCatching { appCtx.startService(intent) }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var fusedClient: FusedLocationProviderClient? = null
    private var locationCallback: LocationCallback? = null
    private var monitorJob: Job? = null

    @Volatile
    private var activeSessionId: String = ""
    @Volatile
    private var activeOwnerId: String = ""
    @Volatile
    private var lastSentAtMs: Long = 0L
    @Volatile
    private var lastSentLat: Double = Double.NaN
    @Volatile
    private var lastSentLng: Double = Double.NaN

    override fun onCreate() {
        super.onCreate()
        ensureFgChannel()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
    }

    private fun ensureFgChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_RECOVERY_FG) == null) {
                val ch = NotificationChannel(
                    CHANNEL_RECOVERY_FG,
                    "Phone Recovery Active Session",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shown while an authorized trusted peep recovery session is sharing your phone's location"
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            9410,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, PhoneRecoveryLocationService::class.java).apply {
            action = ACTION_STOP_RECOVERY_SHARING
        }
        val stopPi = PendingIntent.getService(
            this,
            9411,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_RECOVERY_FG)
            .setSmallIcon(R.drawable.ic_notification_clean)
            .setContentTitle("Phone Recovery Active")
            .setContentText("Location sharing is ON for an active recovery session.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(0, "Stop", stopPi)
            .build()
    }

    private fun promoteForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val fgsType = if (hasFine || hasCoarse) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            }
            runCatching {
                startForeground(NOTIF_ID_FG, notification, fgsType)
            }.onFailure { err ->
                Log.w(TAG, "startForeground failed: ${err.message}")
            }
        } else {
            startForeground(NOTIF_ID_FG, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_RECOVERY_SHARING -> {
                val sidToStop = activeSessionId
                stopTrackingUpdates()
                if (sidToStop.isNotBlank()) {
                    serviceScope.launch {
                        runCatching { PhoneRecoveryApi.stopRecoveryRpc(sidToStop) }
                        PhoneRecoveryAlertManager.clearAllOnSessionEndOrLogout(applicationContext)
                        stopSelfCleanly()
                    }
                } else {
                    stopSelfCleanly()
                }
                return START_NOT_STICKY
            }

            ACTION_START_RECOVERY_SHARING -> {
                val sid = intent.getStringExtra(EXTRA_SESSION_ID).orEmpty().trim()
                val oid = intent.getStringExtra(EXTRA_OWNER_ID).orEmpty().trim()
                if (sid.isBlank() || oid.isBlank()) {
                    stopSelfCleanly()
                    return START_NOT_STICKY
                }
                promoteForeground()
                if (sid != activeSessionId || oid != activeOwnerId || locationCallback == null) {
                    activeSessionId = sid
                    activeOwnerId = oid
                    lastSentAtMs = 0L
                    lastSentLat = Double.NaN
                    lastSentLng = Double.NaN
                    startTrackingUpdates()
                }
                return START_NOT_STICKY
            }

            else -> {
                stopSelfCleanly()
                return START_NOT_STICKY
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startTrackingUpdates() {
        stopTrackingUpdates(keepSessionIds = true)
        if (!PhoneRecoveryLocationHelper.hasForegroundLocationPermission(this)) {
            stopSelfCleanly()
            return
        }

        // Send an immediate initial fix
        serviceScope.launch {
            runCatching {
                SupabaseClient.initSessionContext(applicationContext)
                val fix = PhoneRecoveryLocationHelper.captureSingleFix(applicationContext, allowCoarseFallback = true)
                if (fix != null) {
                    maybeUploadLocation(fix, force = true)
                }
            }
        }

        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val request = LocationRequest.Builder(
            if (hasFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            7_000L
        )
            .setMinUpdateIntervalMillis(5_000L)
            .setMaxUpdateDelayMillis(12_000L)
            .build()

        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                serviceScope.launch {
                    maybeUploadLocation(loc, force = false)
                }
            }
        }
        locationCallback = cb
        runCatching {
            fusedClient?.requestLocationUpdates(request, cb, Looper.getMainLooper())
        }.onFailure { err ->
            Log.w(TAG, "requestLocationUpdates failed: ${err.message}")
        }

        // Watchdog ensures we stop immediately if session is stopped/expired, owner switched, or recovery turned off
        monitorJob = serviceScope.launch {
            while (isActive) {
                delay(15_000L)
                val sid = activeSessionId
                val oid = activeOwnerId
                val currentUid = EncryptedPrefs(applicationContext).get("current_uid")?.trim().orEmpty()
                if (sid.isBlank() || oid.isBlank() || !oid.equals(currentUid, ignoreCase = true)) {
                    stopSelfCleanly()
                    break
                }
                val sess = PhoneRecoveryApi.fetchSessionById(sid).getOrNull()
                val settings = PhoneRecoveryApi.fetchSettings(oid).getOrNull()
                val expMs = PhoneRecoveryFormatters.parseIsoEpochMs(sess?.expiresAt)
                val expired = expMs > 0L && System.currentTimeMillis() > expMs
                val stillActive = sess != null && sess.status.equals("active", true) && !expired && (settings?.enabled == true)
                if (!stillActive) {
                    PhoneRecoveryAlertManager.clearAllOnSessionEndOrLogout(applicationContext)
                    stopSelfCleanly()
                    break
                }
                // Stationary keep-alive if 25s passed since last upload so friend map stays live (<60s offline threshold)
                if (System.currentTimeMillis() - lastSentAtMs >= 25_000L) {
                    val fix = PhoneRecoveryLocationHelper.captureSingleFix(applicationContext, allowCoarseFallback = true)
                    if (fix != null) {
                        maybeUploadLocation(fix, force = true)
                    }
                }
            }
        }
    }

    private suspend fun maybeUploadLocation(loc: Location, force: Boolean) {
        val sid = activeSessionId
        val oid = activeOwnerId
        if (sid.isBlank() || oid.isBlank()) return
        val currentUid = EncryptedPrefs(applicationContext).get("current_uid")?.trim().orEmpty()
        if (!oid.equals(currentUid, ignoreCase = true)) {
            stopSelfCleanly()
            return
        }

        val nowMs = System.currentTimeMillis()
        val elapsedMs = nowMs - lastSentAtMs
        val movedMeters = if (!lastSentLat.isNaN() && !lastSentLng.isNaN()) {
            PhoneRecoveryLocationHelper.haversineMeters(lastSentLat, lastSentLng, loc.latitude, loc.longitude)
        } else {
            Double.MAX_VALUE
        }
        // Throttle: min 7s elapsed AND moved >= 10m, OR 25s stationary keep-alive, OR initial fix
        val shouldSend = force ||
            lastSentAtMs == 0L ||
            (elapsedMs >= 7_000L && movedMeters >= 10.0) ||
            elapsedMs >= 25_000L

        if (!shouldSend) return

        val bearingVal = if (loc.hasBearing()) loc.bearing.toDouble() else null
        val speedVal = if (loc.hasSpeed()) loc.speed.toDouble() else null
        val accVal = if (loc.hasAccuracy()) loc.accuracy.toDouble() else null
        val battery = PhoneRecoveryLocationHelper.getBatteryPercent(applicationContext)

        PhoneRecoveryApi.sendOwnerLocationPoint(
            sessionId = sid,
            ownerId = oid,
            lat = loc.latitude,
            lng = loc.longitude,
            bearing = bearingVal,
            speed = speedVal,
            accuracy = accVal,
            battery = battery
        ).onSuccess {
            lastSentAtMs = nowMs
            lastSentLat = loc.latitude
            lastSentLng = loc.longitude
        }.onFailure { err ->
            Log.w(TAG, "sendOwnerLocationPoint error: ${err.message}")
        }
    }

    private fun stopTrackingUpdates(keepSessionIds: Boolean = false) {
        monitorJob?.cancel()
        monitorJob = null
        locationCallback?.let { cb ->
            runCatching { fusedClient?.removeLocationUpdates(cb) }
        }
        locationCallback = null
        if (!keepSessionIds) {
            activeSessionId = ""
            activeOwnerId = ""
        }
    }

    private fun stopSelfCleanly() {
        stopTrackingUpdates()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { stopForeground(true) }
        }
        stopSelf()
    }

    override fun onDestroy() {
        stopTrackingUpdates()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
