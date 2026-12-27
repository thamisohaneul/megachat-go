package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.backup.BackupCrypto
import com.example.backup.BackupLockoutManager
import com.example.backup.PasswordStrengthLevel
import com.example.data.UserProfileState
import com.example.network.BackupDestination
import com.example.network.BackupLocalPrefs
import com.example.network.ChatBackupRow
import com.example.services.BackupOperationMode
import com.example.services.BackupServiceUiState
import com.example.services.formatCompactMb
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.SoftPurpleTint
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EncryptedBackupScreen(
    profile: UserProfileState,
    backupRow: ChatBackupRow?,
    onEnableOrChangePassword: (newPw: String, currentPwIfEncrypted: String?, (Boolean, String?) -> Unit) -> Unit,
    onTurnOffEncryption: (currentPw: String, (Boolean, String?) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isCurrentlyEncrypted = backupRow?.is_encrypted == true
    val hasCompletedRemoteBackup = backupRow?.hasCompletedBackup == true

    var mode by remember(isCurrentlyEncrypted) {
        mutableStateOf(if (isCurrentlyEncrypted) "manage" else "setup") // "manage" | "setup" | "turn_off"
    }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrentPw by remember { mutableStateOf(false) }
    var showNewPw by remember { mutableStateOf(false) }
    var showConfirmPw by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showLearnMoreSheet by remember { mutableStateOf(false) }
    var lockoutSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(profile.id, mode, errorMsg) {
        lockoutSec = BackupLockoutManager.getRemainingLockoutSeconds(context, profile.id)
        while (lockoutSec > 0) {
            delay(1000L)
            lockoutSec = BackupLockoutManager.getRemainingLockoutSeconds(context, profile.id)
        }
    }

    val validation = remember(newPassword) { BackupCrypto.validateBackupPassword(newPassword) }
    val passwordsMatch = newPassword.isNotBlank() && newPassword == confirmPassword

    val bgColor = if (profile.isDarkMode) Color(0xFF0E0819) else Color(0xFFF6F4FB)
    val cardColor = if (profile.isDarkMode) Color(0xFF1A102D) else Color.White
    val primaryText = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
    val secondaryText = if (profile.isDarkMode) Color(0xFFB5A9D4) else Color(0xFF6B6280)
    val pinkBg = if (profile.isDarkMode) Color(0xFF341226) else Color(0xFFFCE7F3)
    val pinkText = if (profile.isDarkMode) Color(0xFFF9A8D4) else Color(0xFF9D174D)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("encrypted_backup_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("encrypted_backup_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = primaryText)
            }
            Text(
                text = "Encrypted backup",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Purple Shield Lock Hero
            Surface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF3E187C), DeepPurplePrimary, DeepPurpleSecondary)))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EnhancedEncryption,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isCurrentlyEncrypted) {
                                "End-to-end encryption is ON"
                            } else {
                                "Lock your backup with a password"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Only you can unlock this backup when restoring on a new phone.",
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = Color.White.copy(alpha = 0.86f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (mode == "manage") {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Your cloud backup is encrypted with your personal password.",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            color = primaryText
                        )
                        Button(
                            onClick = {
                                mode = "setup"
                                errorMsg = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Change backup password", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                mode = "turn_off"
                                errorMsg = null
                            },
                            border = BorderStroke(1.dp, MissedCallRed),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Turn off encrypted backup", color = MissedCallRed, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isCurrentlyEncrypted && hasCompletedRemoteBackup) {
                            OutlinedTextField(
                                value = currentPassword,
                                onValueChange = {
                                    currentPassword = it
                                    errorMsg = null
                                },
                                label = { Text("Current backup password") },
                                singleLine = true,
                                visualTransformation = if (showCurrentPw) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { showCurrentPw = !showCurrentPw }) {
                                        Icon(
                                            imageVector = if (showCurrentPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle current password"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (mode == "setup") {
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = {
                                    newPassword = it
                                    errorMsg = null
                                },
                                label = { Text("Create password (8+ chars, letters & numbers)") },
                                singleLine = true,
                                visualTransformation = if (showNewPw) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { showNewPw = !showNewPw }) {
                                        Icon(
                                            imageVector = if (showNewPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle password"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("encrypted_backup_password_input")
                            )

                            if (newPassword.isNotEmpty()) {
                                val meterColor = when (validation.level) {
                                    PasswordStrengthLevel.TOO_SHORT, PasswordStrengthLevel.WEAK -> MissedCallRed
                                    PasswordStrengthLevel.FAIR -> Color(0xFF9333EA)
                                    PasswordStrengthLevel.STRONG, PasswordStrengthLevel.VERY_STRONG -> DeepPurplePrimary
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LinearProgressIndicator(
                                        progress = { validation.level.fraction },
                                        color = meterColor,
                                        trackColor = DeepPurplePrimary.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                    Text(
                                        text = "${validation.level.label} • ${validation.helperText}",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp,
                                        color = meterColor,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    errorMsg = null
                                },
                                label = { Text("Confirm password") },
                                singleLine = true,
                                visualTransformation = if (showConfirmPw) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { showConfirmPw = !showConfirmPw }) {
                                        Icon(
                                            imageVector = if (showConfirmPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle confirm password"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("encrypted_backup_confirm_input")
                            )

                            if (confirmPassword.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (passwordsMatch) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (passwordsMatch) DeepPurplePrimary else MissedCallRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (passwordsMatch) "Passwords match" else "Passwords do not match",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        color = if (passwordsMatch) DeepPurplePrimary else MissedCallRed,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pink Unrecoverable Password Warning Card
            Surface(
                color = pinkBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = pinkText, modifier = Modifier.size(20.dp))
                    Text(
                        text = "If you forget this password, we can't reset or recover your encrypted backup.",
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pinkText
                    )
                }
            }

            if (lockoutSec > 0) {
                Text(
                    text = "Too many wrong password attempts. Try again in ${lockoutSec}s.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = MissedCallRed,
                    fontWeight = FontWeight.SemiBold
                )
            } else if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = MissedCallRed,
                    fontWeight = FontWeight.Medium
                )
            }

            TextButton(onClick = { showLearnMoreSheet = true }) {
                Text("Learn more about backup encryption", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
            }
        }

        if (mode != "manage") {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Button(
                    onClick = {
                        isSubmitting = true
                        errorMsg = null
                        if (mode == "turn_off") {
                            onTurnOffEncryption(currentPassword) { ok, err ->
                                isSubmitting = false
                                if (ok) onBack() else errorMsg = err
                            }
                        } else {
                            onEnableOrChangePassword(
                                newPassword,
                                currentPassword.takeIf { isCurrentlyEncrypted }
                            ) { ok, err ->
                                isSubmitting = false
                                if (ok) onBack() else errorMsg = err
                            }
                        }
                    },
                    enabled = !isSubmitting && lockoutSec == 0 && if (mode == "turn_off") {
                        currentPassword.isNotBlank()
                    } else {
                        validation.isValid && passwordsMatch && (!isCurrentlyEncrypted || !hasCompletedRemoteBackup || currentPassword.isNotBlank())
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (mode == "turn_off") MissedCallRed else DeepPurplePrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("encrypted_backup_submit_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = when {
                                mode == "turn_off" -> "Turn off encrypted backup"
                                isCurrentlyEncrypted -> "Update encryption password"
                                else -> "Turn on"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showLearnMoreSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(
            onDismissRequest = { showLearnMoreSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "How MegaChat Go encrypts backups",
                    fontFamily = InterFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
                Text(
                    text = "Your chat history, folder structure, and preferences are compressed and sealed with AES-256-GCM encryption derived from your password on-device before leaving your phone.",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = secondaryText
                )
                Text(
                    text = "Neither MegaChat Cloud nor Google Drive can read your messages or reset your password.",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = secondaryText
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
fun BackupProgressScreen(
    profile: UserProfileState,
    serviceState: BackupServiceUiState,
    onCancel: () -> Unit,
    onContinueUsingApp: () -> Unit,
    onRetry: () -> Unit,
    onSwitchToMegaChatCloud: () -> Unit,
    onReconnectDrive: () -> Unit,
    onDone: () -> Unit
) {
    BackHandler { onContinueUsingApp() }

    val isDark = profile.isDarkMode
    val bgColor = if (isDark) Color(0xFF0E0819) else Color(0xFFF6F4FB)
    val cardColor = if (isDark) Color(0xFF1A102D) else Color.White
    val primaryText = if (isDark) Color.White else Color(0xFF1A0B2E)
    val secondaryText = if (isDark) Color(0xFFB5A9D4) else Color(0xFF6B6280)

    val isRestore = serviceState.mode == BackupOperationMode.RESTORING
    val titleText = when {
        serviceState.isFinished && isRestore -> "Restore complete"
        serviceState.isFinished -> "Backup complete"
        serviceState.isCancelled -> "Backup cancelled"
        serviceState.errorMessage != null -> if (isRestore) "Restore paused" else "Backup paused"
        isRestore -> "Restoring backup"
        else -> "Backing up"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("backup_progress_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onContinueUsingApp,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = primaryText)
            }
            Text(
                text = titleText,
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF4C1D95), DeepPurplePrimary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (serviceState.isFinished) Icons.Filled.CheckCircle else Icons.Filled.CloudSync,
                    contentDescription = titleText,
                    tint = Color.White,
                    modifier = Modifier.size(54.dp)
                )
            }

            Text(
                text = "${serviceState.percent}%",
                fontFamily = InterFontFamily,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DeepPurplePrimary,
                modifier = Modifier.testTag("backup_progress_percent")
            )

            Surface(
                color = cardColor,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = serviceState.stageLabel.ifBlank { "Syncing encrypted vault" },
                        fontFamily = InterFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )

                    LinearProgressIndicator(
                        progress = { (serviceState.percent / 100f).coerceIn(0f, 1f) },
                        color = DeepPurplePrimary,
                        trackColor = DeepPurplePrimary.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    val sizeSubtitle = if (serviceState.totalBytes > 0L) {
                        "${formatCompactMb(serviceState.processedBytes)} of ${formatCompactMb(serviceState.totalBytes)}"
                    } else {
                        "Destination: ${serviceState.destination.label}"
                    }
                    Text(
                        text = sizeSubtitle,
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        color = secondaryText
                    )

                    val summary = serviceState.restoreSummary
                    if (serviceState.isFinished && summary != null) {
                        HorizontalDivider()
                        Text(
                            text = "${summary.chatsRestored} chats • ${summary.messagesRestored} messages • ${summary.mediaItemsCount} media links restored",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary
                        )
                    }

                    if (!serviceState.errorMessage.isNullOrBlank()) {
                        HorizontalDivider()
                        Text(
                            text = serviceState.errorMessage,
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = MissedCallRed,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (serviceState.isRunning) {
                Text(
                    text = "Backup runs in the background so you can keep messaging safely.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = secondaryText,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (serviceState.isRunning) {
                Button(
                    onClick = onContinueUsingApp,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("continue_using_megachat_button")
                ) {
                    Text("Continue using MegaChat", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                }

                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_backup_button")
                ) {
                    Text("Cancel", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                }
            } else if (serviceState.isDriveQuotaFull) {
                Button(
                    onClick = onSwitchToMegaChatCloud,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Switch to MegaChat Cloud", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Retry Google Drive", color = DeepPurplePrimary)
                }
            } else if (serviceState.isDriveAuthExpired) {
                Button(
                    onClick = onReconnectDrive,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Reconnect Google Drive", fontWeight = FontWeight.Bold)
                }
            } else if (serviceState.errorMessage != null) {
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Retry", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("backup_progress_done_button")
                ) {
                    Text("Done", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                }
            }
        }
    }
}

@Composable
fun BackupFoundVaultScreen(
    profile: UserProfileState,
    backupRow: ChatBackupRow?,
    serviceState: BackupServiceUiState,
    isAuthorizingDrive: Boolean = false,
    onConnectGoogleAccount: () -> Unit,
    onRestore: (password: String?) -> Unit,
    onSkip: () -> Unit,
    onContinueAfterRestore: () -> Unit
) {
    BackHandler { onSkip() }

    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var lockoutSec by remember { mutableIntStateOf(0) }
    var localError by remember { mutableStateOf<String?>(null) }

    val isDriveBackup = backupRow?.destinationEnum == BackupDestination.GOOGLE_DRIVE
    val hasDriveToken = remember(profile.id, backupRow, serviceState.isDriveAuthExpired, isAuthorizingDrive) {
        BackupLocalPrefs.getGoogleDriveAccessToken(context, profile.id).isNotBlank()
    }
    val driveEmail = remember(profile.id, backupRow?.google_account_email, isAuthorizingDrive) {
        BackupLocalPrefs.getGoogleDriveEmail(context, profile.id)
            .ifBlank { backupRow?.google_account_email.orEmpty() }
    }

    LaunchedEffect(profile.id, serviceState.isWrongPassword) {
        if (serviceState.isWrongPassword) {
            val sec = BackupLockoutManager.recordFailedAttempt(context, profile.id)
            if (sec > 0) {
                localError = "Too many wrong password attempts. Try again in 5 minutes."
            } else {
                val left = 5 - BackupLockoutManager.getFailedAttempts(context, profile.id)
                localError = "Incorrect backup password ($left attempts remaining)"
            }
        }
        lockoutSec = BackupLockoutManager.getRemainingLockoutSeconds(context, profile.id)
        while (lockoutSec > 0) {
            delay(1000L)
            lockoutSec = BackupLockoutManager.getRemainingLockoutSeconds(context, profile.id)
        }
    }

    val isRestoreSuccess = serviceState.mode == BackupOperationMode.RESTORING && serviceState.isFinished
    val sheetBg = if (profile.isDarkMode) Color(0xFF150C26) else Color.White
    val primaryText = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
    val secondaryText = if (profile.isDarkMode) Color(0xFFB5A9D4) else Color(0xFF6B6280)
    val pinkBg = if (profile.isDarkMode) Color(0xFF341226) else Color(0xFFFCE7F3)
    val pinkText = if (profile.isDarkMode) Color(0xFFF9A8D4) else Color(0xFF9D174D)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2E1065), DeepPurplePrimary, Color(0xFF7C3AED))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("backup_found_vault_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRestoreSuccess) Icons.Filled.CheckCircle else Icons.Filled.Shield,
                    contentDescription = "Backup vault",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }

            Text(
                text = if (isRestoreSuccess) "Chats restored" else "Backup found",
                fontFamily = InterFontFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )

            Text(
                text = "Your chats • ${profile.handle.ifBlank { profile.name }}",
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.88f)
            )

            // Vault Details Card
            Surface(
                color = sheetBg,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isRestoreSuccess && serviceState.restoreSummary != null) {
                        val s = serviceState.restoreSummary
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DeepPurplePrimary)
                            Text(
                                text = "All set! Your vault is restored.",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                        }
                        VaultDetailRow("Chats restored", "${s.chatsRestored}", primaryText, secondaryText)
                        VaultDetailRow("Messages restored", "${s.messagesRestored}", primaryText, secondaryText)
                        VaultDetailRow("Media references", "${s.mediaItemsCount}", primaryText, secondaryText)

                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onContinueAfterRestore,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("backup_found_continue_button")
                        ) {
                            Text("Continue", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                        }
                    } else {
                        VaultDetailRow(
                            "Destination",
                            if (isDriveBackup) "Google Drive${if (driveEmail.isNotBlank()) " ($driveEmail)" else ""}" else "MegaChat Cloud",
                            primaryText,
                            secondaryText
                        )
                        VaultDetailRow("Size", formatCompactMb(backupRow?.size_bytes ?: 0L), primaryText, secondaryText)
                        VaultDetailRow("Chats", "${backupRow?.chat_count ?: 0}", primaryText, secondaryText)
                        VaultDetailRow("Last backup", formatBackupTimestampLabel(backupRow?.last_backup_at), primaryText, secondaryText)
                        VaultDetailRow(
                            "Encrypted",
                            if (backupRow?.is_encrypted == true) "End-to-end encrypted" else "Standard encryption",
                            primaryText,
                            secondaryText
                        )

                        if (isDriveBackup && !hasDriveToken) {
                            OutlinedButton(
                                onClick = onConnectGoogleAccount,
                                enabled = !isAuthorizingDrive,
                                border = BorderStroke(1.2.dp, DeepPurplePrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                if (isAuthorizingDrive) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = DeepPurplePrimary, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Connecting...", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                                } else {
                                    Icon(Icons.Filled.Cloud, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sign in to Google Drive", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (backupRow?.is_encrypted == true) {
                            HorizontalDivider()
                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    localError = null
                                },
                                label = { Text("Encrypted backup password") },
                                singleLine = true,
                                visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    autoCorrectEnabled = false
                                ),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showPw = !showPw },
                                        modifier = Modifier.testTag("backup_found_password_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (showPw) "Hide password" else "Show password",
                                            tint = DeepPurplePrimary
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("backup_found_password_input")
                            )
                            Surface(color = pinkBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = pinkText, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Forgot password? Encrypted backups can't be reset or recovered.",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp,
                                        color = pinkText
                                    )
                                }
                            }
                        }

                        if (lockoutSec > 0) {
                            Text(
                                text = "Too many wrong attempts. Try again in ${lockoutSec}s.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = MissedCallRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else if (!localError.isNullOrBlank()) {
                            Text(
                                text = localError!!,
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = MissedCallRed
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = {
                                onRestore(password.takeIf { backupRow?.is_encrypted == true })
                            },
                            enabled = lockoutSec == 0 &&
                                (!isDriveBackup || hasDriveToken) &&
                                (backupRow?.is_encrypted != true || password.isNotBlank()) &&
                                !serviceState.isRunning,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("backup_found_restore_button")
                        ) {
                            if (serviceState.isRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Restoring ${serviceState.percent}%", fontWeight = FontWeight.Bold)
                            } else {
                                Text("Restore", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                            }
                        }

                        TextButton(
                            onClick = onSkip,
                            enabled = !serviceState.isRunning,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_found_skip_button")
                        ) {
                            Text("Skip for now", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultDetailRow(
    label: String,
    value: String,
    primaryText: Color,
    secondaryText: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontFamily = InterFontFamily, fontSize = 13.5.sp, color = secondaryText)
        Text(text = value, fontFamily = InterFontFamily, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = primaryText)
    }
}
