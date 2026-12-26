package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.example.data.UserProfileState
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily

private enum class AccountSubScreen {
    MAIN,
    PASSKEYS,
    EMAIL_ADDRESS,
    TWO_STEP_VERIFICATION,
    PASSWORD_SECURITY_POLICY,
    DELETE_ACCOUNT
}

/**
 * Full-screen Account settings view ("Login and security" -> Passkeys, Email address, Two-step verification)
 * with WhatsApp-style full-screen sub-pages and a 3-dot overflow menu ("Learn more") that opens the
 * Password Security Policy screen.
 */
@Composable
fun AccountSettingsScreen(
    profile: UserProfileState,
    onOpenAuthScreen: () -> Unit,
    onVerifyPassword: suspend (String) -> Boolean = { false },
    onDeleteAccount: suspend (String) -> Result<Unit> = { Result.failure(Exception("Account deletion unavailable")) },
    onAccountDeleted: () -> Unit = {},
    onChangePassword: () -> Unit = {},
    onBack: () -> Unit
) {
    var currentSubScreen by remember { mutableStateOf(AccountSubScreen.MAIN) }
    var previousSubScreenBeforePolicy by remember { mutableStateOf(AccountSubScreen.MAIN) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    // Persisted session state for Passkeys & Two-step verification
    var passkeySaved by remember { mutableStateOf(false) }
    var savedPasskeyValue by remember { mutableStateOf("") }
    var fingerprintEnabled by remember { mutableStateOf(true) }
    var faceLockEnabled by remember { mutableStateOf(false) }

    var twoStepEnabled by remember { mutableStateOf(false) }
    var savedTwoStepPassword by remember { mutableStateOf("") }

    BackHandler {
        when (currentSubScreen) {
            AccountSubScreen.MAIN -> onBack()
            AccountSubScreen.PASSWORD_SECURITY_POLICY -> {
                currentSubScreen = previousSubScreenBeforePolicy
            }
            else -> {
                currentSubScreen = AccountSubScreen.MAIN
            }
        }
    }

    val openSecurityPolicy: () -> Unit = {
        previousSubScreenBeforePolicy = currentSubScreen
        currentSubScreen = AccountSubScreen.PASSWORD_SECURITY_POLICY
    }

    when (currentSubScreen) {
        AccountSubScreen.PASSKEYS -> {
            PasskeysFullScreen(
                profile = profile,
                passkeySaved = passkeySaved,
                savedPasskeyValue = savedPasskeyValue,
                fingerprintEnabled = fingerprintEnabled,
                faceLockEnabled = faceLockEnabled,
                onSavePasskey = { key, useFp, useFace ->
                    savedPasskeyValue = key
                    fingerprintEnabled = useFp
                    faceLockEnabled = useFace
                    passkeySaved = true
                },
                onLearnMore = openSecurityPolicy,
                onBack = { currentSubScreen = AccountSubScreen.MAIN }
            )
            return
        }

        AccountSubScreen.EMAIL_ADDRESS -> {
            EmailAddressFullScreen(
                profile = profile,
                onLearnMore = openSecurityPolicy,
                onBack = { currentSubScreen = AccountSubScreen.MAIN }
            )
            return
        }

        AccountSubScreen.TWO_STEP_VERIFICATION -> {
            TwoStepVerificationFullScreen(
                profile = profile,
                twoStepEnabled = twoStepEnabled,
                savedPassword = savedTwoStepPassword,
                onSaveTwoStep = { enabled, pwd ->
                    twoStepEnabled = enabled
                    savedTwoStepPassword = pwd
                },
                onLearnMore = openSecurityPolicy,
                onBack = { currentSubScreen = AccountSubScreen.MAIN }
            )
            return
        }

        AccountSubScreen.PASSWORD_SECURITY_POLICY -> {
            PasswordSecurityPolicyScreen(
                profile = profile,
                onBack = { currentSubScreen = previousSubScreenBeforePolicy }
            )
            return
        }

        AccountSubScreen.DELETE_ACCOUNT -> {
            DeleteAccountScreen(
                profile = profile,
                onVerifyPassword = onVerifyPassword,
                onDeleteAccount = onDeleteAccount,
                onAccountDeleted = onAccountDeleted,
                onBack = { currentSubScreen = AccountSubScreen.MAIN }
            )
            return
        }

        AccountSubScreen.MAIN -> Unit
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        Color(0xFFE5E7EB)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("account_settings_screen")
    ) {
        // Top App Bar: Left Back Arrow + "Account" title + Right 3-dot Menu ("Learn more")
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
                    .testTag("account_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryTextColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = com.example.data.LocalAppLanguage.current.localizedStrings.accountTitle,
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = primaryTextColor,
                modifier = Modifier
                    .weight(1f)
                    .testTag("account_header_title")
            )

            Box {
                IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("account_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        tint = primaryTextColor
                    )
                }

                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Change password",
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            onChangePassword()
                        },
                        modifier = Modifier.testTag("account_change_password_menu_item")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Learn more",
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            openSecurityPolicy()
                        },
                        modifier = Modifier.testTag("account_learn_more_menu_item")
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

        // Section Header: "Login and security"
        Text(
            text = "Login and security",
            fontFamily = InterFontFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = secondaryTextColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .testTag("account_login_and_security_header")
        )

        HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

        // 1. Passkeys (Opens full-screen Passkeys creation & biometric lock screen)
        AccountOptionRow(
            title = "Passkeys",
            icon = { PasskeysLineIcon(tint = DeepPurplePrimary) },
            textColor = primaryTextColor,
            onClick = { currentSubScreen = AccountSubScreen.PASSKEYS },
            testTag = "account_row_passkeys"
        )

        // 2. Email address (Opens full-screen Email address screen)
        AccountOptionRow(
            title = "Email address",
            icon = { EmailEnvelopeLineIcon(tint = DeepPurplePrimary) },
            textColor = primaryTextColor,
            onClick = { currentSubScreen = AccountSubScreen.EMAIL_ADDRESS },
            testTag = "account_row_email"
        )

        // 3. Two-step verification (Opens full-screen WhatsApp-style Two-step verification screen)
        AccountOptionRow(
            title = "Two-step verification",
            icon = { TwoStepPadlockCheckLineIcon(tint = DeepPurplePrimary, backgroundColor = backgroundColor) },
            textColor = primaryTextColor,
            onClick = { currentSubScreen = AccountSubScreen.TWO_STEP_VERIFICATION },
            testTag = "account_row_two_step"
        )

        // 4. Delete Account
        AccountOptionRow(
            title = "Delete Account",
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete Account",
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(22.dp)
                )
            },
            textColor = Color(0xFFDC2626),
            iconBgColor = Color(0xFFDC2626).copy(alpha = 0.12f),
            onClick = { currentSubScreen = AccountSubScreen.DELETE_ACCOUNT },
            testTag = "account_row_delete_account"
        )

        HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
    }
}

@Composable
private fun AccountOptionRow(
    title: String,
    icon: @Composable () -> Unit,
    textColor: Color,
    iconBgColor: Color = DeepPurplePrimary.copy(alpha = 0.14f),
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBgColor),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Normal,
            color = textColor
        )
    }
}

/**
 * Custom Passkeys icon: person silhouette (circle head + curved shoulder arc)
 * with a vertical key beside it.
 */
@Composable
private fun PasskeysLineIcon(tint: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()

        // Person head circle (top-left)
        drawCircle(
            color = tint,
            radius = w * 0.17f,
            center = Offset(w * 0.36f, h * 0.28f),
            style = Stroke(width = stroke)
        )

        // Person shoulders / body arch (bottom-left)
        val bodyPath = Path().apply {
            moveTo(w * 0.10f, h * 0.78f)
            cubicTo(
                w * 0.10f, h * 0.56f,
                w * 0.62f, h * 0.56f,
                w * 0.62f, h * 0.78f
            )
            close()
        }
        drawPath(
            path = bodyPath,
            color = tint,
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )

        // Key circular bow (middle-right)
        val keyCenter = Offset(w * 0.78f, h * 0.46f)
        val keyRadius = w * 0.12f
        drawCircle(
            color = tint,
            radius = keyRadius,
            center = keyCenter,
            style = Stroke(width = stroke * 0.95f)
        )

        // Key vertical shaft & teeth pointing down
        val shaftX = keyCenter.x
        val shaftTop = keyCenter.y + keyRadius
        val shaftBottom = h * 0.88f
        drawLine(
            color = tint,
            start = Offset(shaftX, shaftTop),
            end = Offset(shaftX, shaftBottom),
            strokeWidth = stroke * 0.95f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(shaftX, h * 0.74f),
            end = Offset(shaftX + w * 0.10f, h * 0.74f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(shaftX, h * 0.85f),
            end = Offset(shaftX + w * 0.12f, h * 0.85f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Custom Email address envelope icon.
 */
@Composable
private fun EmailEnvelopeLineIcon(tint: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()

        // Outer rounded rectangle envelope
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.80f, h * 0.56f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
            style = Stroke(width = stroke)
        )

        // Envelope V-flap
        val flap = Path().apply {
            moveTo(w * 0.12f, h * 0.26f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.88f, h * 0.26f)
        }
        drawPath(
            path = flap,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Custom Two-step verification icon: padlock outline with a small check badge at bottom-right.
 */
@Composable
private fun TwoStepPadlockCheckLineIcon(
    tint: Color,
    backgroundColor: Color
) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()

        // Shackle arch at top
        val shackleRect = Rect(
            left = w * 0.26f,
            top = h * 0.10f,
            right = w * 0.64f,
            bottom = h * 0.50f
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = shackleRect.topLeft,
            size = shackleRect.size,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.26f, h * 0.30f),
            end = Offset(w * 0.26f, h * 0.44f),
            strokeWidth = stroke
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.64f, h * 0.30f),
            end = Offset(w * 0.64f, h * 0.44f),
            strokeWidth = stroke
        )

        // Lock body rectangle
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.44f),
            size = Size(w * 0.58f, h * 0.42f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = stroke)
        )

        // Small check circle badge overlapping bottom-right corner
        val badgeCenter = Offset(w * 0.72f, h * 0.74f)
        val badgeRadius = w * 0.20f
        drawCircle(
            color = backgroundColor,
            radius = badgeRadius + 1.5.dp.toPx(),
            center = badgeCenter
        )
        drawCircle(
            color = tint,
            radius = badgeRadius,
            center = badgeCenter
        )

        // Checkmark inside badge
        val checkPath = Path().apply {
            moveTo(badgeCenter.x - badgeRadius * 0.42f, badgeCenter.y + badgeRadius * 0.02f)
            lineTo(badgeCenter.x - badgeRadius * 0.10f, badgeCenter.y + badgeRadius * 0.34f)
            lineTo(badgeCenter.x + badgeRadius * 0.46f, badgeCenter.y - badgeRadius * 0.30f)
        }
        drawPath(
            path = checkPath,
            color = backgroundColor,
            style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
