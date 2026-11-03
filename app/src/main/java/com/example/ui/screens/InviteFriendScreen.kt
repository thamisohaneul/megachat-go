package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfileState
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint

data class DeviceContactItem(
    val id: String,
    val name: String,
    val phone: String,
    val avatarInitials: String,
    val subtitle: String
)

/**
 * Formats the logged-in user's account share link in the exact format:
 * `https://mc.<logged_in_name_slug>` (e.g. `https://mc.tebogo_seroke` or `https://mc.kabelo_moeng`).
 */
fun buildLoggedAccountShareLink(profile: UserProfileState): String {
    val nameSlug = profile.name
        .trim()
        .lowercase()
        .replace("[^a-z0-9]+".toRegex(), "_")
        .trim('_')
        .ifBlank {
            profile.handle.removePrefix("@")
                .trim()
                .lowercase()
                .replace("[^a-z0-9]+".toRegex(), "_")
                .trim('_')
                .ifBlank { "tebogo_seroke" }
        }
    return "https://mc.$nameSlug"
}

/**
 * Full-screen Invite a friend screen displaying:
 * 1. Top App Bar with Back button, "Invite a friend" title, and a Search icon at the top-right corner
 *    to search contacts on the device to share the link to.
 * 2. Share link section: shares the logged-in account link (`https://mc.<logged_in_name>`) to other
 *    platforms like Facebook, WhatsApp, Instagram, and others, and automatically takes a user to
 *    that account when tapped.
 * 3. Searchable Contacts on device list so the user can search and share their link directly to any contact.
 */
@Composable
fun InviteFriendScreen(
    profile: UserProfileState,
    onOpenAccountFromLink: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val accountLink = remember(profile.name, profile.handle) {
        buildLoggedAccountShareLink(profile)
    }

    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sharedFeedbackBanner by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        } else {
            onBack()
        }
    }

    val deviceContacts = remember {
        listOf(
            DeviceContactItem(
                id = "contact_tebogo",
                name = "Tebogo Seroke",
                phone = "+267 71 514 209",
                avatarInitials = "TS",
                subtitle = "Mobile • Serowe, Botswana"
            ),
            DeviceContactItem(
                id = "contact_lesego",
                name = "Lesego Mpho",
                phone = "+267 72 410 982",
                avatarInitials = "LM",
                subtitle = "Mobile • Maun, Botswana"
            ),
            DeviceContactItem(
                id = "contact_thabo",
                name = "Thabo Beats",
                phone = "+267 74 902 318",
                avatarInitials = "TB",
                subtitle = "Mobile • Gaborone, Botswana"
            ),
            DeviceContactItem(
                id = "contact_amantle",
                name = "Amantle Seretse",
                phone = "+267 75 312 604",
                avatarInitials = "AS",
                subtitle = "Mobile • Gaborone, Botswana"
            ),
            DeviceContactItem(
                id = "contact_kgosi",
                name = "Kgosi Modise",
                phone = "+267 76 820 119",
                avatarInitials = "KM",
                subtitle = "Mobile • Francistown, Botswana"
            ),
            DeviceContactItem(
                id = "contact_neo",
                name = "Neo Khama",
                phone = "+267 73 194 550",
                avatarInitials = "NK",
                subtitle = "Mobile • Gaborone, Botswana"
            ),
            DeviceContactItem(
                id = "contact_boitumelo",
                name = "Boitumelo Tau",
                phone = "+267 77 608 412",
                avatarInitials = "BT",
                subtitle = "Mobile • Kasane, Botswana"
            ),
            DeviceContactItem(
                id = "contact_masego",
                name = "Masego Dube",
                phone = "+267 71 990 245",
                avatarInitials = "MD",
                subtitle = "Mobile • Palapye, Botswana"
            )
        )
    }

    val filteredContacts = remember(deviceContacts, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            deviceContacts
        } else {
            deviceContacts.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.phone.contains(q, ignoreCase = true) ||
                    it.subtitle.contains(q, ignoreCase = true)
            }
        }
    }

    val shareLinkToPlatform: (String?) -> Unit = { targetPlatform ->
        val shareMessage = "Connect with ${profile.name} (${profile.handle}) on MegaChat Go! Tap my account link: $accountLink"
        sharedFeedbackBanner = if (targetPlatform != null) {
            "Sharing $accountLink to $targetPlatform..."
        } else {
            "Sharing account link: $accountLink"
        }
        runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Connect with ${profile.name} on MegaChat Go")
                putExtra(Intent.EXTRA_TEXT, shareMessage)
            }
            context.startActivity(
                Intent.createChooser(
                    sendIntent,
                    targetPlatform?.let { "Share link via $it" } ?: "Share link ($accountLink)"
                )
            )
        }
    }

    val shareLinkToContact: (DeviceContactItem) -> Unit = { contact ->
        val shareMessage = "Dumela ${contact.name.substringBefore(" ")}! Connect with me (${profile.name}) on MegaChat Go: $accountLink"
        sharedFeedbackBanner = "Sent invite link $accountLink to ${contact.name} (${contact.phone})"
        runCatching {
            val smsIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra("address", contact.phone)
                putExtra(Intent.EXTRA_TEXT, shareMessage)
            }
            context.startActivity(Intent.createChooser(smsIntent, "Invite ${contact.name}"))
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(
        alpha = if (profile.isDarkMode) 0.55f else 0.45f
    )
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outline.copy(
        alpha = if (profile.isDarkMode) 0.3f else 0.25f
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("invite_friend_screen")
    ) {
        // Top Header Bar with Back button, Title, and Search icon at the top right corner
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
                        onClick = {
                            if (isSearchActive) {
                                isSearchActive = false
                                searchQuery = ""
                            } else {
                                onBack()
                            }
                        },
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
                        text = "Invite a friend",
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("invite_friend_header_title")
                    )

                    IconButton(
                        onClick = {
                            isSearchActive = !isSearchActive
                            if (!isSearchActive) {
                                searchQuery = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("invite_friend_search_icon_button")
                    ) {
                        Icon(
                            imageVector = if (isSearchActive) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = "Search contacts on device",
                            tint = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
                        )
                    }
                }

                AnimatedVisibility(visible = isSearchActive) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Search
                        ),
                        placeholder = {
                            Text(
                                text = "Search contacts on device...",
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = DeepPurplePrimary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = secondaryTextColor.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            .testTag("invite_friend_search_input")
                    )
                }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))

                // 1. Share link Card (WhatsApp style with logged-in account link https://mc.<logged_in_name>)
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { shareLinkToPlatform(null) }
                                .testTag("invite_friend_share_link_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share link",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Share link",
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = accountLink,
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary,
                                    modifier = Modifier.testTag("invite_friend_account_link_text")
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Share your logged-in account link to Facebook, WhatsApp, Instagram & other platforms. Tapping this link automatically opens ${profile.name}'s account.",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor)

                        // Quick platform share buttons (WhatsApp, Facebook, Instagram, Copy Link)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlatformShareChip(
                                label = "WhatsApp",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_platform_whatsapp"),
                                onClick = { shareLinkToPlatform("WhatsApp") }
                            )
                            PlatformShareChip(
                                label = "Facebook",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_platform_facebook"),
                                onClick = { shareLinkToPlatform("Facebook") }
                            )
                            PlatformShareChip(
                                label = "Instagram",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_platform_instagram"),
                                onClick = { shareLinkToPlatform("Instagram") }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("MegaChat Account Link", accountLink))
                                    sharedFeedbackBanner = "Copied $accountLink to clipboard!"
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("invite_friend_copy_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy link",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Copy link",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    onOpenAccountFromLink(accountLink)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("invite_friend_open_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open account link",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Open account",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary
                                )
                            }
                        }

                        sharedFeedbackBanner?.let { banner ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OnlineGreen.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("invite_friend_feedback_banner")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = OnlineGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = banner,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = primaryTextColor
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "From Contacts",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary,
                    modifier = Modifier
                        .padding(start = 4.dp, top = 4.dp)
                        .testTag("invite_friend_contacts_header")
                )
            }

            if (filteredContacts.isEmpty()) {
                item {
                    Surface(
                        color = cardColor,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No contacts found matching \"$searchQuery\"",
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = secondaryTextColor
                            )
                        }
                    }
                }
            } else {
                items(filteredContacts, key = { it.id }) { contact ->
                    Surface(
                        color = cardColor,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { shareLinkToContact(contact) }
                            .testTag("invite_contact_row_${contact.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MegaAvatar(
                                avatarResName = contact.avatarInitials,
                                name = contact.name,
                                size = 44.dp,
                                isOnline = false,
                                hasStoryRing = false
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.name,
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${contact.phone} • ${contact.subtitle}",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = { shareLinkToContact(contact) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("invite_contact_button_${contact.id}")
                            ) {
                                Text(
                                    text = "Invite",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PlatformShareChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = SoftPurpleTint,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(38.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = DeepPurplePrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
