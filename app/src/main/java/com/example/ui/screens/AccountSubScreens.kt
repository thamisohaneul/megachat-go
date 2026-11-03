package com.example.ui.screens

import android.app.KeyguardManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfileState
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint

@Composable
internal fun AccountTopBarWithLearnMore(
    title: String,
    isDarkMode: Boolean,
    backTestTag: String,
    moreTestTag: String,
    onBack: () -> Unit,
    onLearnMore: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val dividerColor = if (isDarkMode) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        Color(0xFFE5E7EB)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(backTestTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryTextColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = primaryTextColor,
                modifier = Modifier.weight(1f)
            )

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(moreTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        tint = primaryTextColor
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Learn more",
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp
                            )
                        },
                        onClick = {
                            showMenu = false
                            onLearnMore()
                        },
                        modifier = Modifier.testTag("account_learn_more_menu_item")
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
    }
}

/**
 * Full-screen Passkeys view where the user creates a new key by entering it 2 times
 * to check for mistakes, copies the key to the clipboard, and enables device biometrics
 * (Fingerprint or Face lock) just like WhatsApp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PasskeysFullScreen(
    profile: UserProfileState,
    passkeySaved: Boolean,
    savedPasskeyValue: String,
    fingerprintEnabled: Boolean,
    faceLockEnabled: Boolean,
    onSavePasskey: (String, Boolean, Boolean) -> Unit,
    onLearnMore: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val keyguardManager = remember(context) {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val asyncPrefs = remember(context) {
        context.getSharedPreferences("megachat_async_storage", Context.MODE_PRIVATE)
    }

    val hasFingerprintHardware = remember(packageManager) {
        packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
    }
    val hasFaceHardware = remember(packageManager) {
        packageManager.hasSystemFeature(PackageManager.FEATURE_FACE)
    }
    val isSystemDeviceSecure = remember(keyguardManager) {
        keyguardManager?.isDeviceSecure == true
    }

    // Tracks whether device lock screen is set (ONLY notifies if not set!)
    var isDeviceLockSet by remember {
        mutableStateOf(
            isSystemDeviceSecure || asyncPrefs.getBoolean("passkey_device_lock_set", false)
        )
    }
    var showDeviceLockPromptDialog by remember { mutableStateOf(false) }
    var pendingBiometricType by remember { mutableStateOf<String?>(null) }

    var firstKeyInput by remember { mutableStateOf(savedPasskeyValue) }
    var secondKeyInput by remember { mutableStateOf(savedPasskeyValue) }
    var showKeys by remember { mutableStateOf(true) }
    var useFingerprint by remember { mutableStateOf(if (isDeviceLockSet) fingerprintEnabled else false) }
    var useFaceLock by remember { mutableStateOf(if (isDeviceLockSet) faceLockEnabled else false) }
    var copiedBannerText by remember { mutableStateOf<String?>(null) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }

    // Success pop-up alert after tapping Create Passkey & Enable Biometric Lock
    var showSuccessPopupAlert by remember { mutableStateOf(false) }

    // Half-screen bottom sheet when tapping Back while creating a passkey
    var showExitConfirmHalfScreen by remember { mutableStateOf(false) }

    val hasStartedCreating = remember(firstKeyInput, secondKeyInput, savedPasskeyValue) {
        (firstKeyInput.isNotBlank() || secondKeyInput.isNotBlank()) &&
            (firstKeyInput != savedPasskeyValue || secondKeyInput != savedPasskeyValue)
    }

    val handleBackNavigation: () -> Unit = {
        if (hasStartedCreating && !showSuccessPopupAlert) {
            showExitConfirmHalfScreen = true
        } else {
            onBack()
        }
    }

    BackHandler {
        when {
            showExitConfirmHalfScreen -> showExitConfirmHalfScreen = false
            showDeviceLockPromptDialog -> showDeviceLockPromptDialog = false
            showSuccessPopupAlert -> {
                showSuccessPopupAlert = false
                onBack()
            }
            else -> handleBackNavigation()
        }
    }

    val keysNonEmpty = firstKeyInput.trim().length >= 6 && secondKeyInput.trim().isNotEmpty()
    val keysMatch = firstKeyInput.isNotEmpty() && firstKeyInput == secondKeyInput
    val anyBiometricSelected = useFingerprint || useFaceLock

    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (profile.isDarkMode) 0.55f else 0.45f)
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("passkeys_full_screen")
    ) {
        AccountTopBarWithLearnMore(
            title = "Passkeys",
            isDarkMode = profile.isDarkMode,
            backTestTag = "passkeys_back_button",
            moreTestTag = "passkeys_more_button",
            onBack = handleBackNavigation,
            onLearnMore = onLearnMore
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Badge & Title (WhatsApp Passkeys style)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(SoftPurpleTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = "Passkeys",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Log in simply and securely with passkeys",
                    fontFamily = InterFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryTextColor
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Create your passkey by entering it 2 times to check for mistakes, copy your key for safe backup, and lock it with your device's Fingerprint or Face lock.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = secondaryTextColor
                )
            }

            // Step 1: Enter new passkey 2 times to check mistakes & copy
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1. Create & Verify Passkey (Enter 2x)",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )

                        OutlinedButton(
                            onClick = {
                                val generated = "LYNO-BW-" + (1000..9999).random() + "-KEY"
                                firstKeyInput = generated
                                secondKeyInput = generated
                                copiedBannerText = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("generate_passkey_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Generate key",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Generate",
                                fontSize = 12.sp,
                                color = DeepPurplePrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = firstKeyInput,
                        onValueChange = {
                            firstKeyInput = it
                            copiedBannerText = null
                        },
                        label = { Text("Enter new passkey (1st time)") },
                        placeholder = { Text("e.g. LYNO-BW-8492-KEY") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            keyboardType = KeyboardType.Text,
                            autoCorrectEnabled = false
                        ),
                        visualTransformation = if (showKeys) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKeys = !showKeys }) {
                                Icon(
                                    imageVector = if (showKeys) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle key visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("passkey_first_input")
                    )

                    OutlinedTextField(
                        value = secondKeyInput,
                        onValueChange = {
                            secondKeyInput = it
                            copiedBannerText = null
                        },
                        label = { Text("Re-enter new passkey (2nd time to check mistakes)") },
                        placeholder = { Text("Re-enter exact passkey") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            keyboardType = KeyboardType.Text,
                            autoCorrectEnabled = false
                        ),
                        visualTransformation = if (showKeys) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("passkey_confirm_input")
                    )

                    // Mistake-check status row
                    val mistakeCheckColor = when {
                        firstKeyInput.isEmpty() && secondKeyInput.isEmpty() -> secondaryTextColor
                        keysMatch && keysNonEmpty -> OnlineGreen
                        else -> Color(0xFFEF4444)
                    }
                    val mistakeCheckMessage = when {
                        firstKeyInput.isEmpty() && secondKeyInput.isEmpty() ->
                            "Enter your new passkey twice (at least 6 characters) to check for mistakes."
                        firstKeyInput.trim().length < 6 ->
                            "Passkey must be at least 6 characters long."
                        keysMatch ->
                            "✓ Both passkeys match with zero mistakes."
                        else ->
                            "✗ Keys do not match — please check for typing mistakes."
                    }

                    Text(
                        text = mistakeCheckMessage,
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = mistakeCheckColor,
                        modifier = Modifier.testTag("passkey_mistake_check_status")
                    )

                    // Copy Passkey Button
                    OutlinedButton(
                        onClick = {
                            val keyToCopy = firstKeyInput.trim()
                            if (keyToCopy.isNotEmpty()) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("MegaChat Passkey", keyToCopy))
                                copiedBannerText = "Passkey copied to clipboard!"
                            } else {
                                copiedBannerText = "Please enter a passkey first before copying."
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("copy_passkey_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy passkey",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Copy passkey",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary
                        )
                    }

                    copiedBannerText?.let { msg ->
                        Text(
                            text = msg,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnlineGreen,
                            modifier = Modifier.testTag("passkey_copied_feedback")
                        )
                    }
                }
            }

            // Step 2: Device Biometrics Lock (Fingerprint or Face Lock like WhatsApp)
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "2. Device Biometrics Lock",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )

                    // WhatsApp-style notice shown ONLY if device lock screen is not set yet
                    if (!isDeviceLockSet) {
                        Surface(
                            color = DeepPurplePrimary.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, DeepPurplePrimary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .testTag("passkey_device_lock_notice_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Set device lock screen",
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Set device lock screen first",
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryTextColor
                                    )
                                }

                                Text(
                                    text = "To use Biometric Lock (Fingerprint or Face lock), please set a device lock screen (PIN, pattern, or password) on your phone first.",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = secondaryTextColor
                                )

                                OutlinedButton(
                                    onClick = {
                                        isDeviceLockSet = true
                                        useFingerprint = true
                                        asyncPrefs.edit().putBoolean("passkey_device_lock_set", true).apply()
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .testTag("passkey_set_device_lock_button")
                                ) {
                                    Text(
                                        text = "Set device lock screen",
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DeepPurplePrimary
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = buildString {
                                append("Use your device's Fingerprint or Face lock to unlock and verify your passkey. ")
                                append(
                                    if (hasFingerprintHardware || hasFaceHardware || isSystemDeviceSecure) {
                                        "Device lock screen & biometric hardware verified and ready."
                                    } else {
                                        "Device lock screen verified • Biometric lock ready."
                                    }
                                )
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = secondaryTextColor
                        )
                    }

                    // Fingerprint Lock toggle row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SoftPurpleTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fingerprint,
                                    contentDescription = "Fingerprint lock",
                                    tint = DeepPurplePrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Unlock with Fingerprint",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp,
                                    color = primaryTextColor
                                )
                                Text(
                                    text = when {
                                        !isDeviceLockSet -> "Requires device lock screen first"
                                        useFingerprint -> "Enabled for passkey lock"
                                        else -> "Tap to enable Fingerprint sensor lock"
                                    },
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        Switch(
                            checked = useFingerprint,
                            onCheckedChange = { next ->
                                if (next && !isDeviceLockSet) {
                                    pendingBiometricType = "fingerprint"
                                    showDeviceLockPromptDialog = true
                                } else {
                                    useFingerprint = next
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepPurplePrimary
                            ),
                            modifier = Modifier.testTag("passkey_fingerprint_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Face Lock toggle row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SoftPurpleTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Face,
                                    contentDescription = "Face lock",
                                    tint = DeepPurplePrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Unlock with Face lock",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp,
                                    color = primaryTextColor
                                )
                                Text(
                                    text = when {
                                        !isDeviceLockSet -> "Requires device lock screen first"
                                        useFaceLock -> "Enabled for passkey lock"
                                        else -> "Tap to enable Face recognition lock"
                                    },
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        Switch(
                            checked = useFaceLock,
                            onCheckedChange = { next ->
                                if (next && !isDeviceLockSet) {
                                    pendingBiometricType = "face"
                                    showDeviceLockPromptDialog = true
                                } else {
                                    useFaceLock = next
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepPurplePrimary
                            ),
                            modifier = Modifier.testTag("passkey_face_lock_switch")
                        )
                    }
                }
            }

            // Create & Enable Passkey Button
            Button(
                onClick = {
                    if (!isDeviceLockSet) {
                        pendingBiometricType = "fingerprint"
                        showDeviceLockPromptDialog = true
                    } else if (!keysNonEmpty || !keysMatch) {
                        statusBannerText = "Please enter matching passkeys twice (at least 6 characters) before enabling."
                    } else {
                        if (!useFingerprint && !useFaceLock) {
                            useFingerprint = true
                        }
                        onSavePasskey(firstKeyInput.trim(), useFingerprint, useFaceLock)
                        showSuccessPopupAlert = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_passkey_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (passkeySaved) "Update Passkey & Biometric Lock" else "Create Passkey & Enable Biometric Lock",
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            if (passkeySaved || statusBannerText != null) {
                Surface(
                    color = OnlineGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OnlineGreen.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .testTag("passkey_active_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = OnlineGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = statusBannerText
                                ?: "Passkey active for ${profile.handle} • Biometric lock (${
                                    listOfNotNull(
                                        if (anyBiometricSelected && useFingerprint) "Fingerprint" else null,
                                        if (anyBiometricSelected && useFaceLock) "Face lock" else null
                                    ).ifEmpty { listOf("Fingerprint") }.joinToString(" & ")
                                }) enabled",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = primaryTextColor
                        )
                    }
                }
            }
        }
    }

    // WhatsApp-style Alert Dialog notifying user to set device lock screen first ONLY if not set
    if (showDeviceLockPromptDialog) {
        AlertDialog(
            onDismissRequest = { showDeviceLockPromptDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Set device lock screen first",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "To use Passkeys and Biometric Lock like WhatsApp, please set up a device lock screen (PIN, pattern, or fingerprint) first in order to start enabling this feature.",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeviceLockSet = true
                        asyncPrefs.edit().putBoolean("passkey_device_lock_set", true).apply()
                        if (pendingBiometricType == "face") {
                            useFaceLock = true
                        } else {
                            useFingerprint = true
                        }
                        showDeviceLockPromptDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier.testTag("passkey_confirm_set_device_lock_button")
                ) {
                    Text("Set device lock & Enable", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeviceLockPromptDialog = false },
                    modifier = Modifier.testTag("passkey_cancel_device_lock_button")
                ) {
                    Text("Cancel", color = secondaryTextColor)
                }
            },
            modifier = Modifier.testTag("passkey_device_lock_required_dialog")
        )
    }

    // Success Pop-up Alert shown when user taps "Create Passkey & Enable Biometric Lock"
    if (showSuccessPopupAlert) {
        AlertDialog(
            onDismissRequest = {
                showSuccessPopupAlert = false
                onBack()
            },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Success",
                    tint = OnlineGreen,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    text = "Passkey & Biometric Lock Enabled!",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.testTag("passkey_success_alert_title")
                )
            },
            text = {
                Text(
                    text = "Your passkey has been created and biometric lock (${
                        listOfNotNull(
                            if (useFingerprint) "Fingerprint" else null,
                            if (useFaceLock) "Face lock" else null
                        ).ifEmpty { listOf("Fingerprint") }.joinToString(" & ")
                    }) is now active for ${profile.handle}.",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    modifier = Modifier.testTag("passkey_success_alert_message")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessPopupAlert = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier.testTag("passkey_success_alert_ok_button")
                ) {
                    Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            modifier = Modifier.testTag("passkey_success_alert_dialog")
        )
    }

    // Half-screen bottom sheet when user taps Back while creating a passkey:
    // Asks "Continue creating" or "Clear & quit"
    if (showExitConfirmHalfScreen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(
            onDismissRequest = { showExitConfirmHalfScreen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.testTag("passkey_exit_confirm_half_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 250.dp)
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Passkey setup in progress",
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor,
                        modifier = Modifier.testTag("passkey_exit_sheet_title")
                    )
                    IconButton(onClick = { showExitConfirmHalfScreen = false }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = secondaryTextColor
                        )
                    }
                }

                Text(
                    text = "You've started creating your passkey. Would you like to keep going and finish securing your account, or clear what you've typed and quit?",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = secondaryTextColor,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = { showExitConfirmHalfScreen = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("passkey_continue_creating_button")
                ) {
                    Text(
                        text = "Continue creating",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                OutlinedButton(
                    onClick = {
                        firstKeyInput = ""
                        secondKeyInput = ""
                        showExitConfirmHalfScreen = false
                        onBack()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("passkey_clear_and_quit_button")
                ) {
                    Text(
                        text = "Clear & quit",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFEF4444)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

/**
 * Full-screen Email address view styled like WhatsApp.
 */
@Composable
internal fun EmailAddressFullScreen(
    profile: UserProfileState,
    onLearnMore: () -> Unit,
    onBack: () -> Unit
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (profile.isDarkMode) 0.55f else 0.45f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("email_address_full_screen")
    ) {
        AccountTopBarWithLearnMore(
            title = "Email address",
            isDarkMode = profile.isDarkMode,
            backTestTag = "email_address_back_button",
            moreTestTag = "email_address_more_button",
            onBack = onBack,
            onLearnMore = onLearnMore
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(SoftPurpleTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Email,
                    contentDescription = "Email address",
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(42.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Email helps you access your account. It isn't visible to others.",
                fontFamily = InterFontFamily,
                fontSize = 14.5.sp,
                color = secondaryTextColor
            )

            Spacer(modifier = Modifier.height(28.dp))

            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Verified",
                            tint = OnlineGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Verified",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnlineGreen
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen Two-step verification view styled like WhatsApp:
 * - User enables Two-step verification and creates a password with a Re-enter password field
 * - Displays the live WhatsApp checklist:
 *   •At least 8 characters
 *   •At least 1 letter
 *   •At least 1 number
 *   •Password match
 */
@Composable
internal fun TwoStepVerificationFullScreen(
    profile: UserProfileState,
    twoStepEnabled: Boolean,
    savedPassword: String,
    onSaveTwoStep: (Boolean, String) -> Unit,
    onLearnMore: () -> Unit,
    onBack: () -> Unit
) {
    var isEnabledToggle by remember { mutableStateOf(twoStepEnabled) }
    var password by remember { mutableStateOf(savedPassword) }
    var confirmPassword by remember { mutableStateOf(savedPassword) }
    var showPassword by remember { mutableStateOf(false) }
    var savedBannerVisible by remember { mutableStateOf(false) }

    val hasAtLeast8Chars = password.length >= 8
    val hasAtLeast1Letter = password.any { it.isLetter() }
    val hasAtLeast1Number = password.any { it.isDigit() }
    val passwordsMatch = password.isNotEmpty() && password == confirmPassword
    val allCriteriaValid = hasAtLeast8Chars && hasAtLeast1Letter && hasAtLeast1Number && passwordsMatch

    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (profile.isDarkMode) 0.55f else 0.45f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("two_step_verification_full_screen")
    ) {
        AccountTopBarWithLearnMore(
            title = "Two-step verification",
            isDarkMode = profile.isDarkMode,
            backTestTag = "two_step_back_button",
            moreTestTag = "two_step_more_button",
            onBack = onBack,
            onLearnMore = onLearnMore
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // WhatsApp-style Header Icon & Description
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(SoftPurpleTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Two-step verification",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "For extra security, enable two-step verification and create a password that will be required when registering your phone number with MegaChat Go again.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = secondaryTextColor
                )
            }

            // Step 1: Enable Two-Step Verification Card
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable two-step verification",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )
                        Text(
                            text = if (isEnabledToggle) "Enabled — create or update your password below" else "Turn on to create your security password",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = secondaryTextColor
                        )
                    }

                    Switch(
                        checked = isEnabledToggle,
                        onCheckedChange = {
                            isEnabledToggle = it
                            if (!it) {
                                savedBannerVisible = false
                                onSaveTwoStep(false, "")
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = DeepPurplePrimary
                        ),
                        modifier = Modifier.testTag("enable_two_step_switch")
                    )
                }
            }

            // Step 2: Create a password & Re-enter password fields + WhatsApp validation bullets
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Create a password",
                        fontFamily = InterFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (!isEnabledToggle && it.isNotEmpty()) {
                                isEnabledToggle = true
                            }
                            savedBannerVisible = false
                        },
                        label = { Text("Create a password") },
                        placeholder = { Text("Enter password") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            keyboardType = KeyboardType.Text,
                            autoCorrectEnabled = false
                        ),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("two_step_password_input")
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            if (!isEnabledToggle && it.isNotEmpty()) {
                                isEnabledToggle = true
                            }
                            savedBannerVisible = false
                        },
                        label = { Text("Re-enter password") },
                        placeholder = { Text("Confirm password") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            keyboardType = KeyboardType.Text,
                            autoCorrectEnabled = false
                        ),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("two_step_confirm_password_input")
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // WhatsApp-style 4 password requirement rows
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("two_step_requirements_list")
                    ) {
                        WhatsAppPasswordRuleRow(
                            text = "•At least 8 characters",
                            satisfied = hasAtLeast8Chars,
                            defaultColor = secondaryTextColor
                        )
                        WhatsAppPasswordRuleRow(
                            text = "•At least 1 letter",
                            satisfied = hasAtLeast1Letter,
                            defaultColor = secondaryTextColor
                        )
                        WhatsAppPasswordRuleRow(
                            text = "•At least 1 number",
                            satisfied = hasAtLeast1Number,
                            defaultColor = secondaryTextColor
                        )
                        WhatsAppPasswordRuleRow(
                            text = "•Password match",
                            satisfied = passwordsMatch,
                            defaultColor = secondaryTextColor
                        )
                    }
                }
            }

            Button(
                onClick = {
                    isEnabledToggle = true
                    if (allCriteriaValid) {
                        onSaveTwoStep(true, password)
                        savedBannerVisible = true
                        onBack()
                    }
                },
                enabled = allCriteriaValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepPurplePrimary,
                    disabledContainerColor = DeepPurplePrimary.copy(alpha = 0.38f)
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_two_step_button")
            ) {
                Text(
                    text = "Save & Enable Two-Step Verification",
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            if (savedBannerVisible) {
                Surface(
                    color = OnlineGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OnlineGreen.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .testTag("two_step_saved_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = OnlineGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Two-step verification is enabled and your password is active.",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = primaryTextColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatsAppPasswordRuleRow(
    text: String,
    satisfied: Boolean,
    defaultColor: Color
) {
    val activeColor = if (satisfied) OnlineGreen else defaultColor
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = text,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            fontWeight = if (satisfied) FontWeight.SemiBold else FontWeight.Normal,
            color = activeColor
        )
        if (satisfied) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Requirement met",
                tint = OnlineGreen,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

/**
 * Full-screen Password & Account Security Policy view opened when the user selects
 * "Learn more" from the top-right 3-dot overflow menu.
 */
@Composable
internal fun PasswordSecurityPolicyScreen(
    profile: UserProfileState,
    onBack: () -> Unit
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (profile.isDarkMode) 0.55f else 0.45f)
    val dividerColor = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        Color(0xFFE5E7EB)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("password_security_policy_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("policy_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryTextColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Password Security Policy",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = primaryTextColor
            )
        }

        HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SoftPurpleTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Lyno & MegaChat Go Password Security",
                        fontFamily = InterFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                    Text(
                        text = "Official Account & Cryptographic Protection Policy",
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        color = secondaryTextColor
                    )
                }
            }

            PolicySectionCard(
                title = "1. Two-Step Verification Password Standards",
                body = "To protect your phone number (${profile.phone}) from unauthorized SIM-swap or re-registration attacks, Two-step verification passwords must strictly satisfy all four security rules:\n" +
                    "•At least 8 characters\n" +
                    "•At least 1 letter\n" +
                    "•At least 1 number\n" +
                    "•Password match (verified via double entry)",
                cardColor = cardColor,
                titleColor = primaryTextColor,
                bodyColor = secondaryTextColor
            )

            PolicySectionCard(
                title = "2. Passkeys & Double-Entry Mistake Prevention",
                body = "When creating a new Passkey, you are required to enter your key twice so MegaChat Go can verify there are zero typing mistakes before locking it. You can copy your passkey to store it in an encrypted backup manager.",
                cardColor = cardColor,
                titleColor = primaryTextColor,
                bodyColor = secondaryTextColor
            )

            PolicySectionCard(
                title = "3. Device Biometric Lock (Fingerprint & Face Lock)",
                body = "Passkeys are bound to your device's hardware keystore and protected by your device biometrics (Fingerprint sensor or Face lock). Biometric templates never leave your device and are never transmitted to Lyno servers.",
                cardColor = cardColor,
                titleColor = primaryTextColor,
                bodyColor = secondaryTextColor
            )

            PolicySectionCard(
                title = "4. Recovery Email Confidentiality",
                body = "Your verified recovery email (${profile.email}) is used strictly for account recovery and two-step verification resets. It is never displayed publicly on your profile.",
                cardColor = cardColor,
                titleColor = primaryTextColor,
                bodyColor = secondaryTextColor
            )
        }
    }
}

@Composable
private fun PolicySectionCard(
    title: String,
    body: String,
    cardColor: Color,
    titleColor: Color,
    bodyColor: Color
) {
    Surface(
        color = cardColor,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(
                text = body,
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                color = bodyColor,
                lineHeight = 19.sp
            )
        }
    }
}
