package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfileState
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint

private data class SocialShareApp(
    val id: String,
    val name: String,
    val icon: ImageVector,
    val accentColor: Color,
    val description: String
)

/**
 * Builds the logged-in user's real invite and account deep-link:
 * `https://megachat-go.vercel.app/@username` (strictly 1x `@` only).
 */
fun buildLoggedAccountShareLink(profile: UserProfileState): String {
    val clean = profile.handle.removePrefix("@").trim().ifBlank {
        profile.name.trim().lowercase().replace("[^a-z0-9_]+".toRegex(), "_").ifBlank { "user" }
    }
    return "https://megachat-go.vercel.app/@$clean"
}

/**
 * Modern Rebuilt Invite a Friend screen for MegaChat Go V1:
 * - Top: Big illustration / icon + "Invite friends to MegaChat Go" + "Share MegaChat Go with friends and connect together!"
 * - Middle: Card with logged-in user's real link: `https://megachat-go.vercel.app/@username` (1x `@` only).
 * - Action Buttons: [Copy Link], [Share via...] (system share sheet), [Invite via Contacts] (PickContact()).
 * - Bottom: Social apps list (WhatsApp, Facebook, Instagram, Telegram, X, SMS) with pre-filled link & safe chooser fallback.
 */
@Composable
fun InviteFriendScreen(
    profile: UserProfileState,
    onOpenAccountFromLink: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val userLink = remember(profile.handle, profile.name) {
        buildLoggedAccountShareLink(profile)
    }
    val inviteShareText = remember(userLink) {
        "Join me on MegaChat Go!\nProfile: $userLink\nDownload: https://thamisohaneul.github.io/megachat-go/"
    }

    var copiedBanner by remember { mutableStateOf(false) }

    // Zero-permission Contact Picker Contract
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { contactUri ->
        if (contactUri != null) {
            runCatching {
                val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("smsto:")
                    putExtra("sms_body", inviteShareText)
                }
                context.startActivity(smsIntent)
            }.onFailure {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, inviteShareText)
                }
                context.startActivity(Intent.createChooser(fallbackIntent, "Invite contact to MegaChat Go"))
            }
        }
    }

    val copyLinkToClipboard: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("MegaChat Go Invite Link", userLink)
        clipboard.setPrimaryClip(clip)
        copiedBanner = true
        Toast.makeText(context, "Invite link copied to clipboard!", Toast.LENGTH_SHORT).show()
    }

    val openSystemShareSheet: () -> Unit = {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, inviteShareText)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Invite friends to MegaChat Go")
        context.startActivity(shareIntent)
    }

    val openSocialApp: (SocialShareApp) -> Unit = { app ->
        when (app.id) {
            "whatsapp" -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://send?text=" + Uri.encode(inviteShareText)))
                runCatching { context.startActivity(intent) }.onFailure { openSystemShareSheet() }
            }
            "telegram" -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/share/url?url=" + Uri.encode(userLink) + "&text=" + Uri.encode("Join me on MegaChat Go!")))
                runCatching { context.startActivity(intent) }.onFailure { openSystemShareSheet() }
            }
            "facebook" -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/sharer/sharer.php?u=" + Uri.encode(userLink)))
                runCatching { context.startActivity(intent) }.onFailure { openSystemShareSheet() }
            }
            "x" -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://twitter.com/intent/tweet?text=" + Uri.encode(inviteShareText)))
                runCatching { context.startActivity(intent) }.onFailure { openSystemShareSheet() }
            }
            "instagram" -> {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, inviteShareText)
                    setPackage("com.instagram.android")
                }
                runCatching { context.startActivity(intent) }.onFailure { openSystemShareSheet() }
            }
            "sms" -> {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                    putExtra("sms_body", inviteShareText)
                }
                runCatching { context.startActivity(intent) }.onFailure { openSystemShareSheet() }
            }
            else -> openSystemShareSheet()
        }
    }

    val socialApps = remember {
        listOf(
            SocialShareApp(
                id = "whatsapp",
                name = "WhatsApp",
                icon = Icons.AutoMirrored.Filled.Chat,
                accentColor = Color(0xFF25D366),
                description = "Share directly to WhatsApp chats & status"
            ),
            SocialShareApp(
                id = "facebook",
                name = "Facebook",
                icon = Icons.Filled.Share,
                accentColor = Color(0xFF1877F2),
                description = "Post invite link on Facebook feed"
            ),
            SocialShareApp(
                id = "instagram",
                name = "Instagram",
                icon = Icons.Filled.CameraAlt,
                accentColor = Color(0xFFE4405F),
                description = "Share to Instagram DMs or stories"
            ),
            SocialShareApp(
                id = "telegram",
                name = "Telegram",
                icon = Icons.Filled.Send,
                accentColor = Color(0xFF229ED9),
                description = "Send to Telegram contacts and channels"
            ),
            SocialShareApp(
                id = "x",
                name = "X (Twitter)",
                icon = Icons.Filled.Share,
                accentColor = Color(0xFF0F1419),
                description = "Post to your followers on X"
            ),
            SocialShareApp(
                id = "sms",
                name = "Messages / SMS",
                icon = Icons.AutoMirrored.Filled.Chat,
                accentColor = Color(0xFF10B981),
                description = "Text invite directly to phone numbers"
            )
        )
    }

    BackHandler {
        onBack()
    }

    val pageBackground = MaterialTheme.colorScheme.background
    val cardBackground = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.surface
    } else {
        Color.White
    }
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackground)
            .testTag("invite_friend_screen")
    ) {
        // Top App Bar
        Surface(
            color = if (profile.isDarkMode) Color(0xFF1A0B2E) else Color.White,
            tonalElevation = 1.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("invite_friend_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = com.example.data.LocalAppLanguage.current.localizedStrings.inviteFriendTitle,
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("invite_friend_header_title")
                    )
                }

                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top: Big illustration / icon + Headline + Subtitle
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invite_friend_hero_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        DeepPurplePrimary,
                                        Color(0xFF9333EA)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Invite friends to MegaChat Go",
                        fontFamily = InterFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("invite_friend_hero_title")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Share MegaChat Go with friends and connect together!",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = secondaryTextColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("invite_friend_hero_subtitle")
                    )
                }
            }

            // Middle: Card with logged-in user's real link
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invite_friend_link_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MegaAvatar(
                            avatarResName = profile.avatarResName,
                            name = profile.name,
                            size = 46.dp
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.fullName.ifBlank { profile.name },
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@${profile.handle.removePrefix("@")}",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = DeepPurplePrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Surface(
                            color = SoftPurpleTint,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Your Profile",
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor)

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "YOUR PERSONAL INVITE LINK",
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Link Container Box
                    Surface(
                        color = if (profile.isDarkMode) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        } else {
                            Color(0xFFF6F4FB)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = DeepPurplePrimary.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { copyLinkToClipboard() }
                            .testTag("invite_friend_link_box")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = userLink,
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("invite_friend_user_link_text")
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Icon(
                                imageVector = if (copiedBanner) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = "Copy Link",
                                tint = if (copiedBanner) OnlineGreen else DeepPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (copiedBanner) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = OnlineGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Link copied! Ready to paste into any chat or post.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = OnlineGreen
                            )
                        }
                    }
                }
            }

            // Buttons: [Copy Link], [Share via...], [Invite via Contacts]
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invite_friend_actions_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // [Share via...] Primary Button
                    Button(
                        onClick = openSystemShareSheet,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepPurplePrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("invite_share_via_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share via...",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // [Copy Link] Button
                        OutlinedButton(
                            onClick = copyLinkToClipboard,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("invite_copy_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Copy Link",
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor
                            )
                        }

                        // [Invite via Contacts] Button (Zero permission PickContact)
                        Button(
                            onClick = { contactPickerLauncher.launch(null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (profile.isDarkMode) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    Color(0xFFEDE9FE)
                                },
                                contentColor = DeepPurplePrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("invite_via_contacts_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Contacts,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Contacts",
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                        }
                    }
                }
            }

            // Bottom: Apps list (WhatsApp, Facebook, Instagram, Telegram, X, SMS)
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invite_social_apps_card")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "OR SHARE DIRECTLY TO APPS",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )

                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor)

                    socialApps.forEachIndexed { index, app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openSocialApp(app) }
                                .padding(horizontal = 16.dp, vertical = 13.dp)
                                .testTag("invite_social_app_${app.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(app.accentColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = app.icon,
                                    contentDescription = app.name,
                                    tint = app.accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.name,
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = app.description,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Share to ${app.name}",
                                tint = secondaryTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (index < socialApps.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = dividerColor,
                                modifier = Modifier.padding(start = 72.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
