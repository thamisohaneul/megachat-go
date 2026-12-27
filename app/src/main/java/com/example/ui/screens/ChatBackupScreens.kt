package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.UserProfileState
import com.example.network.AutoBackupFrequency
import com.example.network.BackupDestination
import com.example.network.BackupLocalPrefs
import com.example.network.ChatBackupRow
import com.example.services.formatCompactMb
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.SoftPurpleTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatBackupMainScreen(
    profile: UserProfileState,
    backupRow: ChatBackupRow?,
    hasSessionPassword: Boolean,
    isServiceRunning: Boolean,
    onRefreshMetadata: () -> Unit,
    onBackUpNow: (passwordOverride: String?) -> Unit,
    onRestoreBackup: (passwordOverride: String?) -> Unit,
    onOpenDestination: () -> Unit,
    onUpdateAutoBackup: (AutoBackupFrequency, Boolean) -> Unit,
    onToggleIncludeVideos: (Boolean) -> Unit,
    onOpenEncryptedBackup: () -> Unit,
    onDeleteBackupConfirmed: (passwordIfEncrypted: String?, (Boolean, String?) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showAutoBackupSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var pendingPasswordAction by remember { mutableStateOf<String?>(null) } // "backup" or "restore"
    var passwordPromptInput by remember { mutableStateOf("") }
    var showPromptPw by remember { mutableStateOf(false) }

    val hasBackup = backupRow?.hasCompletedBackup == true
    val isProtected = hasBackup
    val destination = backupRow?.destinationEnum ?: BackupDestination.MEGACHAT
    val autoFreq = backupRow?.autoBackupEnum ?: AutoBackupFrequency.NEVER
    val includeVideos = backupRow?.include_videos ?: false
    val isEncrypted = backupRow?.is_encrypted == true
    val driveEmail = remember(profile.id, backupRow?.google_account_email) {
        BackupLocalPrefs.getGoogleDriveEmail(context, profile.id)
            .ifBlank { backupRow?.google_account_email.orEmpty() }
    }
    val wifiOnly = remember(profile.id, showAutoBackupSheet) {
        BackupLocalPrefs.isWifiOnlyAutoBackup(context, profile.id)
    }

    val sheetBg = if (profile.isDarkMode) Color(0xFF150C26) else Color.White
    val primaryText = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
    val secondaryText = if (profile.isDarkMode) Color(0xFFB5A9D4) else Color(0xFF6B6280)
    val dividerColor = if (profile.isDarkMode) Color(0xFF2B1C48) else Color(0xFFEDE7FA)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2E1065),
                        DeepPurplePrimary,
                        Color(0xFF6D28D9)
                    )
                )
            )
            .statusBarsPadding()
            .testTag("chat_backup_main_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_backup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Text(
                    text = "Chat Backup",
                    fontFamily = InterFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_backup_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Backup options",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Backup destination", fontFamily = InterFontFamily) },
                            leadingIcon = {
                                Icon(Icons.Filled.Cloud, contentDescription = null, tint = DeepPurplePrimary)
                            },
                            onClick = {
                                showOverflowMenu = false
                                onOpenDestination()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Refresh status", fontFamily = InterFontFamily) },
                            leadingIcon = {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = DeepPurplePrimary)
                            },
                            onClick = {
                                showOverflowMenu = false
                                onRefreshMetadata()
                            }
                        )
                        if (hasBackup) {
                            DropdownMenuItem(
                                text = { Text("Delete backup", fontFamily = InterFontFamily, color = MissedCallRed) },
                                leadingIcon = {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MissedCallRed)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showDeleteDialog = true
                                }
                            )
                        }
                    }
                }
            }

            // Glowing Protected vs Muted Not Backed Up Orb + Glass Stats
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (isProtected) {
                                    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f))
                                } else {
                                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
                                }
                            )
                        )
                        .border(
                            width = 1.5.dp,
                            color = Color.White.copy(alpha = if (isProtected) 0.55f else 0.25f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isProtected) Icons.Filled.CloudDone else Icons.Filled.CloudQueue,
                        contentDescription = if (isProtected) "Backup protected" else "No backup yet",
                        tint = Color.White,
                        modifier = Modifier.size(46.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isProtected) "Protected" else "Not backed up",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (hasBackup) {
                        "Last backup • ${formatBackupTimestampLabel(backupRow?.last_backup_at)}"
                    } else {
                        "No backup yet • Protect your chats and media"
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.88f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Glass Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BackupGlassStatPill(
                        label = "Size",
                        value = if (hasBackup) formatCompactMb(backupRow?.size_bytes ?: 0L) else "0 MB",
                        modifier = Modifier.weight(1f)
                    )
                    BackupGlassStatPill(
                        label = "Chats",
                        value = if (hasBackup) "${backupRow?.chat_count ?: 0}" else "0",
                        modifier = Modifier.weight(1f)
                    )
                    BackupGlassStatPill(
                        label = "Encrypted",
                        value = if (isEncrypted) "E2E Lock" else "Standard",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // White Rounded Settings Sheet
            Surface(
                color = sheetBg,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Back up now primary gradient button
                    Button(
                        onClick = {
                            if (isEncrypted && !hasSessionPassword) {
                                pendingPasswordAction = "backup"
                                passwordPromptInput = ""
                            } else {
                                onBackUpNow(null)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("chat_backup_now_button")
                    ) {
                        Text(
                            text = if (isServiceRunning) "View backup progress" else "Back up now",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Restore button ONLY shown when a completed backup exists
                    if (hasBackup) {
                        OutlinedButton(
                            onClick = {
                                if (isEncrypted && !hasSessionPassword) {
                                    pendingPasswordAction = "restore"
                                    passwordPromptInput = ""
                                } else {
                                    onRestoreBackup(null)
                                }
                            },
                            border = BorderStroke(1.2.dp, DeepPurplePrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("chat_backup_restore_button")
                        ) {
                            Text(
                                text = "Restore backup",
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    // Backup destination
                    BackupSettingNavRow(
                        icon = Icons.Filled.Cloud,
                        title = "Backup destination",
                        subtitle = if (destination == BackupDestination.GOOGLE_DRIVE) {
                            if (driveEmail.isNotBlank()) "Google Drive • $driveEmail" else "Google Drive (Not connected)"
                        } else {
                            "MegaChat Cloud"
                        },
                        chipText = null,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = onOpenDestination,
                        testTag = "chat_backup_destination_row"
                    )

                    HorizontalDivider(color = dividerColor)

                    // Auto backup
                    BackupSettingNavRow(
                        icon = Icons.Filled.Schedule,
                        title = "Auto backup",
                        subtitle = "${autoFreq.label} • ${if (wifiOnly) "Wi-Fi only" else "Wi-Fi & mobile data"}",
                        chipText = null,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = { showAutoBackupSheet = true },
                        testTag = "chat_backup_auto_row"
                    )

                    HorizontalDivider(color = dividerColor)

                    // Include videos switch (default OFF)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleIncludeVideos(!includeVideos) }
                            .padding(vertical = 6.dp)
                            .testTag("chat_backup_include_videos_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(DeepPurplePrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Include videos",
                                fontFamily = InterFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryText
                            )
                            Text(
                                text = "Off by default to keep backups fast and compact",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                        }
                        Switch(
                            checked = includeVideos,
                            onCheckedChange = onToggleIncludeVideos,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepPurplePrimary
                            ),
                            modifier = Modifier.testTag("chat_backup_include_videos_switch")
                        )
                    }

                    HorizontalDivider(color = dividerColor)

                    // End-to-end encrypted backup
                    BackupSettingNavRow(
                        icon = Icons.Filled.EnhancedEncryption,
                        title = "End-to-end encrypted backup",
                        subtitle = if (isEncrypted) {
                            "Password-protected on your backup vault"
                        } else {
                            "Protect your backup with a personal password"
                        },
                        chipText = if (isEncrypted) "ON" else "OFF",
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = onOpenEncryptedBackup,
                        testTag = "chat_backup_e2e_row"
                    )

                    // Info note
                    Surface(
                        color = if (profile.isDarkMode) Color(0xFF21143B) else SoftPurpleTint.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Backups exclude View Once secrets and expired disappearing messages. You can leave this screen anytime while backing up continues in the background.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAutoBackupSheet) {
        AutoBackupBottomSheet(
            currentFrequency = autoFreq,
            currentWifiOnly = wifiOnly,
            primaryText = primaryText,
            secondaryText = secondaryText,
            onSave = { freq, wifi ->
                onUpdateAutoBackup(freq, wifi)
                showAutoBackupSheet = false
            },
            onDismiss = { showAutoBackupSheet = false }
        )
    }

    if (showDeleteDialog && backupRow != null) {
        DeleteBackupDialog(
            backupRow = backupRow,
            onConfirmDelete = { pw, onResult ->
                onDeleteBackupConfirmed(pw) { ok, err ->
                    onResult(ok, err)
                    if (ok) showDeleteDialog = false
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (pendingPasswordAction != null) {
        AlertDialog(
            onDismissRequest = { pendingPasswordAction = null },
            title = {
                Text(
                    text = "Encrypted backup password",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (pendingPasswordAction == "restore") {
                            "Enter your backup encryption password to restore your chats."
                        } else {
                            "Enter your backup encryption password to update your encrypted backup."
                        },
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp
                    )
                    OutlinedTextField(
                        value = passwordPromptInput,
                        onValueChange = { passwordPromptInput = it },
                        singleLine = true,
                        label = { Text("Backup password") },
                        visualTransformation = if (showPromptPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showPromptPw = !showPromptPw }) {
                                Icon(
                                    imageVector = if (showPromptPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPromptPw) "Hide password" else "Show password",
                                    tint = DeepPurplePrimary
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val action = pendingPasswordAction
                        val pw = passwordPromptInput
                        pendingPasswordAction = null
                        if (action == "restore") onRestoreBackup(pw) else onBackUpNow(pw)
                    },
                    enabled = passwordPromptInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPasswordAction = null }) {
                    Text("Cancel", color = DeepPurplePrimary)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoBackupBottomSheet(
    currentFrequency: AutoBackupFrequency,
    currentWifiOnly: Boolean,
    primaryText: Color,
    secondaryText: Color,
    onSave: (AutoBackupFrequency, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var wifiOnly by remember(currentWifiOnly) { mutableStateOf(currentWifiOnly) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("auto_backup_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Auto backup",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
            Text(
                text = "Choose how often MegaChat Go backs up automatically",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = secondaryText
            )

            Spacer(modifier = Modifier.height(4.dp))

            AutoBackupFrequency.entries.forEach { freq ->
                val selected = freq == currentFrequency
                Surface(
                    onClick = { onSave(freq, wifiOnly) },
                    color = if (selected) DeepPurplePrimary.copy(alpha = 0.12f) else Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_backup_option_${freq.dbValue}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSave(freq, wifiOnly) },
                            colors = RadioButtonDefaults.colors(selectedColor = DeepPurplePrimary)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = freq.label,
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = primaryText
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        wifiOnly = !wifiOnly
                        onSave(currentFrequency, wifiOnly)
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Back up over Wi-Fi only",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText
                    )
                    Text(
                        text = if (wifiOnly) "Waits for Wi-Fi connection" else "Allows Wi-Fi & mobile data",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }
                Switch(
                    checked = wifiOnly,
                    onCheckedChange = {
                        wifiOnly = it
                        onSave(currentFrequency, wifiOnly)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = DeepPurplePrimary
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
fun DeleteBackupDialog(
    backupRow: ChatBackupRow,
    onConfirmDelete: (passwordIfEncrypted: String?, (Boolean, String?) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Text(
                text = "Delete backup?",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                color = MissedCallRed
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "This removes your ${backupRow.destinationEnum.label} backup (${formatCompactMb(backupRow.size_bytes)}). Chats and messages on your phone will NOT be touched.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp
                )
                if (backupRow.is_encrypted) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMsg = null
                        },
                        singleLine = true,
                        label = { Text("Enter backup password to confirm") },
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showPw = !showPw }) {
                                Icon(
                                    imageVector = if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPw) "Hide password" else "Show password",
                                    tint = DeepPurplePrimary
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        color = MissedCallRed,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isDeleting = true
                    errorMsg = null
                    onConfirmDelete(password.takeIf { backupRow.is_encrypted }) { ok, err ->
                        isDeleting = false
                        if (!ok) errorMsg = err ?: "Could not delete backup"
                    }
                },
                enabled = !isDeleting && (!backupRow.is_encrypted || password.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed),
                modifier = Modifier.testTag("confirm_delete_backup_button")
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Delete backup", color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) {
                Text("Cancel", color = DeepPurplePrimary)
            }
        }
    )
}

@Composable
fun BackupDestinationScreen(
    profile: UserProfileState,
    backupRow: ChatBackupRow?,
    isAuthorizingDrive: Boolean,
    onSelectDestination: (BackupDestination, String?) -> Unit,
    onConnectGoogleAccount: () -> Unit,
    onDisconnectGoogleDrive: (deleteDriveBackup: Boolean, (Boolean, String?) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val driveEmail = remember(profile.id, backupRow?.google_account_email, isAuthorizingDrive) {
        BackupLocalPrefs.getGoogleDriveEmail(context, profile.id)
            .ifBlank { backupRow?.google_account_email.orEmpty() }
    }
    val driveName = remember(profile.id, isAuthorizingDrive) {
        BackupLocalPrefs.getGoogleDriveDisplayName(context, profile.id)
    }
    val driveAvatar = remember(profile.id, isAuthorizingDrive) {
        BackupLocalPrefs.getGoogleDriveAvatarUrl(context, profile.id)
    }
    val hasDriveToken = remember(profile.id, isAuthorizingDrive) {
        BackupLocalPrefs.getGoogleDriveAccessToken(context, profile.id).isNotBlank()
    }
    var selectedDest by remember(backupRow?.destination) {
        mutableStateOf(backupRow?.destinationEnum ?: BackupDestination.MEGACHAT)
    }
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var deleteDriveFileChoice by remember { mutableStateOf(false) }
    var isDisconnecting by remember { mutableStateOf(false) }

    val bgColor = if (profile.isDarkMode) Color(0xFF0E0819) else Color(0xFFF6F4FB)
    val cardColor = if (profile.isDarkMode) Color(0xFF1A102D) else Color.White
    val primaryText = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
    val secondaryText = if (profile.isDarkMode) Color(0xFFB5A9D4) else Color(0xFF6B6280)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("backup_destination_screen")
    ) {
        // Header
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
                    .testTag("backup_destination_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryText
                )
            }
            Text(
                text = "Backup destination",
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Purple Cloud-Shield Hero
            Surface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF3E187C), DeepPurplePrimary, DeepPurpleSecondary)))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Choose where your backup lives",
                            fontFamily = InterFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Your encrypted snapshot stays private and tied to your account",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Option 1: MegaChat Cloud
            val isMegaSelected = selectedDest == BackupDestination.MEGACHAT
            Surface(
                onClick = {
                    selectedDest = BackupDestination.MEGACHAT
                    onSelectDestination(BackupDestination.MEGACHAT, null)
                },
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    width = if (isMegaSelected) 1.6.dp else 0.8.dp,
                    color = if (isMegaSelected) DeepPurplePrimary else secondaryText.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("destination_megachat_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isMegaSelected,
                        onClick = {
                            selectedDest = BackupDestination.MEGACHAT
                            onSelectDestination(BackupDestination.MEGACHAT, null)
                        },
                        colors = RadioButtonDefaults.colors(selectedColor = DeepPurplePrimary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MegaChat Cloud",
                            fontFamily = InterFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText
                        )
                        Text(
                            text = "Private encrypted cloud vault • Built-in across all your MegaChat Go devices",
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = secondaryText
                        )
                    }
                }
            }

            // Option 2: Google Drive (AppDataFolder)
            val isDriveSelected = selectedDest == BackupDestination.GOOGLE_DRIVE
            Surface(
                onClick = {
                    selectedDest = BackupDestination.GOOGLE_DRIVE
                    if (hasDriveToken && driveEmail.isNotBlank()) {
                        onSelectDestination(BackupDestination.GOOGLE_DRIVE, driveEmail)
                    }
                },
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    width = if (isDriveSelected) 1.6.dp else 0.8.dp,
                    color = if (isDriveSelected) DeepPurplePrimary else secondaryText.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("destination_google_drive_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = isDriveSelected,
                            onClick = {
                                selectedDest = BackupDestination.GOOGLE_DRIVE
                                if (hasDriveToken && driveEmail.isNotBlank()) {
                                    onSelectDestination(BackupDestination.GOOGLE_DRIVE, driveEmail)
                                }
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = DeepPurplePrimary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Drive",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                            Text(
                                text = "Stored privately in hidden app storage — never visible in your regular Drive folders",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryText
                            )
                        }
                    }

                    if (hasDriveToken && driveEmail.isNotBlank()) {
                        Surface(
                            color = if (profile.isDarkMode) Color(0xFF23153D) else SoftPurpleTint.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (driveAvatar.isNotBlank()) {
                                        AsyncImage(
                                            model = driveAvatar,
                                            contentDescription = "Google account avatar",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(DeepPurplePrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = driveEmail.firstOrNull()?.uppercaseChar()?.toString() ?: "G",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (driveName.isNotBlank()) {
                                            Text(
                                                text = driveName,
                                                fontFamily = InterFontFamily,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = primaryText
                                            )
                                        }
                                        Text(
                                            text = driveEmail,
                                            fontFamily = InterFontFamily,
                                            fontSize = 12.5.sp,
                                            color = secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    // Purple Connected chip (NEVER green)
                                    Surface(
                                        color = DeepPurplePrimary.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "Connected",
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepPurplePrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TextButton(onClick = onConnectGoogleAccount, enabled = !isAuthorizingDrive) {
                                        Text("Change", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                                    }
                                    TextButton(onClick = { showDisconnectDialog = true }, enabled = !isAuthorizingDrive) {
                                        Text("Disconnect", color = MissedCallRed, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                selectedDest = BackupDestination.GOOGLE_DRIVE
                                onConnectGoogleAccount()
                            },
                            enabled = !isAuthorizingDrive,
                            border = BorderStroke(1.2.dp, DeepPurplePrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_google_account_button")
                        ) {
                            if (isAuthorizingDrive) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = DeepPurplePrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connecting...", color = DeepPurplePrimary)
                            } else {
                                Text("Add Google Account", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Encryption note
            Surface(
                color = if (profile.isDarkMode) Color(0xFF1E1236) else SoftPurpleTint.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "OAuth access stays on your device. MegaChat Go only requests hidden appDataFolder permission and never reads your personal Drive files.",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }
            }
        }

        // Continue button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Button(
                onClick = {
                    if (selectedDest == BackupDestination.GOOGLE_DRIVE && (!hasDriveToken || driveEmail.isBlank())) {
                        onConnectGoogleAccount()
                    } else {
                        onSelectDestination(selectedDest, driveEmail.takeIf { it.isNotBlank() })
                        onBack()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("destination_continue_button")
            ) {
                Text("Continue", fontFamily = InterFontFamily, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDisconnecting) showDisconnectDialog = false },
            title = { Text("Disconnect Google Drive?", fontFamily = InterFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Backups will switch back to MegaChat Cloud.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deleteDriveFileChoice = !deleteDriveFileChoice },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = deleteDriveFileChoice,
                            onCheckedChange = { deleteDriveFileChoice = it },
                            colors = CheckboxDefaults.colors(checkedColor = DeepPurplePrimary)
                        )
                        Text(
                            text = "Also delete existing backup.enc from Google Drive",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDisconnecting = true
                        onDisconnectGoogleDrive(deleteDriveFileChoice) { ok, _ ->
                            isDisconnecting = false
                            if (ok) {
                                selectedDest = BackupDestination.MEGACHAT
                                showDisconnectDialog = false
                            }
                        }
                    },
                    enabled = !isDisconnecting,
                    colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed)
                ) {
                    Text("Disconnect", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }, enabled = !isDisconnecting) {
                    Text("Keep connected", color = DeepPurplePrimary)
                }
            }
        )
    }
}

@Composable
private fun BackupGlassStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.78f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BackupSettingNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    chipText: String?,
    primaryText: Color,
    secondaryText: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(DeepPurplePrimary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DeepPurplePrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryText
            )
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!chipText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = SoftPurpleTint,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = chipText,
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = title,
            tint = secondaryText
        )
    }
}
