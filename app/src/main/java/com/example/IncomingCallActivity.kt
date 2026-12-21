package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.example.audio.CallRingtoneController
import com.example.network.IncomingCallState
import com.example.telecom.IncomingCallTimeoutCoordinator
import com.example.telecom.MegaCallTelecomManager
import com.example.ui.components.MegaCallNotificationHelper
import com.example.ui.screens.IncomingCallScreen
import com.example.ui.theme.MegaChatGoTheme
import kotlinx.coroutines.launch

/**
 * Dedicated Full-Screen Incoming Call Activity that displays on top of the lock screen,
 * turns the screen on, and functions seamlessly even when the main app was killed/closed.
 */
class IncomingCallActivity : ComponentActivity() {

    private var currentCallId: String = ""
    private var currentCallerId: String = ""
    private var currentCallerName: String = ""
    private var currentCallerAvatar: String = ""
    private var currentCallType: String = "voice"
    private var currentRoomName: String = ""
    private var currentAction1: String = "Accept"
    private var currentAction2: String = "Decline"

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        super.onCreate(savedInstanceState)
        readExtras(intent)
        if (consumeAutoAccept(intent)) {
            handleAccept()
            return
        }

        lifecycleScope.launch {
            IncomingCallTimeoutCoordinator.dismissSignal.collect { dismissedKey ->
                if (dismissedKey == currentRoomName || dismissedKey == currentCallId || dismissedKey.isBlank()) {
                    if (!isFinishing && !isDestroyed) {
                        finish()
                    }
                }
            }
        }

        renderIncomingUi()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExtras(intent)
        if (consumeAutoAccept(intent)) {
            handleAccept()
            return
        }
        renderIncomingUi()
    }

    private fun consumeAutoAccept(srcIntent: Intent?): Boolean {
        val shouldAccept = srcIntent?.getBooleanExtra(EXTRA_AUTO_ACCEPT, false) == true
        if (shouldAccept) {
            srcIntent?.removeExtra(EXTRA_AUTO_ACCEPT)
        }
        return shouldAccept
    }

    private fun readExtras(srcIntent: Intent?) {
        currentCallId = srcIntent?.getStringExtra("call_id").orEmpty()
        currentCallerId = srcIntent?.getStringExtra("caller_id").orEmpty()
        currentCallerName = srcIntent?.getStringExtra("caller_name").orEmpty().ifBlank { "Incoming Call" }
        currentCallerAvatar = srcIntent?.getStringExtra("caller_avatar").orEmpty()
            .ifBlank { srcIntent?.getStringExtra("avatar_url").orEmpty() }
            .ifBlank { srcIntent?.getStringExtra("sender_avatar").orEmpty() }
        currentCallType = srcIntent?.getStringExtra("call_type").orEmpty().ifBlank { "voice" }
        currentRoomName = srcIntent?.getStringExtra("room_name").orEmpty().ifBlank { currentCallId }
        currentAction1 = srcIntent?.getStringExtra("action_1").orEmpty().ifBlank { "Accept" }
        currentAction2 = srcIntent?.getStringExtra("action_2").orEmpty().ifBlank { "Decline" }
    }

    private fun renderIncomingUi() {
        val incoming = IncomingCallState(
            callId = currentCallId,
            roomName = currentRoomName,
            callerId = currentCallerId,
            callerName = currentCallerName,
            callerAvatar = currentCallerAvatar,
            callType = currentCallType,
            acceptLabel = currentAction1,
            declineLabel = currentAction2
        )
        setContent {
            MegaChatGoTheme(darkTheme = true) {
                IncomingCallScreen(
                    incomingCall = incoming,
                    onDecline = { handleDecline() },
                    onAccept = { handleAccept() }
                )
            }
        }
    }

    private fun handleAccept() {
        CallRingtoneController.stop()
        IncomingCallTimeoutCoordinator.cancel(currentCallId, currentRoomName)
        MegaCallNotificationHelper.cancelIncomingCallNotification(this, currentCallId, currentRoomName)
        MegaCallTelecomManager.markCallAnswered(currentCallId, currentRoomName)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km?.isKeyguardLocked == true) {
                runCatching { km.requestDismissKeyguard(this, null) }
            }
        }

        val acceptIntent = MainActivity.createAcceptCallIntent(
            context = this,
            callId = currentCallId,
            callerId = currentCallerId,
            callerName = currentCallerName,
            callerAvatar = currentCallerAvatar,
            callType = currentCallType,
            roomName = currentRoomName
        )
        startActivity(acceptIntent)
        finish()
    }

    private fun handleDecline() {
        IncomingCallTimeoutCoordinator.handleDecline(
            context = this,
            callId = currentCallId,
            callerId = currentCallerId,
            roomName = currentRoomName
        )
        finish()
    }

    companion object {
        const val EXTRA_AUTO_ACCEPT = "auto_accept"

        fun createIntent(
            context: Context,
            callId: String,
            callerId: String,
            callerName: String,
            callerAvatar: String,
            callType: String,
            roomName: String,
            action1: String = "Accept",
            action2: String = "Decline",
            autoAccept: Boolean = false
        ): Intent {
            return Intent(context.applicationContext, IncomingCallActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
                putExtra("call_id", callId)
                putExtra("caller_id", callerId)
                putExtra("caller_name", callerName)
                putExtra("caller_avatar", callerAvatar)
                putExtra("avatar_url", callerAvatar)
                putExtra("call_type", callType)
                putExtra("room_name", roomName)
                putExtra("type", "call")
                putExtra("mode", "incoming")
                putExtra("action_1", action1)
                putExtra("action_2", action2)
                putExtra(EXTRA_AUTO_ACCEPT, autoAccept)
            }
        }
    }
}
