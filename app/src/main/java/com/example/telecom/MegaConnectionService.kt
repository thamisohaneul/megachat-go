package com.example.telecom

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.Connection
import android.telecom.ConnectionRequest
import android.telecom.ConnectionService
import android.telecom.DisconnectCause
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.IncomingCallActivity
import com.example.MainActivity
import com.example.audio.CallRingtoneController
import com.example.ui.components.CallActionEventBus
import com.example.ui.components.CallIntentAction
import com.example.ui.components.MegaCallNotificationHelper
import com.example.ui.components.ringingCallIds
import java.util.concurrent.ConcurrentHashMap

/**
 * Self-managed Android ConnectionService + TelecomManager coordinator so MegaChat Go
 * incoming voice & video calls behave like first-class system calls across lock screen,
 * closed/killed states, background, and foreground.
 */
object MegaCallTelecomManager {
    private const val TAG = "MegaCallTelecom"
    private const val ACCOUNT_ID = "megachat_go_voip_account"

    private val activeConnections = ConcurrentHashMap<String, MegaCallConnection>()
    private val recentIncomingTimestamps = ConcurrentHashMap<String, Long>()

    @Volatile
    private var accountRegistered = false

    fun getPhoneAccountHandle(context: Context): PhoneAccountHandle {
        val appContext = context.applicationContext
        val component = android.content.ComponentName(appContext, MegaConnectionService::class.java)
        return PhoneAccountHandle(component, ACCOUNT_ID)
    }

    fun ensurePhoneAccountRegistered(context: Context): PhoneAccountHandle? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val appContext = context.applicationContext
        val tm = appContext.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager ?: return null
        val handle = getPhoneAccountHandle(appContext)
        if (!accountRegistered) {
            runCatching {
                val account = PhoneAccount.builder(handle, "MegaChat Go")
                    .setCapabilities(
                        PhoneAccount.CAPABILITY_SELF_MANAGED or
                            PhoneAccount.CAPABILITY_SUPPORTS_VIDEO_CALLING or
                            PhoneAccount.CAPABILITY_VIDEO_CALLING
                    )
                    .setSupportedUriSchemes(listOf(PhoneAccount.SCHEME_SIP, PhoneAccount.SCHEME_TEL))
                    .build()
                tm.registerPhoneAccount(account)
                accountRegistered = true
            }.onFailure { e ->
                Log.w(TAG, "registerPhoneAccount skipped: ${e.message}")
            }
        }
        return handle
    }

    internal fun registerConnection(key: String, connection: MegaCallConnection) {
        if (key.isNotBlank()) activeConnections[key] = connection
    }

    internal fun unregisterConnection(key: String) {
        if (key.isNotBlank()) activeConnections.remove(key)
    }

    /**
     * Entry point invoked from FCM (closed/killed/background) or Realtime listener.
     * Deduplicates duplicate pushes, starts ringtone + vibration, registers Telecom
     * ConnectionService incoming call, posts Full-Screen CallStyle notification, and
     * launches IncomingCallActivity over the lock screen.
     */
    fun handleIncomingPushCall(
        context: Context,
        callId: String,
        callerId: String,
        callerName: String,
        callerAvatar: String,
        callType: String,
        roomName: String,
        action1: String = "Accept",
        action2: String = "Decline"
    ) {
        val appContext = context.applicationContext
        val cleanCallId = callId.trim()
        val cleanRoomName = roomName.trim()
        val callKey = cleanCallId.ifBlank { cleanRoomName }
        if (callKey.isBlank()) return

        synchronized(ringingCallIds) {
            if (ringingCallIds.contains(callKey) ||
                (cleanCallId.isNotBlank() && ringingCallIds.contains(cleanCallId)) ||
                (cleanRoomName.isNotBlank() && ringingCallIds.contains(cleanRoomName))
            ) {
                Log.d(TAG, "Duplicate call blocked: $callKey")
                return
            }
            ringingCallIds.add(callKey)
            if (cleanCallId.isNotBlank()) ringingCallIds.add(cleanCallId)
            if (cleanRoomName.isNotBlank()) ringingCallIds.add(cleanRoomName)
        }
        recentIncomingTimestamps[callKey] = System.currentTimeMillis()

        val safeName = callerName.ifBlank { "Incoming Call" }
        val safeAction1 = action1.trim().ifBlank { "Accept" }
        val safeAction2 = action2.trim().ifBlank { "Decline" }
        val isVideo = callType.contains("video", ignoreCase = true)

        // Notification channel ("megachat_calls") plays the single default ringtone.
        MegaCallNotificationHelper.showIncomingCallNotification(
            context = appContext,
            callId = callId,
            callerId = callerId,
            callerName = safeName,
            callerAvatar = callerAvatar,
            callType = callType,
            roomName = roomName,
            action1 = safeAction1,
            action2 = safeAction2
        )

        // 3. Start 30-second missed call timeout (survives closed/killed app)
        IncomingCallTimeoutCoordinator.startIncomingTimeout(
            context = appContext,
            callId = callId,
            callerId = callerId,
            callerName = safeName,
            callerAvatar = callerAvatar,
            isVideo = isVideo,
            roomName = roomName
        )

        // 4. Emit to any live ViewModel / UI listener
        CallActionEventBus.emit(
            CallIntentAction.ShowIncoming(
                callId = callId,
                roomName = roomName,
                callerId = callerId,
                callerName = safeName,
                callerAvatar = callerAvatar,
                callType = callType,
                action1 = safeAction1,
                action2 = safeAction2
            )
        )

        // 5. Register with Android Telecom ConnectionService for system-level call integration
        var telecomAccepted = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val tm = appContext.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                val handle = ensurePhoneAccountRegistered(appContext)
                if (tm != null && handle != null) {
                    val uri = Uri.fromParts(PhoneAccount.SCHEME_SIP, callerId.ifBlank { safeName }, null)
                    val extras = Bundle().apply {
                        putParcelable(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS, uri)
                        putInt(
                            TelecomManager.EXTRA_INCOMING_VIDEO_STATE,
                            if (isVideo) VideoProfile.STATE_BIDIRECTIONAL else VideoProfile.STATE_AUDIO_ONLY
                        )
                        putString("call_id", callId)
                        putString("caller_id", callerId)
                        putString("caller_name", safeName)
                        putString("caller_avatar", callerAvatar)
                        putString("call_type", callType)
                        putString("room_name", roomName)
                        putString("action_1", safeAction1)
                        putString("action_2", safeAction2)
                    }
                    tm.addNewIncomingCall(handle, extras)
                    telecomAccepted = true
                }
            }.onFailure { e ->
                Log.w(TAG, "addNewIncomingCall fallback to direct UI: ${e.message}")
            }
        }

        // 6. Launch Full-Screen IncomingCallActivity (works on lock screen / unlocked / fallback)
        if (!telecomAccepted) {
            launchIncomingCallUi(
                context = appContext,
                callId = callId,
                callerId = callerId,
                callerName = safeName,
                callerAvatar = callerAvatar,
                callType = callType,
                roomName = roomName,
                action1 = safeAction1,
                action2 = safeAction2
            )
        }
    }

    fun launchIncomingCallUi(
        context: Context,
        callId: String,
        callerId: String,
        callerName: String,
        callerAvatar: String,
        callType: String,
        roomName: String,
        action1: String = "Accept",
        action2: String = "Decline"
    ) {
        val appContext = context.applicationContext
        val intent = IncomingCallActivity.createIntent(
            context = appContext,
            callId = callId,
            callerId = callerId,
            callerName = callerName,
            callerAvatar = callerAvatar,
            callType = callType,
            roomName = roomName,
            action1 = action1,
            action2 = action2
        )
        runCatching {
            appContext.startActivity(intent)
        }.onFailure { e ->
            Log.w(TAG, "Direct startActivity(IncomingCallActivity) deferred to FullScreenIntent: ${e.message}")
        }
    }

    fun markCallAnswered(callId: String, roomName: String) {
        if (callId.isNotBlank()) ringingCallIds.remove(callId.trim())
        if (roomName.isNotBlank()) ringingCallIds.remove(roomName.trim())
        val key = roomName.ifBlank { callId }
        val conn = activeConnections[key] ?: activeConnections[callId] ?: return
        runCatching { conn.setActive() }
    }

    fun markCallRejected(callId: String, roomName: String) {
        if (callId.isNotBlank()) ringingCallIds.remove(callId.trim())
        if (roomName.isNotBlank()) ringingCallIds.remove(roomName.trim())
        val key = roomName.ifBlank { callId }
        val conn = activeConnections.remove(key) ?: activeConnections.remove(callId) ?: return
        runCatching {
            conn.setDisconnected(DisconnectCause(DisconnectCause.REJECTED))
            conn.destroy()
        }
    }

    fun markCallMissed(callId: String, roomName: String) {
        if (callId.isNotBlank()) ringingCallIds.remove(callId.trim())
        if (roomName.isNotBlank()) ringingCallIds.remove(roomName.trim())
        val key = roomName.ifBlank { callId }
        val conn = activeConnections.remove(key) ?: activeConnections.remove(callId) ?: return
        runCatching {
            conn.setDisconnected(DisconnectCause(DisconnectCause.MISSED))
            conn.destroy()
        }
    }

    fun markCallEnded(callId: String, roomName: String) {
        if (callId.isNotBlank()) ringingCallIds.remove(callId.trim())
        if (roomName.isNotBlank()) ringingCallIds.remove(roomName.trim())
        val key = roomName.ifBlank { callId }
        val conn = activeConnections.remove(key) ?: activeConnections.remove(callId) ?: return
        runCatching {
            conn.setDisconnected(DisconnectCause(DisconnectCause.LOCAL))
            conn.destroy()
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
class MegaConnectionService : ConnectionService() {
    override fun onCreateIncomingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?
    ): Connection {
        val extras = request?.extras ?: Bundle()
        val callId = extras.getString("call_id").orEmpty()
        val callerId = extras.getString("caller_id").orEmpty()
        val callerName = extras.getString("caller_name").orEmpty().ifBlank { "Incoming Call" }
        val callerAvatar = extras.getString("caller_avatar").orEmpty()
        val callType = extras.getString("call_type").orEmpty().ifBlank { "voice" }
        val roomName = extras.getString("room_name").orEmpty()
        val action1 = extras.getString("action_1").orEmpty().ifBlank { "Accept" }
        val action2 = extras.getString("action_2").orEmpty().ifBlank { "Decline" }
        val isVideo = callType.contains("video", ignoreCase = true)

        val conn = MegaCallConnection(
            context = applicationContext,
            callId = callId,
            callerId = callerId,
            callerName = callerName,
            callerAvatar = callerAvatar,
            callType = callType,
            roomName = roomName,
            action1 = action1,
            action2 = action2
        ).apply {
            connectionProperties = Connection.PROPERTY_SELF_MANAGED
            connectionCapabilities = Connection.CAPABILITY_MUTE or Connection.CAPABILITY_HOLD
            videoState = if (isVideo) VideoProfile.STATE_BIDIRECTIONAL else VideoProfile.STATE_AUDIO_ONLY
            setCallerDisplayName(callerName, TelecomManager.PRESENTATION_ALLOWED)
            val addr = request?.address ?: Uri.fromParts(PhoneAccount.SCHEME_SIP, callerId.ifBlank { callerName }, null)
            setAddress(addr, TelecomManager.PRESENTATION_ALLOWED)
            setRinging()
        }
        MegaCallTelecomManager.registerConnection(roomName.ifBlank { callId }, conn)
        return conn
    }

    override fun onCreateIncomingConnectionFailed(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?
    ) {
        val extras = request?.extras ?: return
        val callId = extras.getString("call_id").orEmpty()
        val callerId = extras.getString("caller_id").orEmpty()
        val callerName = extras.getString("caller_name").orEmpty().ifBlank { "Incoming Call" }
        val callerAvatar = extras.getString("caller_avatar").orEmpty()
        val callType = extras.getString("call_type").orEmpty().ifBlank { "voice" }
        val roomName = extras.getString("room_name").orEmpty()
        val action1 = extras.getString("action_1").orEmpty().ifBlank { "Accept" }
        val action2 = extras.getString("action_2").orEmpty().ifBlank { "Decline" }
        MegaCallTelecomManager.launchIncomingCallUi(
            context = applicationContext,
            callId = callId,
            callerId = callerId,
            callerName = callerName,
            callerAvatar = callerAvatar,
            callType = callType,
            roomName = roomName,
            action1 = action1,
            action2 = action2
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
class MegaCallConnection(
    private val context: Context,
    private val callId: String,
    private val callerId: String,
    private val callerName: String,
    private val callerAvatar: String,
    private val callType: String,
    private val roomName: String,
    private val action1: String = "Accept",
    private val action2: String = "Decline"
) : Connection() {

    private val connKey: String = roomName.ifBlank { callId }

    override fun onShowIncomingCallUi() {
        val callKey = callId.trim().ifBlank { roomName.trim() }
        if (callKey.isNotBlank() && !ringingCallIds.contains(callKey)) {
            ringingCallIds.add(callKey)
            MegaCallNotificationHelper.showIncomingCallNotification(
                context = context,
                callId = callId,
                callerId = callerId,
                callerName = callerName,
                callerAvatar = callerAvatar,
                callType = callType,
                roomName = roomName,
                action1 = action1,
                action2 = action2
            )
        }
        MegaCallTelecomManager.launchIncomingCallUi(
            context = context,
            callId = callId,
            callerId = callerId,
            callerName = callerName,
            callerAvatar = callerAvatar,
            callType = callType,
            roomName = roomName,
            action1 = action1,
            action2 = action2
        )
    }

    override fun onAnswer(videoState: Int) {
        CallRingtoneController.stop()
        IncomingCallTimeoutCoordinator.cancel(callId, roomName)
        MegaCallNotificationHelper.cancelIncomingCallNotification(context, callId, roomName)
        setActive()
        val acceptIntent = MainActivity.createAcceptCallIntent(
            context = context,
            callId = callId,
            callerId = callerId,
            callerName = callerName,
            callerAvatar = callerAvatar,
            callType = callType,
            roomName = roomName
        )
        runCatching { context.startActivity(acceptIntent) }
        CallActionEventBus.emit(
            CallIntentAction.AcceptIncoming(
                callId = callId,
                roomName = roomName,
                callerId = callerId,
                callerName = callerName,
                callerAvatar = callerAvatar,
                callType = callType
            )
        )
    }

    override fun onReject() {
        IncomingCallTimeoutCoordinator.handleDecline(
            context = context,
            callId = callId,
            callerId = callerId,
            roomName = roomName
        )
        com.example.audio.CallAudioCleanupHelper.cleanupCallResources(context, callId, roomName)
        MegaCallTelecomManager.unregisterConnection(connKey)
        setDisconnected(DisconnectCause(DisconnectCause.REJECTED))
        destroy()
    }

    override fun onDisconnect() {
        IncomingCallTimeoutCoordinator.cancel(callId, roomName)
        com.example.audio.CallAudioCleanupHelper.cleanupCallResources(context, callId, roomName)
        MegaCallTelecomManager.unregisterConnection(connKey)
        setDisconnected(DisconnectCause(DisconnectCause.LOCAL))
        destroy()
    }

    override fun onAbort() {
        IncomingCallTimeoutCoordinator.cancel(callId, roomName)
        com.example.audio.CallAudioCleanupHelper.cleanupCallResources(context, callId, roomName)
        MegaCallTelecomManager.unregisterConnection(connKey)
        setDisconnected(DisconnectCause(DisconnectCause.CANCELED))
        destroy()
    }
}
