package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.services.CallFloatingOverlayService
import com.example.services.CallOverlayBridge
import com.example.services.NotificationForegroundService
import com.example.ui.components.MegaCallNotificationHelper
import com.megachatgo.data.EncryptedPrefs

/**
 * Centralized, idempotent coordinator for call audio focus, routing, hardware volume stream
 * restoration, ongoing notifications, and floating overlay cleanup.
 */
object CallAudioCleanupHelper {
    private const val TAG = "CallAudioCleanup"

    const val PREF_ACTIVE_CALL_ID = "active_call_id"
    const val PREF_ACTIVE_CALL_ROOM = "active_call_room"
    const val PREF_ACTIVE_CALL_PEER_ID = "active_call_peer_id"
    const val PREF_ACTIVE_CALL_PEER_NAME = "active_call_peer_name"
    const val PREF_ACTIVE_CALL_IS_VIDEO = "active_call_is_video"
    const val PREF_ACTIVE_CALL_START_MS = "active_call_start_ms"

    @Volatile
    var isCallAudioActive: Boolean = false
        private set

    @Volatile
    private var activeFocusRequest: AudioFocusRequest? = null

    @Suppress("DEPRECATION")
    private val legacyFocusListener = AudioManager.OnAudioFocusChangeListener { }

    private val mainHandler = Handler(Looper.getMainLooper())

    @Synchronized
    fun acquireCallAudioFocus(context: Context) {
        val appContext = context.applicationContext
        isCallAudioActive = true
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val existing = activeFocusRequest
                if (existing == null) {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                    val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(attrs)
                        .setAcceptsDelayedFocusGain(false)
                        .build()
                    activeFocusRequest = req
                    am.requestAudioFocus(req)
                } else {
                    am.requestAudioFocus(existing)
                }
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    legacyFocusListener,
                    AudioManager.STREAM_VOICE_CALL,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        }.onFailure { e ->
            Log.w(TAG, "acquireCallAudioFocus failed: ${e.message}")
        }
    }

    fun persistActiveCallSnapshot(
        context: Context,
        callId: String,
        roomName: String,
        peerId: String,
        peerName: String,
        isVideo: Boolean,
        connectedStartEpochMs: Long = 0L
    ) {
        runCatching {
            val prefs = EncryptedPrefs(context.applicationContext)
            if (callId.isNotBlank()) prefs.save(PREF_ACTIVE_CALL_ID, callId)
            if (roomName.isNotBlank()) prefs.save(PREF_ACTIVE_CALL_ROOM, roomName)
            if (peerId.isNotBlank()) prefs.save(PREF_ACTIVE_CALL_PEER_ID, peerId)
            if (peerName.isNotBlank()) prefs.save(PREF_ACTIVE_CALL_PEER_NAME, peerName)
            prefs.save(PREF_ACTIVE_CALL_IS_VIDEO, isVideo.toString())
            if (connectedStartEpochMs > 0L) {
                prefs.save(PREF_ACTIVE_CALL_START_MS, connectedStartEpochMs.toString())
            }
        }
    }

    fun clearActiveCallSnapshot(context: Context) {
        runCatching {
            val prefs = EncryptedPrefs(context.applicationContext)
            prefs.remove(PREF_ACTIVE_CALL_ID)
            prefs.remove(PREF_ACTIVE_CALL_ROOM)
            prefs.remove(PREF_ACTIVE_CALL_PEER_ID)
            prefs.remove(PREF_ACTIVE_CALL_PEER_NAME)
            prefs.remove(PREF_ACTIVE_CALL_IS_VIDEO)
            prefs.remove(PREF_ACTIVE_CALL_START_MS)
        }
    }

    fun cancelAllVibrations(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.cancel()
            } else {
                @Suppress("DEPRECATION")
                val v = appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                v?.cancel()
            }
        }
    }

    /**
     * Releases audio focus, Bluetooth SCO, communication device routing, speakerphone,
     * vibration, and forces AudioManager back to MODE_NORMAL so hardware volume keys
     * immediately return to normal media/ringtone stream.
     */
    @Synchronized
    fun resetSystemAudioState(
        context: Context,
        scheduleDelayedSafetyReset: Boolean = true
    ) {
        val appContext = context.applicationContext
        isCallAudioActive = false
        WhatsAppCallAudioHelper.stopOutgoingRinging()
        CallRingtoneController.stop()
        cancelAllVibrations(appContext)
        applyAudioManagerNormalReset(appContext)

        if (scheduleDelayedSafetyReset) {
            mainHandler.postDelayed({
                if (!isCallAudioActive) {
                    applyAudioManagerNormalReset(appContext)
                }
            }, 420L)
        }
    }

    private fun applyAudioManagerNormalReset(appContext: Context) {
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activeFocusRequest?.let { req ->
                    am.abandonAudioFocusRequest(req)
                }
                activeFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(legacyFocusListener)
            }
        }
        runCatching {
            @Suppress("DEPRECATION")
            am.stopBluetoothSco()
            @Suppress("DEPRECATION")
            am.isBluetoothScoOn = false
        }
        runCatching {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { am.clearCommunicationDevice() }
        }
        runCatching {
            am.mode = AudioManager.MODE_NORMAL
        }
    }

    /**
     * Full idempotent call teardown: clears notifications, stops foreground service and
     * floating overlay, resets CallOverlayBridge, and restores normal system audio.
     */
    fun cleanupCallResources(
        context: Context,
        callId: String = "",
        roomName: String = ""
    ) {
        val appContext = context.applicationContext
        clearActiveCallSnapshot(appContext)
        CallOverlayBridge.updateState(null, null, null, null)
        CallFloatingOverlayService.hideOverlay(appContext)
        NotificationForegroundService.stopCallForeground(appContext)
        MegaCallNotificationHelper.cancelOngoingCallNotification(appContext)
        MegaCallNotificationHelper.cancelIncomingCallNotification(
            context = appContext,
            callId = callId,
            roomName = roomName
        )
        resetSystemAudioState(appContext, scheduleDelayedSafetyReset = true)
    }
}
