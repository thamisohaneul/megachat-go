package com.example.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.audio.CallAudioCleanupHelper
import com.example.ui.components.MegaAvatar
import com.example.ui.screens.formatCallStatusOrTimer
import com.example.ui.theme.DeepPurplePrimary
import com.example.viewmodel.ActiveCallState
import io.livekit.android.compose.ui.ScaleType
import io.livekit.android.compose.ui.VideoTrackView
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

object CallOverlayBridge {
    private val _callState = MutableStateFlow<ActiveCallState?>(null)
    val callState: StateFlow<ActiveCallState?> = _callState.asStateFlow()

    private val _room = MutableStateFlow<Room?>(null)
    val room: StateFlow<Room?> = _room.asStateFlow()

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val remoteVideoTrack: StateFlow<VideoTrack?> = _remoteVideoTrack.asStateFlow()

    var onToggleMute: (() -> Unit)? = null
    var onEndCall: (() -> Unit)? = null
    var onFlipCamera: (() -> Unit)? = null
    var onToggleSpeaker: (() -> Unit)? = null

    fun updateState(
        state: ActiveCallState?,
        r: Room?,
        local: VideoTrack?,
        remote: VideoTrack?
    ) {
        _callState.value = state
        _room.value = r
        _localVideoTrack.value = local
        _remoteVideoTrack.value = remote
    }
}

class CallFloatingOverlayService : Service(), androidx.lifecycle.LifecycleOwner, androidx.lifecycle.ViewModelStoreOwner, androidx.savedstate.SavedStateRegistryOwner {

    private val lifecycleRegistry = androidx.lifecycle.LifecycleRegistry(this)
    private val store = androidx.lifecycle.ViewModelStore()
    private val savedStateRegistryController = androidx.savedstate.SavedStateRegistryController.create(this)

    override val lifecycle: androidx.lifecycle.Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: androidx.lifecycle.ViewModelStore
        get() = store

    override val savedStateRegistry: androidx.savedstate.SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null

    companion object {
        fun showOverlay(context: Context) {
            val appContext = context.applicationContext
            if (!Settings.canDrawOverlays(appContext)) return
            if (CallOverlayBridge.callState.value == null) return
            val intent = Intent(appContext, CallFloatingOverlayService::class.java)
            runCatching { appContext.startService(intent) }
        }

        fun hideOverlay(context: Context) {
            runCatching {
                context.applicationContext.stopService(Intent(context.applicationContext, CallFloatingOverlayService::class.java))
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = androidx.lifecycle.Lifecycle.State.RESUMED
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (CallOverlayBridge.callState.value != null && Settings.canDrawOverlays(this)) {
            createFloatingView()
        } else {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (CallOverlayBridge.callState.value == null || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (overlayView == null) {
            createFloatingView()
        }
        return START_NOT_STICKY
    }

    private fun restoreMainCallScreen() {
        val callId = CallOverlayBridge.callState.value?.callId.orEmpty()
        val roomName = CallOverlayBridge.callState.value?.roomName.orEmpty()
        val restoreIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            putExtra("call_action", "open_active_call")
            putExtra("call_id", callId)
            putExtra("room_name", roomName)
        }
        runCatching { startActivity(restoreIntent) }
    }

    private fun handleEndFromOverlay() {
        val handler = CallOverlayBridge.onEndCall
        if (handler != null) {
            handler.invoke()
        } else {
            val state = CallOverlayBridge.callState.value
            CallAudioCleanupHelper.cleanupCallResources(
                context = applicationContext,
                callId = state?.callId.orEmpty(),
                roomName = state?.roomName.orEmpty()
            )
            stopSelf()
        }
    }

    private fun createFloatingView() {
        val wm = windowManager ?: return
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            flag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 28
            y = 140
        }

        var containerView: ComposeView? = null
        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@CallFloatingOverlayService)
            setViewTreeViewModelStoreOwner(this@CallFloatingOverlayService)
            setViewTreeSavedStateRegistryOwner(this@CallFloatingOverlayService)

            setContent {
                val callState by CallOverlayBridge.callState.collectAsState()
                val room by CallOverlayBridge.room.collectAsState()
                val localTrack by CallOverlayBridge.localVideoTrack.collectAsState()
                val remoteTrack by CallOverlayBridge.remoteVideoTrack.collectAsState()

                LaunchedEffect(callState) {
                    if (callState == null) {
                        stopSelf()
                    }
                }

                val currentCall = callState ?: return@setContent
                val statusOrTimer = formatCallStatusOrTimer(currentCall)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF140E24),
                    border = BorderStroke(1.2.dp, DeepPurplePrimary.copy(alpha = 0.85f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(
                            width = if (currentCall.isVideo) 144.dp else 238.dp,
                            height = if (currentCall.isVideo) 196.dp else 68.dp
                        )
                        .pointerInput(currentCall.isVideo) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                params.x = (params.x - dragAmount.x.roundToInt()).coerceAtLeast(0)
                                params.y = (params.y + dragAmount.y.roundToInt()).coerceAtLeast(0)
                                containerView?.let { v ->
                                    runCatching { wm.updateViewLayout(v, params) }
                                }
                            }
                        }
                ) {
                    if (currentCall.isVideo) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { restoreMainCallScreen() }
                        ) {
                            val activeTrack = remoteTrack ?: localTrack
                            if (activeTrack != null) {
                                VideoTrackView(
                                    videoTrack = activeTrack,
                                    passedRoom = room,
                                    mirror = remoteTrack == null && currentCall.isFrontCamera,
                                    scaleType = ScaleType.Fill,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MegaAvatar(
                                        avatarResName = currentCall.avatarResName,
                                        name = currentCall.chatName,
                                        size = 56.dp,
                                        isOnline = true,
                                        ownerId = currentCall.peerId
                                    )
                                }
                            }

                            // Top live status/duration pill
                            Surface(
                                color = Color.Black.copy(alpha = 0.62f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = statusOrTimer,
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }

                            // Controls bar overlay at bottom of PiP
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { CallOverlayBridge.onToggleMute?.invoke() },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (currentCall.isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                        contentDescription = "Mute",
                                        tint = if (currentCall.isMicMuted) Color(0xFFFDE68A) else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { CallOverlayBridge.onFlipCamera?.invoke() },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Cameraswitch,
                                        contentDescription = "Flip Camera",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { handleEndFromOverlay() },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Surface(
                                        color = Color(0xFFEF4444),
                                        shape = CircleShape,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.CallEnd,
                                                contentDescription = "End",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Voice call floating bubble bar
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(DeepPurplePrimary)
                                .clickable { restoreMainCallScreen() }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                MegaAvatar(
                                    avatarResName = currentCall.avatarResName,
                                    name = currentCall.chatName,
                                    size = 42.dp,
                                    isOnline = true,
                                    ownerId = currentCall.peerId
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentCall.chatName,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = statusOrTimer,
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontSize = 11.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { CallOverlayBridge.onToggleMute?.invoke() },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (currentCall.isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                        contentDescription = "Mute",
                                        tint = if (currentCall.isMicMuted) Color(0xFFFDE68A) else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { handleEndFromOverlay() },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Surface(
                                        color = Color(0xFFEF4444),
                                        shape = CircleShape,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.CallEnd,
                                                contentDescription = "End",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        containerView = composeView
        overlayView = composeView
        runCatching { wm.addView(composeView, params) }
    }

    override fun onDestroy() {
        lifecycleRegistry.currentState = androidx.lifecycle.Lifecycle.State.DESTROYED
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
        super.onDestroy()
    }
}
