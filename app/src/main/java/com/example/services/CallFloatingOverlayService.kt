package com.example.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.ui.components.MegaAvatar
import com.example.ui.components.formatCallDurationMmSs
import com.example.ui.theme.DeepPurplePrimary
import com.example.viewmodel.ActiveCallState
import io.livekit.android.compose.ui.ScaleType
import io.livekit.android.compose.ui.VideoTrackView
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
            val intent = Intent(context, CallFloatingOverlayService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun hideOverlay(context: Context) {
            runCatching {
                context.stopService(Intent(context, CallFloatingOverlayService::class.java))
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = androidx.lifecycle.Lifecycle.State.RESUMED
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        createFloatingView()
    }

    private fun createFloatingView() {
        val wm = windowManager ?: return
        val context = this

        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@CallFloatingOverlayService)
            setViewTreeViewModelStoreOwner(this@CallFloatingOverlayService)
            setViewTreeSavedStateRegistryOwner(this@CallFloatingOverlayService)

            setContent {
                val callState by CallOverlayBridge.callState.collectAsState()
                val room by CallOverlayBridge.room.collectAsState()
                val localTrack by CallOverlayBridge.localVideoTrack.collectAsState()
                val remoteTrack by CallOverlayBridge.remoteVideoTrack.collectAsState()

                if (callState != null) {
                    Box(
                        modifier = Modifier
                            .size(if (callState!!.isVideo) 140.dp else 220.dp, if (callState!!.isVideo) 190.dp else 64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF140E24))
                    ) {
                        if (callState!!.isVideo) {
                            val activeTrack = remoteTrack ?: localTrack
                            if (activeTrack != null) {
                                VideoTrackView(
                                    videoTrack = activeTrack,
                                    passedRoom = room,
                                    mirror = remoteTrack == null && callState!!.isFrontCamera,
                                    scaleType = ScaleType.Fill,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MegaAvatar(
                                        avatarResName = callState!!.avatarResName,
                                        name = callState!!.chatName,
                                        size = 54.dp,
                                        isOnline = true
                                    )
                                }
                            }

                            // Controls bar overlay at bottom of PiP
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { CallOverlayBridge.onToggleMute?.invoke() },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (callState!!.isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                        contentDescription = "Mute",
                                        tint = if (callState!!.isMicMuted) Color(0xFFFDE68A) else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { CallOverlayBridge.onFlipCamera?.invoke() },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Cameraswitch,
                                        contentDescription = "Flip Camera",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { CallOverlayBridge.onEndCall?.invoke() },
                                    modifier = Modifier.size(32.dp)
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
                        } else {
                            // Voice call bar
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(DeepPurplePrimary)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            val restoreIntent = Intent(context, MainActivity::class.java).apply {
                                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                                                putExtra("call_action", "open_active_call")
                                            }
                                            context.startActivity(restoreIntent)
                                        }
                                ) {
                                    MegaAvatar(
                                        avatarResName = callState!!.avatarResName,
                                        name = callState!!.chatName,
                                        size = 40.dp,
                                        isOnline = true
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = callState!!.chatName,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = formatCallDurationMmSs(callState!!.durationSeconds),
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { CallOverlayBridge.onToggleMute?.invoke() },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (callState!!.isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                            contentDescription = "Mute",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { CallOverlayBridge.onEndCall?.invoke() },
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
        }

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
            x = 32
            y = 120
        }

        // Add touch drag listener
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        composeView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX - (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    runCatching { wm.updateViewLayout(composeView, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val diffX = event.rawX - initialTouchX
                    val diffY = event.rawY - initialTouchY
                    if (Math.abs(diffX) < 10 && Math.abs(diffY) < 10) {
                        val restoreIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                            putExtra("call_action", "open_active_call")
                        }
                        context.startActivity(restoreIntent)
                    }
                    true
                }
                else -> false
            }
        }

        overlayView = composeView
        runCatching { wm.addView(composeView, params) }
    }

    override fun onDestroy() {
        super.onDestroy()
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
    }
}
