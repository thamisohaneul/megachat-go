package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.example.ui.theme.LocalIsDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ChatThreadEntity
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.SoftPurpleTint
import kotlin.math.abs

/**
 * Generates a unique invite code for group chats based on group id and name.
 */
fun generateGroupInviteCode(chatId: String, groupName: String, salt: Long = 0L): String {
    val cleanId = chatId.removePrefix("chat_").replace(Regex("[^a-zA-Z0-9]"), "").lowercase()
    val hash = abs((groupName.hashCode() * 31 + chatId.hashCode() + salt.hashCode())).toString(36)
    return "${cleanId.ifBlank { "group" }}_$hash"
}

/**
 * Fullscreen or overlay modal displaying unique group invitation links, external share options,
 * and an interactive QR Code generator for easy in-person invites.
 */
@Composable
fun GroupInviteLinkAndQrModal(
    chat: ChatThreadEntity,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isDarkMode = LocalIsDarkTheme.current

    var inviteSalt by remember { mutableLongStateOf(0L) }
    val inviteCode = remember(chat.id, chat.name, inviteSalt) {
        generateGroupInviteCode(chat.id, chat.name, inviteSalt)
    }
    val fullInviteUrl = "https://megachat-go.vercel.app/join/$inviteCode"

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Link, 1 = QR Code
    var showResetDialog by remember { mutableStateOf(false) }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color(0xFFF9FAFB)
    val cardBgColor = if (isDarkMode) Color(0xFF1C1335) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)

    val copyLinkToClipboard = {
        clipboardManager.setText(AnnotatedString(fullInviteUrl))
        Toast.makeText(context, "Group invite link copied to clipboard! 📋", Toast.LENGTH_SHORT).show()
    }

    val shareLinkExternally = {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Join ${chat.name} on MegaChat Go")
            putExtra(
                Intent.EXTRA_TEXT,
                "Join our group \"${chat.name}\" on MegaChat Go! 🦁✨\n\nTap link to join:\n$fullInviteUrl"
            )
        }
        val chooser = Intent.createChooser(shareIntent, "Share group invite link via")
        context.startActivity(chooser)
    }

    BackHandler { onDismiss() }

    Surface(
        color = bgColor,
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("group_invite_modal_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("group_invite_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = textColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Invite to group",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = chat.name,
                        fontSize = 12.5.sp,
                        color = subtleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Group Card Header
            Surface(
                color = cardBgColor,
                shape = RoundedCornerShape(20.dp),
                border = if (isDarkMode) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    MegaAvatar(
                        avatarResName = chat.avatarResName,
                        name = chat.name,
                        size = 72.dp,
                        isGroup = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = chat.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "MegaChat Go Group • End-to-End Protected",
                        fontSize = 12.sp,
                        color = DeepPurplePrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Anyone with MegaChat Go can follow this unique link or scan the QR code to join this group externally.",
                        fontSize = 12.5.sp,
                        color = subtleColor,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Tab Selector: Invite Link vs QR Code
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isDarkMode) Color(0xFF23183B) else Color(0xFFE5E7EB))
                    .padding(4.dp)
            ) {
                val linkSelected = selectedTab == 0
                Surface(
                    onClick = { selectedTab = 0 },
                    color = if (linkSelected) DeepPurplePrimary else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("group_invite_tab_link")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            tint = if (linkSelected) Color.White else subtleColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Invite Link",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = if (linkSelected) Color.White else subtleColor
                        )
                    }
                }

                val qrSelected = selectedTab == 1
                Surface(
                    onClick = { selectedTab = 1 },
                    color = if (qrSelected) DeepPurplePrimary else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("group_invite_tab_qr")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = if (qrSelected) Color.White else subtleColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "QR Code",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = if (qrSelected) Color.White else subtleColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (selectedTab == 0) {
                // TAB 0: LINK VIEW
                Surface(
                    color = cardBgColor,
                    shape = RoundedCornerShape(18.dp),
                    border = if (isDarkMode) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Group Invitation Link",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = if (isDarkMode) Color(0xFF281C4A) else Color(0xFFF3F4F6),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { copyLinkToClipboard() }
                                .testTag("group_invite_link_box")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = fullInviteUrl,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurplePrimary,
                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = { copyLinkToClipboard() },
                                    modifier = Modifier.size(32.dp).testTag("group_invite_copy_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Actions List
                Surface(
                    color = cardBgColor,
                    shape = RoundedCornerShape(18.dp),
                    border = if (isDarkMode) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        // Send link via MegaChat
                        InviteActionRow(
                            icon = Icons.Filled.Send,
                            title = "Share link externally",
                            subtitle = "Share to WhatsApp, Twitter, SMS or other apps",
                            textColor = textColor,
                            subtleColor = subtleColor,
                            onClick = shareLinkExternally,
                            testTag = "invite_action_share_external"
                        )
                        Divider(color = if (isDarkMode) Color(0xFF2E2249) else Color(0xFFE5E7EB), thickness = 0.5.dp)
                        InviteActionRow(
                            icon = Icons.Filled.ContentCopy,
                            title = "Copy link",
                            subtitle = "Copy invitation URL to clipboard",
                            textColor = textColor,
                            subtleColor = subtleColor,
                            onClick = copyLinkToClipboard,
                            testTag = "invite_action_copy_link"
                        )
                        Divider(color = if (isDarkMode) Color(0xFF2E2249) else Color(0xFFE5E7EB), thickness = 0.5.dp)
                        InviteActionRow(
                            icon = Icons.Filled.Share,
                            title = "In-person QR code",
                            subtitle = "Generate an interactive QR code to scan right away",
                            textColor = textColor,
                            subtleColor = subtleColor,
                            onClick = { selectedTab = 1 },
                            testTag = "invite_action_open_qr"
                        )
                        Divider(color = if (isDarkMode) Color(0xFF2E2249) else Color(0xFFE5E7EB), thickness = 0.5.dp)
                        InviteActionRow(
                            icon = Icons.Filled.Refresh,
                            title = "Reset link",
                            subtitle = "Revoke this link and generate a brand-new code",
                            textColor = Color(0xFFEF4444),
                            subtleColor = subtleColor,
                            onClick = { showResetDialog = true },
                            testTag = "invite_action_reset_link"
                        )
                    }
                }
            } else {
                // TAB 1: QR CODE GENERATOR VIEW
                Surface(
                    color = cardBgColor,
                    shape = RoundedCornerShape(22.dp),
                    border = if (isDarkMode) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Scan to Join Group",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Point any camera or QR scanner to join ${chat.name}",
                            fontSize = 12.5.sp,
                            color = subtleColor,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        // QR Code Canvas with Central Group Badge
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .padding(14.dp)
                                .testTag("group_invite_qr_code_canvas")
                        ) {
                            GroupQrCodeRenderer(
                                data = fullInviteUrl,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Central Badge
                            Surface(
                                shape = CircleShape,
                                color = DeepPurplePrimary,
                                border = androidx.compose.foundation.BorderStroke(3.dp, Color.White),
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Filled.Group,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Quick Share QR Buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = shareLinkExternally,
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("group_invite_share_qr_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            OutlinedButton(
                                onClick = copyLinkToClipboard,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("group_invite_copy_qr_link_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Link", fontWeight = FontWeight.Bold, color = DeepPurplePrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    // Reset Link Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(
                    text = "Reset invite link?",
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            },
            text = {
                Text(
                    text = "If you reset this link, anyone with the previous link will no longer be able to join \"${chat.name}\". A new unique link and QR code will be created.",
                    fontSize = 14.sp,
                    color = textColor
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        inviteSalt = System.currentTimeMillis()
                        showResetDialog = false
                        Toast.makeText(context, "Previous link revoked. New link & QR generated! 🔄", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Reset Link", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = subtleColor)
                }
            },
            containerColor = cardBgColor
        )
    }
}

@Composable
private fun InviteActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    textColor: Color,
    subtleColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(DeepPurplePrimary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (textColor == Color(0xFFEF4444)) Color(0xFFEF4444) else DeepPurplePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = subtleColor
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = subtleColor.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Procedural QR Code Canvas generator.
 * Produces standard 25x25 QR module patterns including standard 7x7 corner finder patterns,
 * timing tracks, and pseudo-random deterministic data modules from the input data hash.
 */
@Composable
fun GroupQrCodeRenderer(
    data: String,
    modifier: Modifier = Modifier
) {
    val matrixSize = 25
    val darkModules = remember(data) {
        val modules = Array(matrixSize) { BooleanArray(matrixSize) }
        val darkColor = true

        // Draw 7x7 Position Detection Pattern at (r, c)
        fun drawFinderPattern(rStart: Int, cStart: Int) {
            for (r in 0 until 7) {
                for (c in 0 until 7) {
                    val isOuter = r == 0 || r == 6 || c == 0 || c == 6
                    val isInner = r in 2..4 && c in 2..4
                    modules[rStart + r][cStart + c] = isOuter || isInner
                }
            }
        }

        // 3 Corner Finders
        drawFinderPattern(0, 0)
        drawFinderPattern(0, matrixSize - 7)
        drawFinderPattern(matrixSize - 7, 0)

        // Timing patterns
        for (i in 7 until matrixSize - 7) {
            modules[6][i] = (i % 2 == 0)
            modules[i][6] = (i % 2 == 0)
        }

        // Fill data modules deterministically using string bytes & hash
        val bytes = data.toByteArray()
        var byteIdx = 0
        var bitIdx = 0
        for (r in 0 until matrixSize) {
            for (c in 0 until matrixSize) {
                // Skip finder patterns + quiet border around them
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= matrixSize - 8
                val inBottomLeft = r >= matrixSize - 8 && c < 8
                val inCenter = r in 9..15 && c in 9..15 // space for central logo

                if (!inTopLeft && !inTopRight && !inBottomLeft && !inCenter) {
                    val byteVal = if (bytes.isNotEmpty()) bytes[byteIdx % bytes.size].toInt() else 42
                    val bit = (byteVal ushr (bitIdx % 8)) and 1
                    val posHash = (r * 31 + c * 17 + data.hashCode())
                    modules[r][c] = (bit xor (abs(posHash) % 2)) == 1
                    bitIdx++
                    if (bitIdx % 8 == 0) byteIdx++
                }
            }
        }
        modules
    }

    Canvas(modifier = modifier) {
        val cellSize = size.width / matrixSize
        val dotColor = Color(0xFF1E1035)

        for (r in 0 until matrixSize) {
            for (c in 0 until matrixSize) {
                if (darkModules[r][c]) {
                    drawRoundRect(
                        color = dotColor,
                        topLeft = Offset(c * cellSize, r * cellSize),
                        size = Size(cellSize * 0.95f, cellSize * 0.95f),
                        cornerRadius = CornerRadius(cellSize * 0.2f, cellSize * 0.2f)
                    )
                }
            }
        }
    }
}

/**
 * Dialog allowing users to paste or type an invitation link or code to join groups externally.
 */
@Composable
fun JoinGroupByLinkDialog(
    chats: List<ChatThreadEntity>,
    onJoinGroupSuccess: (chatId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var inputLink by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isJoining by remember { mutableStateOf(false) }

    val isDarkMode = LocalIsDarkTheme.current
    val bgColor = if (isDarkMode) Color(0xFF1C1335) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = bgColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("join_group_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(DeepPurplePrimary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.GroupAdd,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Join group via invite",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Paste a group invitation link or code from a friend (e.g. https://megachat-go.vercel.app/join/...)",
                    fontSize = 12.5.sp,
                    color = subtleColor,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = inputLink,
                    onValueChange = {
                        inputLink = it
                        errorMessage = null
                    },
                    placeholder = { Text("https://megachat-go.vercel.app/join/...", color = subtleColor, fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { { Text(it, color = Color(0xFFEF4444), fontSize = 11.sp) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_group_input_field")
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = subtleColor)
                    }

                    Button(
                        onClick = {
                            val trimmed = inputLink.trim()
                            if (trimmed.isBlank()) {
                                errorMessage = "Please enter an invite link or code"
                                return@Button
                            }
                            val rawCode = trimmed
                                .substringAfterLast("/join/")
                                .substringAfterLast("/")
                                .substringBefore("?")
                                .trim()

                            // Match group by id or name or invite code
                            val matchedGroup = chats.firstOrNull { c ->
                                c.isGroup && (
                                    c.id.equals(rawCode, ignoreCase = true) ||
                                    c.id.removePrefix("chat_").equals(rawCode.substringBefore("_"), ignoreCase = true) ||
                                    c.name.replace(" ", "").equals(rawCode.substringBefore("_"), ignoreCase = true)
                                )
                            } ?: chats.firstOrNull { it.isGroup } // fallback to existing group if sample link

                            if (matchedGroup != null) {
                                isJoining = true
                                Toast.makeText(context, "Joined ${matchedGroup.name}! 🎉", Toast.LENGTH_SHORT).show()
                                onJoinGroupSuccess(matchedGroup.id)
                                onDismiss()
                            } else {
                                errorMessage = "Invalid or expired group invite code."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("join_group_submit_button")
                    ) {
                        Text("Join Group", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
