package com.example.recovery

import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfileState
import com.example.network.BiometricAvailability
import com.example.network.BiometricUnlockHelper
import com.example.network.PasskeyBiometricOutcome
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

/**
 * Create / Change 6-digit Phone Recovery PIN screen (Section 2).
 * - Uses real signed-in user avatar, full name, and @username.
 * - Changing an existing PIN requires real password OR biometric re-authentication first.
 * - Never stores PIN locally or logs it; clears PIN buffers on save, cancel, or dispose.
 */
@Composable
fun PhoneRecoveryPinScreen(
    profile: UserProfileState,
    isChangeMode: Boolean,
    isDarkMode: Boolean,
    onVerifyPassword: (String, (Boolean, String?) -> Unit) -> Unit,
    onSubmitPinRpc: suspend (String) -> Result<Unit>,
    onSuccess: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var reauthPassed by remember(isChangeMode) { mutableStateOf(!isChangeMode) }
    var reauthPassword by remember { mutableStateOf("") }
    var showPasswordText by remember { mutableStateOf(false) }
    var reauthBusy by remember { mutableStateOf(false) }
    var reauthError by remember { mutableStateOf<String?>(null) }

    var step by remember { mutableStateOf(1) } // 1 = enter, 2 = confirm
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    fun wipeAllSecrets() {
        firstPin = ""
        confirmPin = ""
        reauthPassword = ""
    }

    DisposableEffect(Unit) {
        onDispose { wipeAllSecrets() }
    }

    BackHandler(enabled = !isSaving) {
        if (step == 2) {
            step = 1
            confirmPin = ""
            pinError = null
        } else {
            wipeAllSecrets()
            onCancel()
        }
    }

    val biometricAvail = remember(context) { BiometricUnlockHelper.getAvailability(context) }
    val hostActivity = remember(context) { context.findPinFragmentActivity() }
    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = if (isDarkMode) Color(0xFF171326) else Color(0xFFF9F8FE)
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    val realName = profile.fullName.ifBlank { profile.name }.ifBlank { "Account Owner" }
    val realHandle = profile.handle.let { if (it.startsWith("@")) it else "@$it" }
    val realAvatar = profile.customAvatarUri.ifBlank { profile.avatarResName }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("recovery_pin_screen")
    ) {
        // Clean Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (!isSaving) {
                        if (step == 2) {
                            step = 1
                            confirmPin = ""
                            pinError = null
                        } else {
                            wipeAllSecrets()
                            onCancel()
                        }
                    }
                },
                modifier = Modifier.testTag("recovery_pin_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = onBg
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isChangeMode) "Change Recovery PIN" else "Create Recovery PIN",
                fontFamily = InterFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = onBg
            )
        }
        HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Real user identity header
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MegaAvatar(
                            avatarResName = realAvatar,
                            name = realName,
                            size = 46.dp,
                            ownerId = profile.id
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = realName,
                                fontFamily = InterFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = onBg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = realHandle,
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                if (!reauthPassed) {
                    // Re-authentication Gate before changing PIN
                    Surface(
                        color = cardColor,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Verify identity",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Verify it's you",
                                fontFamily = InterFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = onBg
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Confirm your account password or fingerprint/face before changing your Recovery PIN.",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = muted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            if (biometricAvail == BiometricAvailability.READY && hostActivity != null) {
                                OutlinedButton(
                                    onClick = {
                                        reauthError = null
                                        BiometricUnlockHelper.showPasskeyPrompt(
                                            activity = hostActivity,
                                            title = "Verify identity",
                                            subtitle = "Confirm to change your Recovery PIN",
                                            negativeButtonText = "Use password"
                                        ) { outcome ->
                                            when (outcome) {
                                                PasskeyBiometricOutcome.Succeeded -> reauthPassed = true
                                                PasskeyBiometricOutcome.Cancelled -> Unit
                                                is PasskeyBiometricOutcome.Lockout -> {
                                                    reauthError = outcome.message
                                                }
                                                is PasskeyBiometricOutcome.FailedOrError -> {
                                                    reauthError = outcome.message
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("recovery_pin_reauth_biometric")
                                ) {
                                    Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = DeepPurplePrimary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Use Fingerprint / Face", fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            OutlinedTextField(
                                value = reauthPassword,
                                onValueChange = {
                                    reauthPassword = it
                                    reauthError = null
                                },
                                label = { Text("Account password") },
                                singleLine = true,
                                visualTransformation = if (showPasswordText) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { showPasswordText = !showPasswordText }) {
                                        Icon(
                                            imageVector = if (showPasswordText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (showPasswordText) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_pin_reauth_password_input")
                            )

                            if (!reauthError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = reauthError.orEmpty(),
                                    color = Color(0xFFDC2626),
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                enabled = !reauthBusy && reauthPassword.isNotBlank(),
                                onClick = {
                                    reauthBusy = true
                                    reauthError = null
                                    onVerifyPassword(reauthPassword) { ok, err ->
                                        reauthBusy = false
                                        if (ok) {
                                            reauthPassword = ""
                                            reauthPassed = true
                                        } else {
                                            reauthError = err ?: "Incorrect password. Try again."
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("recovery_pin_reauth_submit")
                            ) {
                                if (reauthBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("Continue", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                    return@Column
                }

                // 2-Step 6-Digit Recovery PIN Entry
                Text(
                    text = if (step == 1) "Step 1 of 2" else "Step 2 of 2",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepPurplePrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (step == 1) "Set a 6-digit PIN" else "Confirm PIN",
                    fontFamily = InterFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = onBg
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (step == 1) {
                        "Your trusted peep will enter this PIN only if this phone is lost or stolen."
                    } else {
                        "Re-enter the same 6 digits to confirm."
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = muted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                val activeValue = if (step == 1) firstPin else confirmPin
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(6) { idx ->
                        val filled = idx < activeValue.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) DeepPurplePrimary else Color.Transparent
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (filled) DeepPurplePrimary else muted.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (!pinError.isNullOrBlank()) {
                    Text(
                        text = pinError.orEmpty(),
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFDC2626),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                } else {
                    Text(
                        text = "Avoid repeated or easy sequences like 000000 or 123456.",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = muted,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (isSaving) {
                    CircularProgressIndicator(color = DeepPurplePrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Securing PIN...", color = muted, fontSize = 13.sp)
                } else {
                    RecoveryNumericKeypad(
                        isDarkMode = isDarkMode,
                        onDigit = { digit ->
                            pinError = null
                            if (step == 1) {
                                if (firstPin.length < 6) {
                                    val next = firstPin + digit
                                    firstPin = next
                                    if (next.length == 6) {
                                        if (PhoneRecoveryFormatters.isWeakPin(next)) {
                                            pinError = "PIN is too easy to guess. Avoid 000000, 111111, or 123456."
                                            firstPin = ""
                                        } else {
                                            step = 2
                                            confirmPin = ""
                                        }
                                    }
                                }
                            } else {
                                if (confirmPin.length < 6) {
                                    val nextConfirm = confirmPin + digit
                                    confirmPin = nextConfirm
                                    if (nextConfirm.length == 6) {
                                        if (nextConfirm != firstPin) {
                                            pinError = "PINs did not match. Try confirming again."
                                            confirmPin = ""
                                        } else {
                                            val candidate = nextConfirm
                                            isSaving = true
                                            scope.launch {
                                                val res = onSubmitPinRpc(candidate)
                                                wipeAllSecrets()
                                                isSaving = false
                                                res.onSuccess {
                                                    Toast.makeText(context, "Recovery PIN saved", Toast.LENGTH_SHORT).show()
                                                    onSuccess()
                                                }.onFailure { err ->
                                                    step = 1
                                                    pinError = err.message ?: "Could not save Recovery PIN. Try again."
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        onBackspace = {
                            pinError = null
                            if (step == 1 && firstPin.isNotEmpty()) {
                                firstPin = firstPin.dropLast(1)
                            } else if (step == 2 && confirmPin.isNotEmpty()) {
                                confirmPin = confirmPin.dropLast(1)
                            }
                        },
                        onClear = {
                            pinError = null
                            if (step == 1) firstPin = "" else confirmPin = ""
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun RecoveryNumericKeypad(
    isDarkMode: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    val keyBg = if (isDarkMode) Color(0xFF1F1936) else Color(0xFFF3F1FA)
    val keyFg = MaterialTheme.colorScheme.onBackground
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("Clear", "0", "⌫")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { label ->
                    Surface(
                        color = if (label == "Clear" || label == "⌫") Color.Transparent else keyBg,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable {
                                when (label) {
                                    "Clear" -> onClear()
                                    "⌫" -> onBackspace()
                                    else -> onDigit(label.first())
                                }
                            }
                            .testTag("recovery_keypad_$label")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (label) {
                                "⌫" -> Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Backspace",
                                    tint = keyFg
                                )
                                "Clear" -> Text(
                                    text = "Clear",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                else -> Text(
                                    text = label,
                                    fontFamily = InterFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = keyFg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findPinFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findPinFragmentActivity()
    else -> null
}
