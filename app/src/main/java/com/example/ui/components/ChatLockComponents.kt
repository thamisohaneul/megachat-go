package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.network.BiometricCapability
import com.example.network.BiometricUnlockHelper
import com.example.network.ChatLockCrypto
import com.example.network.ChatLockLocalPrefs
import com.example.network.ChatLockSettingsRow
import com.example.network.SecurityAuthApi
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.SoftPurpleTint
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class PinKeypadMode {
    CREATE_MASTER,
    UNLOCK_CHAT,
    VERIFY_CURRENT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BiometricSetupSheet(
    capability: BiometricCapability,
    onUseBiometric: () -> Unit,
    onUsePinOnly: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isFace = capability == BiometricCapability.FACE
    val label = if (isFace) "Face unlock" else "fingerprint"
    val buttonLabel = if (isFace) "Use Face unlock" else "Use fingerprint"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isDark) Color(0xFF1A0B2E) else Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFF2B1B4D) else SoftPurpleTint,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFace) Icons.Filled.Face else Icons.Filled.Fingerprint,
                        contentDescription = label,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Lock chat with $label?",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Use your $label to open locked chats. Create a backup PIN in case it fails.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onUseBiometric,
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("chat_lock_use_biometric_button")
            ) {
                Text(buttonLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onUsePinOnly,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("chat_lock_use_pin_only_button")
            ) {
                Text("Use PIN only", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun ChatLockPinKeypadDialog(
    mode: PinKeypadMode,
    targetPeerName: String = "",
    settings: ChatLockSettingsRow? = null,
    showBiometricButton: Boolean = false,
    onBiometricClick: (() -> Unit)? = null,
    onForgotPinClick: (() -> Unit)? = null,
    onPinCreated: ((pin: String) -> Unit)? = null,
    onPinVerified: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current

    var entered by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var isConfirmStep by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableIntStateOf(if (mode != PinKeypadMode.CREATE_MASTER) ChatLockLocalPrefs.getLockoutRemainingSeconds(context) else 0) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds = (lockoutSeconds - 1).coerceAtLeast(0)
        }
    }

    suspend fun triggerShakeError(msg: String) {
        errorText = msg
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        entered = ""
        repeat(3) {
            shakeOffset.animateTo(16f, tween(45))
            shakeOffset.animateTo(-16f, tween(45))
        }
        shakeOffset.animateTo(0f, tween(45))
    }

    fun handleDigit(digit: String) {
        if (lockoutSeconds > 0 && mode != PinKeypadMode.CREATE_MASTER) return
        if (entered.length >= 4) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorText = null
        entered += digit
        if (entered.length == 4) {
            val code = entered
            scope.launch {
                delay(90L)
                when (mode) {
                    PinKeypadMode.CREATE_MASTER -> {
                        if (!isConfirmStep) {
                            if (ChatLockCrypto.isWeakPin(code)) {
                                triggerShakeError("Choose a stronger PIN")
                            } else {
                                firstPin = code
                                isConfirmStep = true
                                entered = ""
                            }
                        } else {
                            if (code != firstPin) {
                                firstPin = ""
                                isConfirmStep = false
                                triggerShakeError("PINs don't match, try again")
                            } else {
                                onPinCreated?.invoke(code)
                            }
                        }
                    }
                    PinKeypadMode.UNLOCK_CHAT, PinKeypadMode.VERIFY_CURRENT -> {
                        val valid = ChatLockCrypto.verifyPin(code, settings)
                        if (valid) {
                            ChatLockLocalPrefs.resetFailedPinAttempts(context)
                            onPinVerified?.invoke()
                        } else {
                            val (_, untilMs) = ChatLockLocalPrefs.recordFailedPinAttempt(context)
                            val rem = ((untilMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                            if (rem > 0) lockoutSeconds = rem
                            triggerShakeError(
                                if (rem > 0) "Too many wrong PINs. Try again in ${rem}s"
                                else "Incorrect PIN"
                            )
                        }
                    }
                }
            }
        }
    }

    val title = when (mode) {
        PinKeypadMode.CREATE_MASTER -> if (isConfirmStep) "Confirm your Chat Lock PIN" else "Create a 4-digit Chat Lock PIN"
        PinKeypadMode.UNLOCK_CHAT -> if (targetPeerName.isNotBlank()) "Unlock $targetPeerName" else "Unlock chat"
        PinKeypadMode.VERIFY_CURRENT -> "Verify Chat Lock PIN"
    }
    val subtitle = when (mode) {
        PinKeypadMode.CREATE_MASTER -> if (isConfirmStep) "Re-enter the same 4-digit PIN" else "Use it for all locked chats"
        PinKeypadMode.UNLOCK_CHAT, PinKeypadMode.VERIFY_CURRENT -> "Enter your Chat Lock PIN"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        BackHandler { onDismiss() }
        val bg = if (isDark) Color(0xFF0F0A1E) else Color(0xFFFAF8FF)
        val keyBg = if (isDark) Color(0xFF1F1336) else Color.White

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("chat_lock_pin_keypad_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = if (mode == PinKeypadMode.CREATE_MASTER) "Lock Chat" else "Chat Lock",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.weight(0.55f))

            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFF2B1B4D) else SoftPurpleTint,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(26.dp))

            // 4 PIN dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            ) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    errorText != null -> MissedCallRed.copy(alpha = 0.2f)
                                    filled -> DeepPurplePrimary
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = 2.dp,
                                color = if (errorText != null) MissedCallRed else DeepPurplePrimary,
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(modifier = Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                when {
                    lockoutSeconds > 0 && mode != PinKeypadMode.CREATE_MASTER -> Text(
                        text = "Locked out • Try again in ${lockoutSeconds}s",
                        color = MissedCallRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    errorText != null -> Text(
                        text = errorText.orEmpty(),
                        color = MissedCallRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (mode != PinKeypadMode.CREATE_MASTER && onForgotPinClick != null) {
                TextButton(
                    onClick = onForgotPinClick,
                    modifier = Modifier.testTag("chat_lock_forgot_pin_button")
                ) {
                    Text(
                        text = "Forgot PIN?",
                        color = DeepPurplePrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // Clean Keypad 1-9 / Cancel / 0 / Backspace
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { rowDigits ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowDigits.forEach { d ->
                            PinKeypadButton(
                                label = d,
                                bgColor = keyBg,
                                enabled = !(lockoutSeconds > 0 && mode != PinKeypadMode.CREATE_MASTER),
                                onClick = { handleDigit(d) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBiometricButton && onBiometricClick != null) {
                        val bioCap = BiometricUnlockHelper.getCapability(context)
                        Surface(
                            onClick = onBiometricClick,
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF2B1B4D) else SoftPurpleTint,
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("chat_lock_keypad_biometric_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (bioCap == BiometricCapability.FACE) Icons.Filled.Face else Icons.Filled.Fingerprint,
                                    contentDescription = "Use biometric",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Text("Cancel", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    PinKeypadButton(
                        label = "0",
                        bgColor = keyBg,
                        enabled = !(lockoutSeconds > 0 && mode != PinKeypadMode.CREATE_MASTER),
                        onClick = { handleDigit("0") }
                    )

                    Surface(
                        onClick = {
                            if (entered.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                entered = entered.dropLast(1)
                                errorText = null
                            }
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("chat_lock_keypad_backspace")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Delete digit",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PinKeypadButton(
    label: String,
    bgColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = bgColor,
        shadowElevation = 1.dp,
        modifier = Modifier
            .size(72.dp)
            .testTag("chat_lock_key_$label")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
fun SecretOrDecoyCodeScreen(
    isDecoyMode: Boolean,
    existingSettings: ChatLockSettingsRow?,
    onSaveCode: (rawCode: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val hostView = LocalView.current
    val isDark = LocalIsDarkTheme.current

    LaunchedEffect(hostView) {
        hostView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }

    var isConfirmStep by remember { mutableStateOf(false) }
    var firstCode by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var showText by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val title = if (isDecoyMode) {
        if (isConfirmStep) "Confirm decoy code" else "Create decoy code"
    } else {
        if (isConfirmStep) "Confirm secret code" else "Create secret code"
    }
    val subtitle = if (isDecoyMode) {
        "Typing this decoy code in search shows an empty Locked chats screen."
    } else {
        "A secret code lets you find hidden locked chats in the search bar."
    }

    val isValidFormat = ChatLockCrypto.isValidSecretOrDecoyCode(input)
    val confirmMatches = isConfirmStep && ChatLockCrypto.normalizeSecretOrDecoy(input) == ChatLockCrypto.normalizeSecretOrDecoy(firstCode)
    val confirmMismatch = isConfirmStep && input.isNotEmpty() && !confirmMatches

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = DeepPurplePrimary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(58.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (isConfirmStep) { isConfirmStep = false; input = ""; errorText = null } else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .imePadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )
            Text(
                text = "Use a word (min 4 characters) or emoji, make it memorable",
                fontSize = 12.5.sp,
                color = DeepPurplePrimary,
                fontWeight = FontWeight.Medium
            )
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    errorText = null
                },
                label = { Text(if (isDecoyMode) "Decoy code" else "Secret code") },
                singleLine = true,
                isError = errorText != null || confirmMismatch,
                visualTransformation = if (showText) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showText = !showText }) {
                        Icon(
                            imageVector = if (showText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showText) "Hide" else "Show"
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeepPurplePrimary,
                    errorBorderColor = MissedCallRed,
                    cursorColor = DeepPurplePrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(if (isDecoyMode) "decoy_code_input" else "secret_code_input")
            )

            when {
                errorText != null -> Text(errorText.orEmpty(), color = MissedCallRed, fontSize = 12.5.sp)
                confirmMismatch -> Text(
                    text = if (isDecoyMode) "Decoy codes don't match. Try again." else "Secret codes don't match. Try again.",
                    color = MissedCallRed,
                    fontSize = 12.5.sp
                )
                confirmMatches -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDecoyMode) "Decoy codes match" else "Secret codes match",
                        color = DeepPurplePrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    if (!isConfirmStep) {
                        val trimmed = input.trim()
                        if (!isValidFormat) {
                            errorText = "Use at least 4 characters or an emoji"
                            return@Button
                        }
                        if (trimmed.length == 4 && trimmed.all { it.isDigit() } && ChatLockCrypto.verifyPin(trimmed, existingSettings)) {
                            errorText = "Code must be different from your PIN"
                            return@Button
                        }
                        if (isDecoyMode && ChatLockCrypto.verifySecretCode(trimmed, existingSettings)) {
                            errorText = "Decoy code must be different from secret code"
                            return@Button
                        }
                        if (!isDecoyMode && ChatLockCrypto.verifyDecoyCode(trimmed, existingSettings)) {
                            errorText = "Secret code must be different from decoy code"
                            return@Button
                        }
                        firstCode = trimmed
                        input = ""
                        isConfirmStep = true
                    } else if (confirmMatches) {
                        onSaveCode(firstCode)
                    }
                },
                enabled = if (!isConfirmStep) isValidFormat else confirmMatches,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepPurplePrimary,
                    contentColor = Color.White,
                    disabledContainerColor = if (isDark) Color(0xFF2E2740) else Color(0xFFE5E7EB)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag(if (isConfirmStep) "secret_code_done_button" else "secret_code_next_button")
            ) {
                Text(if (isConfirmStep) "Done" else "Next", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPinSheet(
    userEmail: String,
    onResetNewPin: (newPin: String) -> Unit,
    onDeletePinAndUnlockAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showCreateNewPin by remember { mutableStateOf(false) }
    var showConfirmDeleteAll by remember { mutableStateOf(false) }

    if (showCreateNewPin) {
        ChatLockPinKeypadDialog(
            mode = PinKeypadMode.CREATE_MASTER,
            onPinCreated = { newPin ->
                showCreateNewPin = false
                onResetNewPin(newPin)
            },
            onDismiss = { showCreateNewPin = false }
        )
        return
    }

    if (showConfirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAll = false },
            title = { Text("Delete PIN & Unlock?", fontWeight = FontWeight.Bold) },
            text = { Text("This unlocks all locked chats and removes your Chat Lock PIN, secret code, and decoy code.") },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteAll = false
                        onDeletePinAndUnlockAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed, contentColor = Color.White)
                ) {
                    Text("Delete & Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAll = false }) { Text("Cancel") }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isDark) Color(0xFF1A0B2E) else Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Forgot PIN?",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (!verified) {
                Text(
                    text = "Enter your account password to reset or remove Chat Lock.",
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorText = null },
                    label = { Text("Account password") },
                    singleLine = true,
                    isError = errorText != null,
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = DeepPurplePrimary) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(errorText.orEmpty(), color = MissedCallRed, fontSize = 12.5.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isVerifying,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (password.isEmpty() || isVerifying) return@Button
                            isVerifying = true
                            scope.launch {
                                val res = SecurityAuthApi.verifyCurrentPassword(userEmail, password)
                                isVerifying = false
                                if (res.success) {
                                    password = ""
                                    verified = true
                                } else {
                                    errorText = res.errorMessage ?: "Incorrect password"
                                    password = ""
                                }
                            }
                        },
                        enabled = password.isNotEmpty() && !isVerifying,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary, contentColor = Color.White),
                        modifier = Modifier.weight(1.3f).height(48.dp)
                    ) {
                        if (isVerifying) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        else Text("Verify", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = "Password verified. Choose how you want to continue.",
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { showCreateNewPin = true },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Save New PIN & Unlock", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showConfirmDeleteAll = true },
                    border = BorderStroke(1.dp, MissedCallRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MissedCallRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Delete PIN & Unlock", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteChatConfirmSheet(
    peerName: String,
    hasScheduledMessages: Boolean = false,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isDark) Color(0xFF1A0B2E) else Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MissedCallRed.copy(alpha = 0.14f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MissedCallRed)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Delete chat with $peerName?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "This chat will be deleted for you only. $peerName will still see it.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )
            if (hasScheduledMessages) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarningAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Your unsent scheduled messages to $peerName will be cancelled.",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .testTag("confirm_delete_chat_button")
                ) {
                    Text("Delete chat", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * Detects 2 strong shakes within 1 second while ignoring normal walking / taxi movement.
 */
@Composable
fun PanicLockShakeEffect(
    enabled: Boolean,
    onPanicTriggered: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose {}
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose {}

        var lastShakeMs = 0L
        var shakeCount = 0
        val threshold = 18.5f // strong deliberate shake net of gravity
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val netAccel = kotlin.math.abs(sqrt((x * x + y * y + z * z).toDouble()).toFloat() - SensorManager.GRAVITY_EARTH)
                if (netAccel > threshold) {
                    val now = System.currentTimeMillis()
                    if (now - lastShakeMs < 220L) return // debounce single shake impulse
                    if (now - lastShakeMs <= 1000L) {
                        shakeCount++
                    } else {
                        shakeCount = 1
                    }
                    lastShakeMs = now
                    if (shakeCount >= 2) {
                        shakeCount = 0
                        onPanicTriggered()
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sm.unregisterListener(listener)
        }
    }
}
