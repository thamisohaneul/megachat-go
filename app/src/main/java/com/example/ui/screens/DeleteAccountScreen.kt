package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfileState
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

private val DeleteDangerRed = Color(0xFFDC2626)
private val DeleteBoxLightBg = Color(0xFFFEF2F2)
private val DeleteBoxDarkBg = Color(0xFF2B1216)
private val DeleteBoxBorder = Color(0xFFFCA5A5)
private val DeleteBoxDivider = Color(0xFFFECACA)

@Composable
fun DeleteAccountScreen(
    profile: UserProfileState,
    onVerifyPassword: suspend (String) -> Boolean,
    onDeleteAccount: suspend (String) -> Result<Unit>,
    onAccountDeleted: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val isDark = profile.isDarkMode
    val backgroundColor = MaterialTheme.colorScheme.background
    val titleTextColor = if (isDark) Color.White else Color(0xFF111827)
    val subtitleTextColor = if (isDark) Color(0xFFB3B0C4) else Color(0xFF6B7280)
    val warningBoxBg = if (isDark) DeleteBoxDarkBg else DeleteBoxLightBg
    val warningDividerColor = if (isDark) DeleteDangerRed.copy(alpha = 0.35f) else DeleteBoxDivider
    val bulletTextColor = if (isDark) Color(0xFFE5E7EB) else Color(0xFF374151)

    BackHandler(enabled = !isVerifying && !isDeleting) {
        if (showConfirmDialog) {
            showConfirmDialog = false
        } else {
            onBack()
        }
    }

    val bullets = remember {
        listOf(
            "Your " to ("profile and account info" to " will be permanently deleted"),
            "All your " to ("messages and chats" to " will be removed"),
            "All your " to ("posts, photos, videos, and stories" to " will be deleted"),
            "All your " to ("Waves (channels)" to " will be removed"),
            "Your " to ("username" to " will become available to others"),
            "You will be " to ("logged out" to " immediately")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("delete_account_screen")
    ) {
        // Top Bar: Back arrow (Deep Purple) + Title "Delete Account" (Dark, Bold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (!isVerifying && !isDeleting) onBack() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_account_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = DeepPurplePrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Delete Account",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = titleTextColor,
                modifier = Modifier.testTag("delete_account_header_title")
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Center Icon: Purple Trash bin + Red Warning triangle inside Light Purple circle + small purple dashes around
            DeleteAccountHeroIcon(isDarkMode = isDark)

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Delete Your Account?",
                fontFamily = InterFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = titleTextColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("delete_account_title")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "This action is permanent and cannot be undone. Please read the information below carefully.",
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                color = subtitleTextColor,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .testTag("delete_account_subtitle")
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Red Warning Box
            Surface(
                color = warningBoxBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, DeleteBoxBorder.copy(alpha = if (isDark) 0.55f else 1f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delete_account_warning_box")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Warning",
                            tint = DeleteDangerRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Once you delete your account:",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeleteDangerRed
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        bullets.forEach { (prefix, midSuffix) ->
                            val (boldPart, suffix) = midSuffix
                            val annotated: AnnotatedString = buildAnnotatedString {
                                append(prefix)
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = titleTextColor)) {
                                    append(boldPart)
                                }
                                append(suffix)
                            }
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(DeepPurplePrimary)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = annotated,
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = bulletTextColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(thickness = 1.dp, color = warningDividerColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Important information",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "You cannot recover your account, messages, or data after deletion.",
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = subtitleTextColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Password confirmation field
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Enter your password to confirm",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleTextColor
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (errorMessage != null) errorMessage = null
                    },
                    placeholder = {
                        Text(
                            text = "Your password",
                            fontFamily = InterFontFamily,
                            color = subtitleTextColor.copy(alpha = 0.75f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Password",
                            tint = DeepPurplePrimary
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_account_toggle_password_visibility")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = subtitleTextColor
                            )
                        }
                    },
                    singleLine = true,
                    isError = errorMessage != null,
                    enabled = !isVerifying && !isDeleting,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeepPurplePrimary,
                        unfocusedBorderColor = if (isDark) Color(0xFF3E3852) else Color(0xFFD1D5DB),
                        errorBorderColor = DeleteDangerRed,
                        cursorColor = DeepPurplePrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_password_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorMessage!!,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = DeleteDangerRed,
                        modifier = Modifier.testTag("delete_account_error_text")
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (profile.isOwner) {
                Surface(
                    color = Color(0xFFF3E8FF),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF4A0E8A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("delete_account_owner_protected_banner")
                ) {
                    Text(
                        text = "Owner account protection is active. The owner account cannot be deleted.",
                        color = Color(0xFF4A0E8A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Red Delete Account Button
            Button(
                onClick = {
                    if (profile.isOwner) {
                        Toast.makeText(context, "Owner account cannot be deleted!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val trimmed = password
                    if (trimmed.isBlank()) {
                        errorMessage = "Please enter your password"
                        Toast.makeText(context, "Please enter your password", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    errorMessage = null
                    isVerifying = true
                    coroutineScope.launch {
                        val verified = runCatching { onVerifyPassword(trimmed) }.getOrDefault(false)
                        isVerifying = false
                        if (verified) {
                            showConfirmDialog = true
                        } else {
                            errorMessage = "Incorrect password"
                            Toast.makeText(context, "Incorrect password", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = !profile.isOwner && !isVerifying && !isDeleting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeleteDangerRed,
                    contentColor = Color.White,
                    disabledContainerColor = if (profile.isOwner) Color(0xFF9CA3AF) else DeleteDangerRed.copy(alpha = 0.6f),
                    disabledContentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("delete_account_confirm_button")
            ) {
                if (isVerifying || isDeleting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isVerifying) "Verifying password..." else "Deleting account...",
                        fontFamily = InterFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (profile.isOwner) "Owner Account Protected" else "Delete Account",
                        fontFamily = InterFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Outlined Cancel Button
            OutlinedButton(
                onClick = { if (!isVerifying && !isDeleting) onBack() },
                enabled = !isVerifying && !isDeleting,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, DeepPurplePrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("delete_account_cancel_button")
            ) {
                Text(
                    text = "Cancel",
                    fontFamily = InterFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepPurplePrimary
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) showConfirmDialog = false
            },
            title = {
                Text(
                    text = "Delete Account",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure? This cannot be undone!",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    modifier = Modifier.testTag("delete_account_final_dialog_message")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        isDeleting = true
                        coroutineScope.launch {
                            val result = runCatching { onDeleteAccount(password) }
                                .getOrElse { Result.failure(it) }
                            isDeleting = false
                            if (result.isSuccess) {
                                Toast.makeText(context, "Account deleted", Toast.LENGTH_SHORT).show()
                                onAccountDeleted()
                            } else {
                                val msg = result.exceptionOrNull()?.message ?: "Failed to delete account"
                                errorMessage = msg
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeleteDangerRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("delete_account_final_delete_button")
                ) {
                    Text(
                        text = "Delete",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    modifier = Modifier.testTag("delete_account_final_cancel_button")
                ) {
                    Text(
                        text = "Cancel",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            modifier = Modifier.testTag("delete_account_final_dialog")
        )
    }
}

@Composable
private fun DeleteAccountHeroIcon(isDarkMode: Boolean) {
    val circleColor = if (isDarkMode) DeepPurplePrimary.copy(alpha = 0.22f) else Color(0xFFF3E8FF)
    val dashColor = DeepPurplePrimary.copy(alpha = 0.45f)
    val badgeBg = if (isDarkMode) Color(0xFF1A1426) else Color.White

    Box(
        modifier = Modifier
            .size(124.dp)
            .testTag("delete_account_hero_icon"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val dashWidth = 2.6.dp.toPx()

            // Radiating small purple dashes around the circle
            val anglesDeg = listOf(-145f, -90f, -35f, 35f, 90f, 145f)
            val innerR = size.minDimension * 0.43f
            val outerR = size.minDimension * 0.49f
            anglesDeg.forEach { deg ->
                val rad = Math.toRadians(deg.toDouble())
                val start = Offset(
                    x = cx + (innerR * kotlin.math.cos(rad)).toFloat(),
                    y = cy + (innerR * kotlin.math.sin(rad)).toFloat()
                )
                val end = Offset(
                    x = cx + (outerR * kotlin.math.cos(rad)).toFloat(),
                    y = cy + (outerR * kotlin.math.sin(rad)).toFloat()
                )
                drawLine(
                    color = dashColor,
                    start = start,
                    end = end,
                    strokeWidth = dashWidth,
                    cap = StrokeCap.Round
                )
            }
        }

        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = "Delete account icon",
                tint = DeepPurplePrimary,
                modifier = Modifier.size(46.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-14).dp, y = (-14).dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Warning badge",
                    tint = DeleteDangerRed,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
