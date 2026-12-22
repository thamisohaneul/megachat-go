package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.audio.VoiceNoteRecorder
import com.example.audio.VoiceNoteRecordingResult
import com.example.audio.formatVoiceDuration
import com.example.ui.screens.GalleryPhotoOption
import com.example.ui.screens.WhatsAppEmojiPickerPanel
import com.example.ui.screens.WhatsAppGalleryAttachmentPanel
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.LightPurpleAccent
import com.example.ui.theme.SoftPurpleTint
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Shared composer input bar reused identically by Wave rooms and the Official @megachat-go
 * announcement room (owner-only). Preserves exact Wave room layout, emoji picker, gallery
 * attach panel, camera tap / long-press circular video note, and hold-to-record voice notes.
 */
@Composable
fun WaveComposerInputBar(
    scopeKey: String,
    text: String,
    onTextChange: (String) -> Unit,
    placeholder: String,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    voiceRecorder: VoiceNoteRecorder,
    isRecordingVoiceNote: Boolean,
    onIsRecordingVoiceNoteChange: (Boolean) -> Unit,
    isVoiceRecordingLocked: Boolean,
    onIsVoiceRecordingLockedChange: (Boolean) -> Unit,
    isVoiceRecordingPaused: Boolean,
    onIsVoiceRecordingPausedChange: (Boolean) -> Unit,
    recordingSeconds: Int,
    onRecordingSecondsReset: () -> Unit,
    recordingDragX: Float,
    onRecordingDragXChange: (Float) -> Unit,
    recordingDragY: Float,
    onRecordingDragYChange: (Float) -> Unit,
    liveAmplitudes: SnapshotStateList<Float>,
    showEmojiPicker: Boolean,
    onShowEmojiPickerChange: (Boolean) -> Unit,
    showGalleryPanel: Boolean,
    onShowGalleryPanelChange: (Boolean) -> Unit,
    galleryReloadTick: Int,
    onIncrementGalleryReloadTick: () -> Unit,
    selectedGalleryPhotos: SnapshotStateList<GalleryPhotoOption>,
    onRequestGalleryPermissions: (Array<String>) -> Unit,
    onRequestRecordAudioPermission: () -> Unit,
    onRequestVideoNotePermissions: (Array<String>) -> Unit,
    onLaunchCamera: () -> Unit,
    onStartVideoNoteRecording: () -> Unit,
    onVideoNoteDragChange: (Float, Float) -> Unit,
    onVideoNoteLock: () -> Unit,
    onVideoNoteStopAndSend: () -> Unit,
    onVideoNoteCancel: () -> Unit,
    onSendClick: () -> Unit,
    onSendVoiceNote: (VoiceNoteRecordingResult) -> Unit,
    onOpenPhotoEditor: (List<GalleryPhotoOption>) -> Unit,
    onDirectSendPhotos: (List<GalleryPhotoOption>) -> Unit,
    onBrowseDeviceGallery: () -> Unit,
    onBrowseDeviceVideos: () -> Unit,
    onOpenVideoEditor: (List<GalleryPhotoOption>) -> Unit,
    forceSendEnabled: Boolean = false,
    isUploading: Boolean = false,
    uploadProgressPct: Int? = null,
    uploadStatusLabel: String = "Uploading media...",
    themeColors: MegaChatInputThemeColors? = null,
    inputBarTestTag: String = "chat_room_input_bar",
    inputPillTestTag: String = "chat_room_input_pill",
    emojiButtonTestTag: String = "wave_input_emoji_button",
    placeholderTestTag: String = "wave_room_message_placeholder",
    inputFieldTestTag: String = "wave_room_admin_input",
    plusButtonTestTag: String = "wave_room_input_plus_icon",
    cameraButtonTestTag: String = "wave_input_camera_button",
    sendButtonTestTag: String = "wave_room_admin_send_button",
    voiceDeleteTestTag: String = "wave_room_voice_delete_button",
    lockedVoiceBarTestTag: String = "chat_room_locked_voice_bar"
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val accentColor = themeColors?.iconAccent ?: DeepPurplePrimary
    val sendBrush = themeColors?.micSendBrush ?: SolidColor(DeepPurplePrimary)

    Column(modifier = Modifier.fillMaxWidth()) {
        if (isUploading) {
            Surface(
                color = if (isDarkMode) Color(0xFF1F1633) else Color(0xFFF3F0FA),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uploadStatusLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                        if (uploadProgressPct != null) {
                            Text(
                                text = "${uploadProgressPct.coerceIn(0, 100)}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    if (uploadProgressPct != null) {
                        LinearProgressIndicator(
                            progress = { (uploadProgressPct.coerceIn(0, 100) / 100f) },
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }

        if (isRecordingVoiceNote && isVoiceRecordingLocked) {
            val pulseTransition = rememberInfiniteTransition(label = "composerLockedRecPulse")
            val pulseAlpha by pulseTransition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(550, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "composerLockedRecAlpha"
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(lockedVoiceBarTestTag)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .alpha(if (isVoiceRecordingPaused) 0.45f else pulseAlpha)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatVoiceDuration(recordingSeconds),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                        ) {
                            val bars = if (liveAmplitudes.isEmpty()) List(26) { 0.25f } else liveAmplitudes.takeLast(28)
                            bars.forEach { amp ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height((6f + amp * 20f).dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(accentColor.copy(alpha = 0.85f))
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { ((recordingSeconds % 60).toFloat() / 60f).coerceIn(0.06f, 1f) },
                        color = accentColor,
                        trackColor = accentColor.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            onClick = {
                                voiceRecorder.cancelAndDelete()
                                onIsRecordingVoiceNoteChange(false)
                                onIsVoiceRecordingLockedChange(false)
                                onIsVoiceRecordingPausedChange(false)
                                onRecordingDragXChange(0f)
                                onRecordingDragYChange(0f)
                                liveAmplitudes.clear()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            color = Color(0xFFEF4444).copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag(voiceDeleteTestTag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete voice recording",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    if (!isVoiceRecordingPaused && voiceRecorder.pause()) {
                                        onIsVoiceRecordingPausedChange(true)
                                    }
                                },
                                color = if (!isVoiceRecordingPaused) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Pause,
                                        contentDescription = "Pause recording",
                                        tint = if (!isVoiceRecordingPaused) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    if (isVoiceRecordingPaused && voiceRecorder.resume()) {
                                        onIsVoiceRecordingPausedChange(false)
                                    }
                                },
                                color = if (isVoiceRecordingPaused) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Resume recording",
                                        tint = if (isVoiceRecordingPaused) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            enabled = !isUploading,
                            onClick = {
                                val result = voiceRecorder.stopAndFinalize()
                                onIsRecordingVoiceNoteChange(false)
                                onIsVoiceRecordingLockedChange(false)
                                onIsVoiceRecordingPausedChange(false)
                                onRecordingDragXChange(0f)
                                onRecordingDragYChange(0f)
                                liveAmplitudes.clear()
                                if (result != null) {
                                    onSendVoiceNote(result)
                                }
                            },
                            color = Color.Transparent,
                            shape = CircleShape,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .background(sendBrush, CircleShape)
                                .testTag(sendButtonTestTag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send voice message",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (isRecordingVoiceNote && !isVoiceRecordingLocked) {
                    val lockHintShift = (recordingDragY * 0.35f).roundToInt().coerceIn(-40, 0)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 10.dp)
                            .offset { IntOffset(0, -with(density) { 64.dp.roundToPx() } + lockHintShift) }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Swipe up to lock recording",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "↑",
                                color = accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 4.dp)
                        .testTag(inputBarTestTag)
                ) {
                    Surface(
                        color = if (isDarkMode) Color(0xFF28144D) else Color.White,
                        shape = RoundedCornerShape(26.dp),
                        shadowElevation = 2.dp,
                        border = BorderStroke(
                            1.dp,
                            when {
                                isRecordingVoiceNote -> accentColor.copy(alpha = 0.75f)
                                themeColors != null -> themeColors.inputBorderColor
                                isDarkMode -> DeepPurpleSecondary.copy(alpha = 0.45f)
                                else -> Color(0xFFE5E7EB)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag(inputPillTestTag)
                    ) {
                        if (isRecordingVoiceNote) {
                            val pulseTransition = rememberInfiniteTransition(label = "composerRecPulse")
                            val pulseAlpha by pulseTransition.animateFloat(
                                initialValue = 0.35f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(550, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "composerRecAlpha"
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .alpha(pulseAlpha)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatVoiceDuration(recordingSeconds),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(22.dp)
                                    ) {
                                        val bars = if (liveAmplitudes.isEmpty()) List(16) { 0.25f } else liveAmplitudes.takeLast(18)
                                        bars.forEach { amp ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height((4f + amp * 16f).dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(accentColor)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val cancelShift = (recordingDragX * 0.35f).roundToInt().coerceIn(-48, 0)
                                    Text(
                                        text = "◀ Cancel",
                                        color = if (recordingDragX < -50f) Color(0xFFEF4444) else accentColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.offset { IntOffset(cancelShift, 0) }
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { ((recordingSeconds % 60).toFloat() / 60f).coerceIn(0.06f, 1f) },
                                    color = accentColor,
                                    trackColor = accentColor.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        onShowGalleryPanelChange(false)
                                        val next = !showEmojiPicker
                                        onShowEmojiPickerChange(next)
                                        if (next) {
                                            keyboardController?.hide()
                                        } else {
                                            keyboardController?.show()
                                        }
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag(emojiButtonTestTag)
                                ) {
                                    if (showEmojiPicker) {
                                        Icon(
                                            imageVector = Icons.Filled.Keyboard,
                                            contentDescription = "Show Keyboard",
                                            tint = accentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.EmojiEmotions,
                                            contentDescription = "Emoji Picker",
                                            tint = if (themeColors != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 8.dp)
                                ) {
                                    if (text.isEmpty()) {
                                        Text(
                                            text = placeholder,
                                            color = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6B7280),
                                            fontSize = 15.sp,
                                            modifier = Modifier.testTag(placeholderTestTag)
                                        )
                                    }
                                    BasicTextField(
                                        value = text,
                                        onValueChange = onTextChange,
                                        maxLines = 5,
                                        enabled = !isUploading,
                                        textStyle = TextStyle(
                                            color = if (isDarkMode) Color.White else Color(0xFF111827),
                                            fontSize = 15.sp
                                        ),
                                        cursorBrush = SolidColor(
                                            when {
                                                themeColors != null -> accentColor
                                                isDarkMode -> LightPurpleAccent
                                                else -> DeepPurplePrimary
                                            }
                                        ),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            imeAction = ImeAction.None
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag(inputFieldTestTag)
                                    )
                                }

                                IconButton(
                                    enabled = !isUploading,
                                    onClick = {
                                        val mediaPerms = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                            arrayOf(
                                                Manifest.permission.READ_MEDIA_IMAGES,
                                                Manifest.permission.READ_MEDIA_VIDEO
                                            )
                                        } else {
                                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                                        }
                                        val prefs = context.getSharedPreferences("megachat_prefs", Context.MODE_PRIVATE)
                                        val askedBefore = prefs.getBoolean("asked_gallery_perm_on_plus", false)
                                        val allGranted = mediaPerms.all {
                                            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                                        }
                                        if (!askedBefore && !allGranted) {
                                            prefs.edit().putBoolean("asked_gallery_perm_on_plus", true).apply()
                                            onRequestGalleryPermissions(mediaPerms)
                                        } else {
                                            onShowEmojiPickerChange(false)
                                            val next = !showGalleryPanel
                                            onShowGalleryPanelChange(next)
                                            if (next) {
                                                onIncrementGalleryReloadTick()
                                                keyboardController?.hide()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag(plusButtonTestTag)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Attach media",
                                        tint = accentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                if (text.isEmpty() && !isUploading) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .testTag(cameraButtonTestTag)
                                            .pointerInput(scopeKey) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    val hasCameraPerm = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.CAMERA
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    val hasAudioPerm = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.RECORD_AUDIO
                                                    ) == PackageManager.PERMISSION_GRANTED

                                                    var releasedEarly = false
                                                    var movedTooMuchForTap = false
                                                    val touchSlopPx = with(density) { 12.dp.toPx() }
                                                    val startPos = down.position

                                                    val earlyResult = withTimeoutOrNull(220L) {
                                                        while (true) {
                                                            val ev = awaitPointerEvent()
                                                            val ch = ev.changes.firstOrNull { it.id == down.id }
                                                                ?: ev.changes.firstOrNull()
                                                            if (ch == null || !ch.pressed) {
                                                                releasedEarly = true
                                                                return@withTimeoutOrNull true
                                                            }
                                                            if ((ch.position - startPos).getDistance() > touchSlopPx) {
                                                                movedTooMuchForTap = true
                                                            }
                                                        }
                                                        false
                                                    }

                                                    if (releasedEarly || earlyResult == true) {
                                                        if (!movedTooMuchForTap) {
                                                            onLaunchCamera()
                                                        }
                                                        return@awaitEachGesture
                                                    }

                                                    val prefs = context.getSharedPreferences("megachat_prefs", Context.MODE_PRIVATE)
                                                    val askedMicForVideo = prefs.getBoolean("asked_mic_for_video_note", false)
                                                    if (!hasCameraPerm || (!hasAudioPerm && !askedMicForVideo)) {
                                                        prefs.edit().putBoolean("asked_mic_for_video_note", true).apply()
                                                        onRequestVideoNotePermissions(
                                                            arrayOf(
                                                                Manifest.permission.CAMERA,
                                                                Manifest.permission.RECORD_AUDIO
                                                            )
                                                        )
                                                        return@awaitEachGesture
                                                    }

                                                    keyboardController?.hide()
                                                    onShowEmojiPickerChange(false)
                                                    onShowGalleryPanelChange(false)
                                                    onStartVideoNoteRecording()
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                                    val lockThresholdPx = with(density) { 68.dp.toPx() }
                                                    val cancelThresholdPx = with(density) { 105.dp.toPx() }
                                                    var totalDx = 0f
                                                    var totalDy = 0f

                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                            ?: event.changes.firstOrNull()
                                                        if (change == null || !change.pressed) {
                                                            onVideoNoteStopAndSend()
                                                            break
                                                        }

                                                        val delta = change.position - change.previousPosition
                                                        totalDx += delta.x
                                                        totalDy += delta.y
                                                        onVideoNoteDragChange(totalDx.coerceAtMost(0f), totalDy.coerceAtMost(0f))

                                                        if (totalDy <= -lockThresholdPx && abs(totalDy) >= abs(totalDx)) {
                                                            onVideoNoteLock()
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            break
                                                        }

                                                        if (totalDx <= -cancelThresholdPx) {
                                                            onVideoNoteCancel()
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            Toast.makeText(
                                                                context,
                                                                "Video note cancelled",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                            break
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = "Camera or hold for video note",
                                            tint = if (themeColors != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    val hasSendableContent = forceSendEnabled || text.isNotBlank() || selectedGalleryPhotos.isNotEmpty()
                    if (isUploading) {
                        Surface(
                            color = accentColor.copy(alpha = 0.72f),
                            shape = CircleShape,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag(sendButtonTestTag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.2.dp,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    } else if (hasSendableContent) {
                        Surface(
                            onClick = onSendClick,
                            color = Color.Transparent,
                            shape = CircleShape,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .background(sendBrush, CircleShape)
                                .testTag(sendButtonTestTag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = Color.Transparent,
                            shape = CircleShape,
                            shadowElevation = if (isRecordingVoiceNote) 8.dp else 3.dp,
                            border = if (isRecordingVoiceNote) BorderStroke(2.5.dp, SoftPurpleTint) else null,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(if (isRecordingVoiceNote) 1.18f else 1f)
                                .offset {
                                    if (isRecordingVoiceNote) {
                                        IntOffset(
                                            recordingDragX.roundToInt().coerceIn(-120, 0),
                                            recordingDragY.roundToInt().coerceIn(-90, 0)
                                        )
                                    } else {
                                        IntOffset.Zero
                                    }
                                }
                                .background(sendBrush, CircleShape)
                                .testTag(sendButtonTestTag)
                                .pointerInput(scopeKey) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val hasAudioPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!hasAudioPerm) {
                                            onRequestRecordAudioPermission()
                                            return@awaitEachGesture
                                        }
                                        if (!voiceRecorder.start()) {
                                            Toast.makeText(
                                                context,
                                                "Unable to start microphone",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            return@awaitEachGesture
                                        }
                                        onIsRecordingVoiceNoteChange(true)
                                        onIsVoiceRecordingLockedChange(false)
                                        onIsVoiceRecordingPausedChange(false)
                                        onRecordingSecondsReset()
                                        onRecordingDragXChange(0f)
                                        onRecordingDragYChange(0f)
                                        liveAmplitudes.clear()
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                        val lockThresholdPx = with(density) { 68.dp.toPx() }
                                        val cancelThresholdPx = with(density) { 105.dp.toPx() }
                                        var totalDx = 0f
                                        var totalDy = 0f
                                        var finished = false

                                        while (!finished) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                            if (change == null) {
                                                voiceRecorder.cancelAndDelete()
                                                onIsRecordingVoiceNoteChange(false)
                                                onIsVoiceRecordingLockedChange(false)
                                                onIsVoiceRecordingPausedChange(false)
                                                onRecordingDragXChange(0f)
                                                onRecordingDragYChange(0f)
                                                liveAmplitudes.clear()
                                                finished = true
                                                break
                                            }
                                            if (!change.pressed) {
                                                val result = voiceRecorder.stopAndFinalize()
                                                onIsRecordingVoiceNoteChange(false)
                                                onIsVoiceRecordingLockedChange(false)
                                                onIsVoiceRecordingPausedChange(false)
                                                onRecordingDragXChange(0f)
                                                onRecordingDragYChange(0f)
                                                liveAmplitudes.clear()
                                                if (result != null) {
                                                    onSendVoiceNote(result)
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        "Hold to record, release to send",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                                finished = true
                                                break
                                            }

                                            val delta = change.position - change.previousPosition
                                            totalDx += delta.x
                                            totalDy += delta.y
                                            onRecordingDragXChange(totalDx.coerceAtMost(0f))
                                            onRecordingDragYChange(totalDy.coerceAtMost(0f))

                                            if (totalDy <= -lockThresholdPx && abs(totalDy) >= abs(totalDx)) {
                                                onIsVoiceRecordingLockedChange(true)
                                                onIsVoiceRecordingPausedChange(false)
                                                onRecordingDragXChange(0f)
                                                onRecordingDragYChange(0f)
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                finished = true
                                                break
                                            }

                                            if (totalDx <= -cancelThresholdPx) {
                                                voiceRecorder.cancelAndDelete()
                                                onIsRecordingVoiceNoteChange(false)
                                                onIsVoiceRecordingLockedChange(false)
                                                onIsVoiceRecordingPausedChange(false)
                                                onRecordingDragXChange(0f)
                                                onRecordingDragYChange(0f)
                                                liveAmplitudes.clear()
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                Toast.makeText(
                                                    context,
                                                    "Voice message deleted",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                finished = true
                                                break
                                            }
                                        }
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Hold to record voice message",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = showEmojiPicker) {
            WhatsAppEmojiPickerPanel(
                isDarkMode = isDarkMode,
                onEmojiSelected = { emoji ->
                    onTextChange(text + emoji)
                },
                onBackspace = {
                    if (text.isNotEmpty()) {
                        val lastCharIndex = Character.offsetByCodePoints(text, text.length, -1)
                        onTextChange(text.substring(0, lastCharIndex))
                    }
                }
            )
        }

        AnimatedVisibility(visible = showGalleryPanel) {
            WhatsAppGalleryAttachmentPanel(
                isDarkMode = isDarkMode,
                isDataSaverEnabled = isDataSaverEnabled,
                reloadKey = galleryReloadTick,
                selectedPhotos = selectedGalleryPhotos,
                onToggleSelectPhoto = { photo ->
                    val existingIdx = selectedGalleryPhotos.indexOfFirst { it.id == photo.id }
                    if (existingIdx >= 0) {
                        selectedGalleryPhotos.removeAt(existingIdx)
                    } else {
                        selectedGalleryPhotos.add(photo)
                    }
                },
                onReorderPhotos = { reordered ->
                    selectedGalleryPhotos.clear()
                    selectedGalleryPhotos.addAll(reordered)
                },
                onOpenPhotoEditor = onOpenPhotoEditor,
                onDirectSendPhotos = onDirectSendPhotos,
                onBrowseDeviceGallery = onBrowseDeviceGallery,
                onBrowseDeviceVideos = onBrowseDeviceVideos,
                onLaunchCamera = onLaunchCamera,
                onOpenVideoEditor = onOpenVideoEditor,
                onClose = { onShowGalleryPanelChange(false) }
            )
        }
    }
}
