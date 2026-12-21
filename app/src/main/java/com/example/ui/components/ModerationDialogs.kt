package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.BanUserEdgeResult
import com.example.security.BannedAccountState
import com.example.security.ModerationConstants
import com.example.security.UserWarningRow
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

private val ModerationPurple = Color(0xFF4A0E8A)
private val ModerationDangerRed = Color(0xFFDC2626)
private val ModerationWarnAmber = Color(0xFFD97706)

@Composable
fun WarnUserDialog(
    targetDisplayLabel: String = "",
    onDismiss: () -> Unit,
    onSendWarning: suspend (warningText: String) -> BanUserEdgeResult,
    onSuccess: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedSuggestion by remember { mutableStateOf<String?>(null) }
    var customText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val chosenText = customText.trim().ifBlank { selectedSuggestion.orEmpty().trim() }
    val canSend = chosenText.isNotBlank() && !isSending

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = ModerationWarnAmber,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Warn this user",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (targetDisplayLabel.isNotBlank()) {
                    Text(
                        text = targetDisplayLabel,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ModerationConstants.SUGGESTED_WARNINGS.forEachIndexed { idx, suggestion ->
                    val isSelected = selectedSuggestion == suggestion && customText.isBlank()
                    Surface(
                        color = if (isSelected) ModerationPurple.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.8.dp,
                            color = if (isSelected) ModerationPurple else Color(0xFFD1D5DB)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isSending) {
                                selectedSuggestion = suggestion
                                errorMessage = null
                            }
                            .testTag("warn_suggestion_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = suggestion,
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = ModerationPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = customText,
                    onValueChange = {
                        customText = it
                        errorMessage = null
                    },
                    placeholder = {
                        Text(
                            text = "Or type your own warning...",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp
                        )
                    },
                    enabled = !isSending,
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ModerationPurple,
                        cursorColor = ModerationPurple
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("warn_custom_text_field")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ModerationDangerRed,
                        modifier = Modifier.testTag("warn_error_text")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!canSend) return@Button
                    isSending = true
                    errorMessage = null
                    coroutineScope.launch {
                        val result = onSendWarning(chosenText)
                        isSending = false
                        if (result.ok) {
                            onSuccess()
                        } else {
                            errorMessage = result.error?.takeIf { it.isNotBlank() }
                                ?: result.message?.takeIf { it.isNotBlank() }
                                ?: "Failed to send warning"
                        }
                    }
                },
                enabled = canSend,
                colors = ButtonDefaults.buttonColors(containerColor = ModerationPurple),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("send_warning_button")
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = "Send Warning",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSending,
                modifier = Modifier.testTag("cancel_warning_button")
            ) {
                Text("Cancel", fontFamily = InterFontFamily)
            }
        }
    )
}

@Composable
fun BanUserDurationDialog(
    targetDisplayLabel: String = "",
    onDismiss: () -> Unit,
    onSelectDuration: suspend (durationCode: String, durationLabel: String) -> BanUserEdgeResult,
    onSuccess: (durationLabel: String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var activeDurationCode by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val isBusy = activeDurationCode != null

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = null,
                    tint = ModerationDangerRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ban User",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (targetDisplayLabel.isNotBlank()) {
                    Text(
                        text = targetDisplayLabel,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ModerationConstants.BAN_DURATION_OPTIONS.forEach { (label, code) ->
                    val isForever = code == "forever"
                    val isThisLoading = activeDurationCode == code
                    if (isForever) {
                        Button(
                            onClick = {
                                if (isBusy) return@Button
                                activeDurationCode = code
                                errorMessage = null
                                coroutineScope.launch {
                                    val result = onSelectDuration(code, label)
                                    activeDurationCode = null
                                    if (result.ok) {
                                        onSuccess(label)
                                    } else {
                                        errorMessage = result.error?.takeIf { it.isNotBlank() }
                                            ?: result.message?.takeIf { it.isNotBlank() }
                                            ?: "Failed to ban user"
                                    }
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = ModerationDangerRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("ban_duration_$code")
                        ) {
                            if (isThisLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = label,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                if (isBusy) return@OutlinedButton
                                activeDurationCode = code
                                errorMessage = null
                                coroutineScope.launch {
                                    val result = onSelectDuration(code, label)
                                    activeDurationCode = null
                                    if (result.ok) {
                                        onSuccess(label)
                                    } else {
                                        errorMessage = result.error?.takeIf { it.isNotBlank() }
                                            ?: result.message?.takeIf { it.isNotBlank() }
                                            ?: "Failed to ban user"
                                    }
                                }
                            },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, ModerationDangerRed.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("ban_duration_$code")
                        ) {
                            if (isThisLoading) {
                                CircularProgressIndicator(
                                    color = ModerationDangerRed,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = label,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = ModerationDangerRed
                            )
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ModerationDangerRed,
                        modifier = Modifier.testTag("ban_error_text")
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.testTag("cancel_ban_button")
            ) {
                Text("Cancel", fontFamily = InterFontFamily)
            }
        }
    )
}

@Composable
fun UnreadWarningDialog(
    warning: UserWarningRow,
    onAcknowledge: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(
                text = "⚠️ Warning from MegaChat Go",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Text(
                text = warning.warning_text.ifBlank { "Please follow MegaChat Go community guidelines." },
                fontFamily = InterFontFamily,
                fontSize = 14.5.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        confirmButton = {
            Button(
                onClick = onAcknowledge,
                colors = ButtonDefaults.buttonColors(containerColor = ModerationPurple),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("warning_acknowledge_button")
            ) {
                Text(
                    text = "I Understand",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    )
}

@Composable
fun BannedAccountScreen(
    state: BannedAccountState,
    onSwitchAccount: () -> Unit = {},
    onBackToSignIn: () -> Unit
) {
    // Prevent Back button from bypassing the banned screen
    androidx.activity.compose.BackHandler(enabled = true) { }
    val cleanUntil = state.bannedUntil?.trim().orEmpty()
    val isPermanent = cleanUntil.isBlank() || cleanUntil.equals("null", ignoreCase = true)
    val durationPhrase = ModerationConstants.formatDurationPhrase(state.bannedUntil)
    val loginAgainText = ModerationConstants.formatLoginAgainDateTime(state.bannedUntil)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .testTag("banned_account_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, ModerationDangerRed.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ModerationDangerRed.copy(alpha = 0.12f),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = "Account banned",
                            tint = ModerationDangerRed,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                Text(
                    text = if (isPermanent) "Account Banned" else "Account Suspended",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isPermanent) {
                        "Your account has been banned permanently."
                    } else {
                        "Your account is suspended for $durationPhrase."
                    },
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = ModerationDangerRed,
                    textAlign = TextAlign.Center
                )
                if (!isPermanent && !loginAgainText.isNullOrBlank()) {
                    Text(
                        text = "You can log in again on $loginAgainText.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
                if (!state.reason.isNullOrBlank()) {
                    Text(
                        text = "Reason: ${state.reason.orEmpty().trim()}",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onSwitchAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = ModerationPurple),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("banned_switch_account_button")
                ) {
                    Text(
                        text = "Switch account",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                OutlinedButton(
                    onClick = onBackToSignIn,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("banned_ok_logout_button")
                ) {
                    Text(
                        text = "OK / Log out",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
