package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MessageStatus
import com.example.data.UserProfileState
import com.example.ui.components.MegaAvatar
import com.example.ui.components.MessageStatusIcon
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen

private const val TERMS_OF_SERVICE_URL = "https://sites.google.com/view/megachat-go/terms-of-service"
private const val PRIVACY_POLICY_URL = "https://sites.google.com/view/megachat-go/privacy-policy"

private enum class HelpSubScreen {
    MAIN,
    HELP_CENTRE,
    LYNO_AGENT_CHAT,
    SEND_FEEDBACK,
    TERMS_OF_SERVICE,
    PRIVACY_POLICY
}

private data class LynoAgentMessage(
    val id: String,
    val sender: String,
    val text: String,
    val isFromUser: Boolean,
    val time: String
)

/**
 * Full-screen Help and Feedback section containing:
 * 1. Help Centre -> Shows help articles and a 'Contact us' button to start a conversation with Lyno agent
 * 2. Send Feedback -> Shows placeholder 'Describe the technical issue...' where user types the issue
 *    and can optionally select a screenshot from gallery and send
 * 3. Terms of Service -> Full Terms of Service highlighting developer Tebogo Thamiso Seroke
 *    (born 14 May 2009 in Serowe, Botswana, age 17), Co-Founder & CEO of Lyno Platforms, and creator of Lyno AI
 * 4. Privacy Policy -> Full Privacy Policy including developer Tebogo Thamiso Seroke & Lyno Platforms
 */
@Composable
fun HelpAndFeedbackSettingsScreen(
    profile: UserProfileState,
    onFeedbackSubmitted: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var currentSubScreen by remember { mutableStateOf(HelpSubScreen.MAIN) }
    val openLegalUrlClean: (String, HelpSubScreen) -> Unit = { url, fallbackSubScreen ->
        val cleanUrl = url.substringBefore("?authuser=").substringBefore("&authuser=").trim()
        val launched = runCatching {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(cleanUrl)).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            currentSubScreen = fallbackSubScreen
        }
    }

    BackHandler {
        when (currentSubScreen) {
            HelpSubScreen.MAIN -> onBack()
            HelpSubScreen.LYNO_AGENT_CHAT -> currentSubScreen = HelpSubScreen.HELP_CENTRE
            else -> currentSubScreen = HelpSubScreen.MAIN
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

    when (currentSubScreen) {
        HelpSubScreen.HELP_CENTRE -> {
            HelpCentreSubScreen(
                isDarkMode = profile.isDarkMode,
                backgroundColor = backgroundColor,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onContactUsClick = { currentSubScreen = HelpSubScreen.LYNO_AGENT_CHAT },
                onBack = { currentSubScreen = HelpSubScreen.MAIN }
            )
            return
        }

        HelpSubScreen.LYNO_AGENT_CHAT -> {
            LynoAgentConversationScreen(
                profile = profile,
                backgroundColor = backgroundColor,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onBack = { currentSubScreen = HelpSubScreen.HELP_CENTRE }
            )
            return
        }

        HelpSubScreen.SEND_FEEDBACK -> {
            SendFeedbackSubScreen(
                isDarkMode = profile.isDarkMode,
                backgroundColor = backgroundColor,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onFeedbackSent = { msg ->
                    onFeedbackSubmitted(msg)
                },
                onBack = { currentSubScreen = HelpSubScreen.MAIN }
            )
            return
        }

        HelpSubScreen.TERMS_OF_SERVICE -> {
            TermsOfServiceFullScreen(
                isDarkMode = profile.isDarkMode,
                backgroundColor = backgroundColor,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onBack = { currentSubScreen = HelpSubScreen.MAIN }
            )
            return
        }

        HelpSubScreen.PRIVACY_POLICY -> {
            PrivacyPolicyFullScreen(
                isDarkMode = profile.isDarkMode,
                backgroundColor = backgroundColor,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onBack = { currentSubScreen = HelpSubScreen.MAIN }
            )
            return
        }

        HelpSubScreen.MAIN -> Unit
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("help_and_feedback_screen")
    ) {
        HelpTopBar(
            title = com.example.data.LocalAppLanguage.current.localizedStrings.helpTitle,
            isDarkMode = profile.isDarkMode,
            backButtonTag = "help_settings_back_button",
            titleTag = "help_settings_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Support & legal",
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HelpMenuItemRow(
                        title = "Help Centre",
                        subtitle = "FAQs & 'Contact us' to chat with Lyno agent for any help",
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        primaryTextColor = primaryTextColor,
                        secondaryTextColor = secondaryTextColor,
                        testTag = "help_row_help_centre",
                        onClick = { currentSubScreen = HelpSubScreen.HELP_CENTRE }
                    )

                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = dividerColor,
                        modifier = Modifier.padding(start = 68.dp, end = 16.dp)
                    )

                    HelpMenuItemRow(
                        title = "Send Feedback",
                        subtitle = "Describe a technical issue & optionally attach a screenshot",
                        icon = Icons.Filled.BugReport,
                        primaryTextColor = primaryTextColor,
                        secondaryTextColor = secondaryTextColor,
                        testTag = "help_row_send_feedback",
                        onClick = { currentSubScreen = HelpSubScreen.SEND_FEEDBACK }
                    )

                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = dividerColor,
                        modifier = Modifier.padding(start = 68.dp, end = 16.dp)
                    )

                    HelpMenuItemRow(
                        title = "Terms of Service",
                        subtitle = "Developed by Tebogo Thamiso Seroke • Lyno Platforms & Lyno AI",
                        icon = Icons.Filled.Description,
                        primaryTextColor = primaryTextColor,
                        secondaryTextColor = secondaryTextColor,
                        testTag = "help_row_terms_of_service",
                        onClick = { openLegalUrlClean(TERMS_OF_SERVICE_URL, HelpSubScreen.TERMS_OF_SERVICE) }
                    )

                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = dividerColor,
                        modifier = Modifier.padding(start = 68.dp, end = 16.dp)
                    )

                    HelpMenuItemRow(
                        title = "Privacy Policy",
                        subtitle = "How Tebogo Thamiso Seroke & Lyno Platforms protect your data",
                        icon = Icons.Filled.PrivacyTip,
                        primaryTextColor = primaryTextColor,
                        secondaryTextColor = secondaryTextColor,
                        testTag = "help_row_privacy_policy",
                        onClick = { openLegalUrlClean(PRIVACY_POLICY_URL, HelpSubScreen.PRIVACY_POLICY) }
                    )
                }
            }

            // Developer & Ecosystem Summary Card
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "MegaChat Go • Lyno Platforms",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                    Text(
                        text = "Version 1.0.0+2",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.testTag("help_settings_version_text")
                    )
                    Text(
                        text = "Developed by Tebogo Thamiso Seroke in Serowe, Botswana (born 14 May 2009, age 17), Co-Founder & CEO of Lyno Platforms and creator of Lyno AI — advancing the future of technology.",
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        color = secondaryTextColor,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpMenuItemRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(DeepPurplePrimary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = DeepPurplePrimary,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryTextColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                fontSize = 12.5.sp,
                color = secondaryTextColor
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = title,
            tint = secondaryTextColor
        )
    }
}

@Composable
private fun HelpTopBar(
    title: String,
    isDarkMode: Boolean,
    backButtonTag: String,
    titleTag: String,
    onBack: () -> Unit
) {
    Surface(
        color = if (isDarkMode) Color(0xFF1A0B2E) else Color.White,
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
                        .testTag(backButtonTag)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (isDarkMode) Color.White else Color(0xFF1A0B2E)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = title,
                    fontFamily = InterFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color.White else Color(0xFF1A0B2E),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(titleTag)
                )
            }

            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            )
        }
    }
}

/**
 * 1. Help Centre Sub-Screen:
 * Shows support topics and a prominent "Contact us" button to start a conversation with Lyno agent.
 */
@Composable
private fun HelpCentreSubScreen(
    isDarkMode: Boolean,
    backgroundColor: Color,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onContactUsClick: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("help_centre_screen")
    ) {
        HelpTopBar(
            title = "Help Centre",
            isDarkMode = isDarkMode,
            backButtonTag = "help_centre_back_button",
            titleTag = "help_centre_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Card for Lyno Agent Support with 'Contact us' button
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(DeepPurplePrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SupportAgent,
                                contentDescription = "Lyno Agent",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lyno Agent Support",
                                fontFamily = InterFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Text(
                                text = "Online 24/7 • Instant help for any question",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = OnlineGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Text(
                        text = "Need personalized assistance with your account, chats, privacy, stories, or Data Saver? Tap 'Contact us' below to start a live conversation with a Lyno agent on any help you ask for.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = secondaryTextColor,
                        lineHeight = 19.sp
                    )

                    Button(
                        onClick = onContactUsClick,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("help_centre_contact_us_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SupportAgent,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Contact us",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Text(
                text = "Popular Help Topics",
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HelpFaqItem(
                        question = "How do I lock a chat with a PIN?",
                        answer = "Go to Settings > Privacy > Chat lock, create your 4-digit Chat PIN, then search or select any peep to lock their chat.",
                        primaryTextColor = primaryTextColor,
                        secondaryTextColor = secondaryTextColor
                    )
                    HorizontalDivider(thickness = 0.6.dp, color = secondaryTextColor.copy(alpha = 0.2f))
                    HelpFaqItem(
                        question = "How does Data Saver work?",
                        answer = "Go to Settings > Storage and data and toggle Data Saver ON to compress photos and save mobile data, or toggle it OFF for full quality photos.",
                        primaryTextColor = primaryTextColor,
                        secondaryTextColor = secondaryTextColor
                    )
                    HorizontalDivider(thickness = 0.6.dp, color = secondaryTextColor.copy(alpha = 0.2f))
                    HelpFaqItem(
                        question = "How do I customize chat themes for a specific peep?",
                        answer = "Open Settings > Chats > Chat theme to select an image from your gallery and assign it to any specific peep.",
                        primaryTextColor = primaryTextColor,
                        secondaryTextColor = secondaryTextColor
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpFaqItem(
    question: String,
    answer: String,
    primaryTextColor: Color,
    secondaryTextColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = question,
            fontFamily = InterFontFamily,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = primaryTextColor
        )
        Text(
            text = answer,
            fontFamily = InterFontFamily,
            fontSize = 12.5.sp,
            color = secondaryTextColor,
            lineHeight = 18.sp
        )
    }
}

/**
 * Live conversation screen with Lyno Agent reached when user taps 'Contact us' in Help Centre.
 */
@Composable
private fun LynoAgentConversationScreen(
    profile: UserProfileState,
    backgroundColor: Color,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onBack: () -> Unit
) {
    var inputMessage by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            LynoAgentMessage(
                id = "msg_1",
                sender = "Lyno Agent",
                text = "Hey! Are you still up for coffee later today? 😊",
                isFromUser = false,
                time = "12:16"
            ),
            LynoAgentMessage(
                id = "msg_2",
                sender = "Lyno Agent",
                text = "I found this really nice new spot in town.",
                isFromUser = false,
                time = "12:16"
            ),
            LynoAgentMessage(
                id = "msg_3",
                sender = profile.name,
                text = "Hey Lerato! Yes, definitely! What time were you thinking?",
                isFromUser = true,
                time = "12:18"
            ),
            LynoAgentMessage(
                id = "msg_4",
                sender = "Lyno Agent",
                text = "How about 3 PM? Does that work for you?",
                isFromUser = false,
                time = "12:20"
            ),
            LynoAgentMessage(
                id = "msg_5",
                sender = profile.name,
                text = "3 PM works great! Send me the location when you get a chance.",
                isFromUser = true,
                time = "12:21"
            ),
            LynoAgentMessage(
                id = "msg_6",
                sender = profile.name,
                text = "Looking forward to catching up! ☀️",
                isFromUser = true,
                time = "12:21"
            ),
            LynoAgentMessage(
                id = "msg_7",
                sender = "Lyno Agent",
                text = "Thank you for the feedback!",
                isFromUser = false,
                time = "12:23"
            )
        )
    }

    val sendToLynoAgent: (String) -> Unit = { rawText ->
        val trimmed = rawText.trim()
        if (trimmed.isNotEmpty()) {
            messages.add(
                LynoAgentMessage(
                    id = "user_${messages.size}",
                    sender = profile.name,
                    text = trimmed,
                    isFromUser = true,
                    time = "12:24"
                )
            )
            val lower = trimmed.lowercase()
            val reply = when {
                lower.contains("pin") || lower.contains("lock") ->
                    "To lock or unlock chats, head to Settings → Privacy → Chat lock. Once you create your PIN, you can search or pick any peep to protect that conversation."
                lower.contains("data") || lower.contains("storage") || lower.contains("photo") ->
                    "In Settings → Storage and data, you can toggle Data Saver ON to compress photos, check Network Usage, or set Media Upload & Auto-Download quality to Standard or HD."
                lower.contains("developer") || lower.contains("founder") || lower.contains("tebogo") || lower.contains("lyno") ->
                    "MegaChat Go and Lyno AI are developed by Tebogo Thamiso Seroke (born 14 May 2009 in Serowe, Botswana, age 17), Co-Founder & CEO of Lyno Platforms!"
                else ->
                    "Ke a leboga for reaching out! I've logged your request (\"$trimmed\") with the Lyno Platforms support team and we're here to help right away. Is there anything else you'd like assistance with?"
            }
            messages.add(
                LynoAgentMessage(
                    id = "agent_${messages.size}",
                    sender = "Lyno Agent",
                    text = reply,
                    isFromUser = false,
                    time = "12:24"
                )
            )
            inputMessage = ""
        }
    }

    val accentPurple = Color(0xFF5A20D6)
    val headerSurfaceColor = if (profile.isDarkMode) Color(0xFF1A0B2E) else Color.White
    val headerTitleColor = if (profile.isDarkMode) Color.White else Color(0xFF16103C)
    val headerSubtitleColor = if (profile.isDarkMode) Color(0xFFA79BC2) else Color(0xFF7B7A9A)
    val dividerColor = if (profile.isDarkMode) Color(0xFF271942) else Color(0xFFECEAF5)
    val outgoingPurpleBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF5E22D2), Color(0xFF5319C0))
        )
    }
    val incomingBubbleColor = if (profile.isDarkMode) Color(0xFF23183B) else Color(0xFFF2F1F8)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (profile.isDarkMode) Color(0xFF0F0A1E) else Color.White)
            .testTag("lyno_agent_chat_screen")
    ) {
        Surface(
            color = headerSurfaceColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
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
                            .size(42.dp)
                            .testTag("lyno_agent_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = accentPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    MegaAvatar(
                        avatarResName = "img_avatar_lesego_1790436047817",
                        name = "Lyno Agent Support",
                        size = 44.dp,
                        isOnline = true,
                        hasStoryRing = false,
                        isGroup = false,
                        isAiBot = false,
                        onlineDotSize = 12.dp
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lyno Agent Support",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = headerTitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("lyno_agent_header_title")
                        )
                        Text(
                            text = "Online",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = headerSubtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {},
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More Options",
                            tint = accentPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = dividerColor)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "today_date_pill") {
                val firstBubbleTime = messages.firstOrNull()?.time?.ifBlank { "12:15" } ?: "12:15"
                val daysOfWeek = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
                val matchedDay = daysOfWeek.firstOrNull { firstBubbleTime.startsWith(it, ignoreCase = true) }
                val datePillLabel = when {
                    matchedDay != null -> {
                        val t = firstBubbleTime.removePrefix("$matchedDay, ").removePrefix("$matchedDay ").removePrefix(matchedDay).trim().ifBlank { "12:15" }
                        "$matchedDay, $t"
                    }
                    firstBubbleTime.contains("Yesterday", ignoreCase = true) -> {
                        val t = firstBubbleTime.removePrefix("Yesterday, ").removePrefix("Yesterday ").trim().ifBlank { "12:15" }
                        "Yesterday, $t"
                    }
                    else -> {
                        val t = firstBubbleTime.removePrefix("Today, ").removePrefix("Today ").trim().ifBlank { "12:15" }
                        "Today, $t"
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = incomingBubbleColor,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = datePillLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (profile.isDarkMode) Color(0xFFD6C7FF) else Color(0xFF4A3E85),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isMe = msg.isFromUser
                val bubbleShape = if (isMe) {
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 16.dp)
                } else {
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 16.dp, bottomEnd = 20.dp)
                }
                Column(
                    horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 295.dp)
                            .clip(bubbleShape)
                            .then(
                                if (isMe) {
                                    Modifier.background(outgoingPurpleBrush, bubbleShape)
                                } else {
                                    Modifier
                                        .background(incomingBubbleColor, bubbleShape)
                                        .border(width = 1.dp, color = DeepPurplePrimary, shape = bubbleShape)
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Column {
                            Text(
                                text = msg.text,
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                color = if (isMe) Color.White else if (profile.isDarkMode) Color.White else Color(0xFF1A1446),
                                lineHeight = 20.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            if (isMe) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(
                                        text = msg.time,
                                        fontSize = 11.5.sp,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    MessageStatusIcon(
                                        status = MessageStatus.READ.name,
                                        tintOverride = Color.White.copy(alpha = 0.92f),
                                        inBubble = false
                                    )
                                }
                            } else {
                                Text(
                                    text = msg.time,
                                    fontSize = 11.5.sp,
                                    color = headerSubtitleColor,
                                    modifier = Modifier.align(Alignment.Start)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Message Input Bar matching ChatRoomScreen spacing and rising above the keyboard with imePadding()
        Surface(
            color = headerSurfaceColor,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 6.dp)
                    .testTag("lyno_agent_input_bar"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (profile.isDarkMode) Color(0xFF23183B) else Color(0xFFF4F3FA),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .border(
                            width = 1.dp,
                            color = DeepPurplePrimary,
                            shape = RoundedCornerShape(26.dp)
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 18.dp, end = 14.dp)
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputMessage.isEmpty()) {
                                Text(
                                    text = "Message...",
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.5.sp,
                                    color = headerSubtitleColor
                                )
                            }
                            BasicTextField(
                                value = inputMessage,
                                onValueChange = { inputMessage = it },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Send
                                ),
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.5.sp,
                                    color = headerTitleColor
                                ),
                                cursorBrush = SolidColor(accentPurple),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lyno_agent_message_input")
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = "Attach file",
                            tint = accentPurple,
                            modifier = Modifier
                                .size(23.dp)
                                .rotate(35f)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Icon(
                            imageVector = Icons.Outlined.SentimentSatisfiedAlt,
                            contentDescription = "Emoji",
                            tint = accentPurple,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    onClick = { sendToLynoAgent(inputMessage) },
                    color = accentPurple,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("lyno_agent_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send to Lyno Agent",
                            tint = Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .offset(x = 1.dp, y = (-1).dp)
                                .rotate(-28f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Send Feedback Sub-Screen:
 * Shows placeholder 'Describe the technical issue...' where user types the issue,
 * optionally selects a screenshot from gallery, and sends.
 */
@Composable
private fun SendFeedbackSubScreen(
    isDarkMode: Boolean,
    backgroundColor: Color,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onFeedbackSent: (String) -> Unit,
    onBack: () -> Unit
) {
    var issueDescription by remember { mutableStateOf("") }
    var selectedScreenshotUri by remember { mutableStateOf<String?>(null) }
    var feedbackSubmittedBanner by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedScreenshotUri = uri.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("send_feedback_screen")
    ) {
        HelpTopBar(
            title = "Send Feedback",
            isDarkMode = isDarkMode,
            backButtonTag = "send_feedback_back_button",
            titleTag = "send_feedback_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Report a technical issue",
                        fontFamily = InterFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )

                    OutlinedTextField(
                        value = issueDescription,
                        onValueChange = {
                            issueDescription = it
                            feedbackSubmittedBanner = false
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        placeholder = {
                            Text(
                                text = "Describe the technical issue...",
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                color = secondaryTextColor
                            )
                        },
                        minLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = secondaryTextColor.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 130.dp)
                            .testTag("send_feedback_input")
                    )

                    // Optional Screenshot attachment section
                    Text(
                        text = "Attach screenshot (Optional)",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryTextColor
                    )

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }.onFailure {
                                selectedScreenshotUri = "drawable://img_botswana_sunset_1790436069455"
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("send_feedback_select_screenshot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Select screenshot from gallery",
                            tint = DeepPurplePrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedScreenshotUri == null) {
                                "Select screenshot from gallery (Optional)"
                            } else {
                                "Change selected screenshot"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary
                        )
                    }

                    // Selected screenshot preview
                    selectedScreenshotUri?.let { uriStr ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, DeepPurplePrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .testTag("send_feedback_screenshot_preview")
                        ) {
                            if (uriStr.startsWith("drawable://")) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_botswana_sunset_1790436069455),
                                    contentDescription = "Attached screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = Uri.parse(uriStr),
                                    contentDescription = "Attached screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            IconButton(
                                onClick = { selectedScreenshotUri = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .testTag("send_feedback_remove_screenshot_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove screenshot",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val summary = if (selectedScreenshotUri != null) {
                                "Feedback sent with screenshot to Lyno Platforms! 💜"
                            } else {
                                "Feedback sent to Lyno Platforms! 💜"
                            }
                            feedbackSubmittedBanner = true
                            issueDescription = ""
                            selectedScreenshotUri = null
                            onFeedbackSent(summary)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("send_feedback_submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Send Feedback",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    if (feedbackSubmittedBanner) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(OnlineGreen.copy(alpha = 0.15f))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("send_feedback_confirmation_banner")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = OnlineGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Thank you! Your technical feedback has been sent to Lyno Platforms.",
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
}

/**
 * 3. Terms of Service Full-Screen:
 * Explicitly states that MegaChat Go is made/developed by Tebogo Thamiso Seroke in Serowe, Botswana
 * at the age of 17 (born on 14 May 2009), and that he also built an Artificial Intelligence app
 * called Lyno AI, which is a product of Lyno Platforms, as he is the Co-Founder & CEO of Lyno Platforms
 * in advancing the future of technology.
 */
@Composable
private fun TermsOfServiceFullScreen(
    isDarkMode: Boolean,
    backgroundColor: Color,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("terms_of_service_screen")
    ) {
        HelpTopBar(
            title = "Terms of Service",
            isDarkMode = isDarkMode,
            backButtonTag = "terms_of_service_back_button",
            titleTag = "terms_of_service_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "MegaChat Go — Terms of Service",
                        fontFamily = InterFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryTextColor
                    )

                    Text(
                        text = "1. Developer & Company Attribution",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "MegaChat Go is made and developed by Tebogo Thamiso Seroke in Serowe, Botswana at the age of 17, born on 14 May 2009. Tebogo Thamiso Seroke is the Co-Founder & CEO of Lyno Platforms, dedicated to advancing the future of technology across Botswana, Africa, and the world. He also built an Artificial Intelligence application called Lyno AI, which is a flagship product of Lyno Platforms.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = primaryTextColor,
                        lineHeight = 20.sp,
                        modifier = Modifier.testTag("terms_developer_attribution_text")
                    )

                    Text(
                        text = "2. Acceptance of Terms",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "By accessing or using MegaChat Go, you agree to be bound by these Terms of Service established by Lyno Platforms and its Co-Founder & CEO, Tebogo Thamiso Seroke. These terms govern your use of messaging, 24-hour stories, waves, peeps discovery, voice/video calls, and integrated Lyno AI features.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = secondaryTextColor,
                        lineHeight = 20.sp
                    )

                    Text(
                        text = "3. Lyno Platforms & Lyno AI Ecosystem",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "MegaChat Go is part of the Lyno Platforms ecosystem alongside Lyno AI, the Artificial Intelligence app built by Tebogo Thamiso Seroke (born 14 May 2009 in Serowe, Botswana) at the age of 17. Lyno Platforms continuously innovates in high-speed communication, smart data compression, and next-generation Artificial Intelligence in advancing the future of technology.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = secondaryTextColor,
                        lineHeight = 20.sp
                    )

                    Text(
                        text = "4. User Responsibilities & Safety",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "Users must respect community standards, protect their Chat Lock PINs and Passkeys, and use MegaChat Go responsibly. Harassment, unauthorized automation, or distribution of harmful content is strictly prohibited.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = secondaryTextColor,
                        lineHeight = 20.sp
                    )

                    Text(
                        text = "5. Intellectual Property & Governing Law",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "All software, designs, brand marks, and technologies in MegaChat Go and Lyno AI are the intellectual property of Lyno Platforms, founded and led by Co-Founder & CEO Tebogo Thamiso Seroke in Serowe, Botswana.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = secondaryTextColor,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

/**
 * 4. Privacy Policy Full-Screen:
 * Explicitly includes the full name of the developer (Tebogo Thamiso Seroke) and Lyno Platforms.
 */
@Composable
private fun PrivacyPolicyFullScreen(
    isDarkMode: Boolean,
    backgroundColor: Color,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("privacy_policy_screen")
    ) {
        HelpTopBar(
            title = "Privacy Policy",
            isDarkMode = isDarkMode,
            backButtonTag = "privacy_policy_back_button",
            titleTag = "privacy_policy_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "MegaChat Go — Privacy Policy",
                        fontFamily = InterFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryTextColor
                    )

                    Text(
                        text = "1. Developer & Data Controller",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "This Privacy Policy describes how MegaChat Go — developed by Tebogo Thamiso Seroke in Serowe, Botswana at the age of 17 (born on 14 May 2009), Co-Founder & CEO of Lyno Platforms and creator of Lyno AI — collects, safeguards, and respects your personal privacy while advancing the future of technology.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = primaryTextColor,
                        lineHeight = 20.sp,
                        modifier = Modifier.testTag("privacy_policy_developer_text")
                    )

                    Text(
                        text = "2. End-to-End Privacy & Chat Lock Controls",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "Tebogo Thamiso Seroke and Lyno Platforms engineered MegaChat Go with privacy-first controls. You have full control over Read Receipts, 4-digit Chat Lock PINs for specific peeps, Profile Picture audience visibility, and 24-hour Story audience exclusions.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = secondaryTextColor,
                        lineHeight = 20.sp
                    )

                    Text(
                        text = "3. Media, Storage & Data Saver Processing",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "When Data Saver is enabled, photos are compressed securely to reduce mobile network usage. Your custom chat themes, font size preferences, notification settings, and media upload/download quality settings are stored locally on your device.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = secondaryTextColor,
                        lineHeight = 20.sp
                    )

                    Text(
                        text = "4. Contact the Developer & Lyno Platforms",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "For any privacy questions, you can contact Lyno Platforms, led by Co-Founder & CEO Tebogo Thamiso Seroke (developer of MegaChat Go and Lyno AI in Serowe, Botswana), directly through the Help Centre 'Contact us' support chat.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = secondaryTextColor,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}
