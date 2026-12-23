package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.MegaPremiumUnlockBottomSheet
import com.example.ui.components.megaStyledChatBubble
import com.example.ui.components.megaStyledCommentBubble
import com.example.ui.components.rememberMegaChatInputThemeColors
import com.example.ui.theme.AppearanceTier
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaAppearanceCatalog
import com.example.ui.theme.MegaBubbleStyleSpec
import com.example.ui.theme.MegaChatThemeSpec
import com.example.ui.theme.ThemeSection

enum class AppearancePreviewKind {
    THEME,
    CHAT_BUBBLE,
    COMMENT_BUBBLE
}

data class AppearancePreviewRequest(
    val kind: AppearancePreviewKind,
    val initialIndex: Int,
    val themes: List<MegaChatThemeSpec> = emptyList(),
    val bubbles: List<MegaBubbleStyleSpec> = emptyList()
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppearancePreviewScreen(
    request: AppearancePreviewRequest,
    savedThemeId: String,
    initialDarkMode: Boolean,
    isPremium: Boolean,
    isOwner: Boolean,
    isLaunchGiftClaimed: Boolean = false,
    onOpenLaunchGift: (() -> Unit)? = null,
    onBack: () -> Unit,
    onApplyTheme: (String) -> Unit,
    onApplyChatBubble: (String) -> Unit,
    onApplyCommentBubble: (String) -> Unit,
    onOpenBenefits: () -> Unit,
    canApplySharedTheme: Boolean = false,
    onRequestApplyThemeScope: ((themeId: String, themeName: String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var previewDarkMode by remember(initialDarkMode) { mutableStateOf(initialDarkMode) }
    var showUnlockSheet by remember { mutableStateOf(false) }

    val pageCount = when (request.kind) {
        AppearancePreviewKind.THEME -> request.themes.size
        AppearancePreviewKind.CHAT_BUBBLE,
        AppearancePreviewKind.COMMENT_BUBBLE -> request.bubbles.size
    }.coerceAtLeast(1)

    val safeInitial = request.initialIndex.coerceIn(0, pageCount - 1)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { pageCount })
    val currentPage = pagerState.currentPage.coerceIn(0, pageCount - 1)

    val currentThemeSpec = if (request.kind == AppearancePreviewKind.THEME) {
        request.themes.getOrNull(currentPage)
    } else null
    val currentBubbleSpec = if (request.kind != AppearancePreviewKind.THEME) {
        request.bubbles.getOrNull(currentPage)
    } else null

    val currentItemName = when (request.kind) {
        AppearancePreviewKind.THEME -> currentThemeSpec?.name.orEmpty()
        AppearancePreviewKind.CHAT_BUBBLE,
        AppearancePreviewKind.COMMENT_BUBBLE -> currentBubbleSpec?.name.orEmpty()
    }

    val isCurrentLaunchGift = when (request.kind) {
        AppearancePreviewKind.THEME -> currentThemeSpec?.tier == AppearanceTier.LAUNCH_GIFT
        AppearancePreviewKind.CHAT_BUBBLE,
        AppearancePreviewKind.COMMENT_BUBBLE -> currentBubbleSpec?.tier == AppearanceTier.LAUNCH_GIFT
    }

    val isCurrentLocked = when (request.kind) {
        AppearancePreviewKind.THEME ->
            (currentThemeSpec?.tier == AppearanceTier.PREMIUM && !isPremium) ||
                (currentThemeSpec?.tier == AppearanceTier.LAUNCH_GIFT && !isLaunchGiftClaimed)
        AppearancePreviewKind.CHAT_BUBBLE,
        AppearancePreviewKind.COMMENT_BUBBLE ->
            (currentBubbleSpec?.tier == AppearanceTier.PREMIUM && !isPremium) ||
                (currentBubbleSpec?.tier == AppearanceTier.LAUNCH_GIFT && !isLaunchGiftClaimed)
    }

    val applyButtonLabel = when (request.kind) {
        AppearancePreviewKind.THEME -> "Apply theme"
        AppearancePreviewKind.CHAT_BUBBLE -> "Apply bubble"
        AppearancePreviewKind.COMMENT_BUBBLE -> "Apply comment bubble"
    }

    val savedThemeSpec = remember(savedThemeId) {
        MegaAppearanceCatalog.findThemeById(savedThemeId)
    }

    fun handleApplyClick() {
        if (isCurrentLocked) {
            if (isCurrentLaunchGift) {
                onOpenLaunchGift?.invoke()
            } else {
                showUnlockSheet = true
            }
            return
        }
        when (request.kind) {
            AppearancePreviewKind.THEME -> {
                val chosen = currentThemeSpec ?: return
                if (canApplySharedTheme && onRequestApplyThemeScope != null) {
                    onRequestApplyThemeScope(chosen.id, chosen.name)
                    return
                } else {
                    onApplyTheme(chosen.id)
                    Toast.makeText(context, "${chosen.name} applied", Toast.LENGTH_SHORT).show()
                }
            }
            AppearancePreviewKind.CHAT_BUBBLE -> {
                val chosen = currentBubbleSpec ?: return
                onApplyChatBubble(chosen.id)
                Toast.makeText(context, "${chosen.name} applied", Toast.LENGTH_SHORT).show()
            }
            AppearancePreviewKind.COMMENT_BUBBLE -> {
                val chosen = currentBubbleSpec ?: return
                onApplyCommentBubble(chosen.id)
                Toast.makeText(context, "${chosen.name} applied", Toast.LENGTH_SHORT).show()
            }
        }
        onBack()
    }

    val topBarBg = if (previewDarkMode) Color(0xFF140D24) else Color.White
    val topBarText = if (previewDarkMode) Color.White else Color(0xFF16103C)
    val subText = if (previewDarkMode) Color(0xFFC4B5FD) else Color(0xFF6B5E86)
    val bottomChromeBg = if (previewDarkMode) Color(0xFF120B21) else Color.White

    Surface(
        color = bottomChromeBg,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("appearance_full_preview_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: Back arrow, "Preview" + selected name (+ lock/Premium pill if locked), Deep Purple Tick
            Surface(
                color = topBarBg,
                shadowElevation = if (previewDarkMode) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("appearance_preview_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = topBarText
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preview",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = topBarText,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = currentItemName,
                                fontSize = 12.5.sp,
                                color = subText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .testTag("appearance_preview_item_name")
                            )
                            if (isCurrentLocked) {
                                Surface(
                                    color = DeepPurplePrimary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.testTag("appearance_preview_premium_badge")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = if (isCurrentLaunchGift) "Launch Gift locked" else "Premium locked",
                                            tint = if (previewDarkMode) Color(0xFFD8B4FE) else DeepPurplePrimary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = if (isCurrentLaunchGift) "Launch Gift" else "Premium",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (previewDarkMode) Color(0xFFD8B4FE) else DeepPurplePrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = { handleApplyClick() },
                        modifier = Modifier.testTag("appearance_preview_tick_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(DeepPurplePrimary)
                        ) {
                            Icon(
                                imageVector = if (isCurrentLocked) Icons.Filled.Lock else Icons.Filled.Check,
                                contentDescription = if (isCurrentLocked) "Locked premium" else "Apply",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Full-height swipeable preview pager
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("appearance_preview_pager")
                ) { page ->
                    when (request.kind) {
                        AppearancePreviewKind.THEME -> {
                            val themeSpec = request.themes[page]
                            ThemeFullPreviewPage(
                                themeSpec = themeSpec,
                                isDarkMode = previewDarkMode
                            )
                        }
                        AppearancePreviewKind.CHAT_BUBBLE -> {
                            val bubbleSpec = request.bubbles[page]
                            ChatBubbleFullPreviewPage(
                                bubbleSpec = bubbleSpec,
                                savedThemeSpec = savedThemeSpec,
                                isDarkMode = previewDarkMode,
                                isOwner = isOwner
                            )
                        }
                        AppearancePreviewKind.COMMENT_BUBBLE -> {
                            val bubbleSpec = request.bubbles[page]
                            CommentBubbleFullPreviewPage(
                                bubbleSpec = bubbleSpec,
                                savedThemeSpec = savedThemeSpec,
                                isDarkMode = previewDarkMode
                            )
                        }
                    }
                }

                // Bottom-center pagination dots
                PreviewPagerDots(
                    totalCount = pageCount,
                    currentPage = currentPage,
                    isDarkMode = previewDarkMode,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = if (request.kind == AppearancePreviewKind.COMMENT_BUBBLE) 14.dp else 72.dp
                        )
                )

                // Bottom-right Moon/Sun toggle (preview dark/light mode only; app mode unchanged)
                IconButton(
                    onClick = { previewDarkMode = !previewDarkMode },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 10.dp,
                            bottom = if (request.kind == AppearancePreviewKind.COMMENT_BUBBLE) 6.dp else 64.dp
                        )
                        .testTag("appearance_preview_theme_mode_toggle")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (previewDarkMode) Color(0xFF23183B).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (previewDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = if (previewDarkMode) "Switch to light preview" else "Switch to dark preview",
                                tint = if (previewDarkMode) Color(0xFFFDE68A) else DeepPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Bottom thumb-reachable Apply bar
            Surface(
                color = bottomChromeBg,
                shadowElevation = if (previewDarkMode) 0.dp else 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { handleApplyClick() },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(50.dp)
                        .testTag("appearance_preview_apply_button")
                ) {
                    if (isCurrentLocked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = applyButtonLabel,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showUnlockSheet && isCurrentLocked && !isCurrentLaunchGift) {
        val unlockTitle = when (request.kind) {
            AppearancePreviewKind.THEME -> "Unlock custom chat themes"
            AppearancePreviewKind.CHAT_BUBBLE -> "Unlock custom chat bubbles"
            AppearancePreviewKind.COMMENT_BUBBLE -> "Unlock custom comment bubbles"
        }
        MegaPremiumUnlockBottomSheet(
            title = unlockTitle,
            isDarkMode = previewDarkMode,
            previewContent = {
                when (request.kind) {
                    AppearancePreviewKind.THEME -> {
                        val t = currentThemeSpec ?: return@MegaPremiumUnlockBottomSheet
                        ChatWallpaperBackground(
                            chatBackgroundId = t.id,
                            isDarkMode = previewDarkMode,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.5.dp, DeepPurplePrimary, RoundedCornerShape(18.dp))
                        ) {
                            Text(
                                text = t.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            )
                        }
                    }
                    AppearancePreviewKind.CHAT_BUBBLE -> {
                        val b = currentBubbleSpec ?: return@MegaPremiumUnlockBottomSheet
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(54.dp)
                                .megaStyledChatBubble(
                                    spec = b,
                                    isMine = true,
                                    isDarkMode = previewDarkMode
                                )
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = b.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    AppearancePreviewKind.COMMENT_BUBBLE -> {
                        val b = currentBubbleSpec ?: return@MegaPremiumUnlockBottomSheet
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(56.dp)
                                .megaStyledCommentBubble(
                                    spec = b,
                                    isDarkMode = previewDarkMode
                                )
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = b.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            },
            onDismiss = { showUnlockSheet = false },
            onExploreBenefits = {
                showUnlockSheet = false
                onBack()
                onOpenBenefits()
            }
        )
    }
}

@Composable
private fun ThemeFullPreviewPage(
    themeSpec: MegaChatThemeSpec,
    isDarkMode: Boolean
) {
    // Pass isOwner = false so each free theme (e.g. Deep Turquoise) previews its exact theme color mic/send button
    val inputColors = rememberMegaChatInputThemeColors(
        themeSpec = themeSpec,
        isOwner = false,
        isDarkMode = isDarkMode
    )
    val outgoingBrush = remember(themeSpec.id, isDarkMode) {
        if (themeSpec.section == ThemeSection.PREMIUM || themeSpec.section == ThemeSection.OWNER) {
            Brush.linearGradient(colors = listOf(themeSpec.accentStart, themeSpec.accentEnd))
        } else {
            Brush.linearGradient(colors = listOf(themeSpec.accentStart, themeSpec.accentStart))
        }
    }

    ChatWallpaperBackground(
        chatBackgroundId = themeSpec.id,
        isDarkMode = isDarkMode,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                PreviewTodayPill(isDarkMode = isDarkMode, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(modifier = Modifier.height(6.dp))

                PreviewIncomingBubble(
                    text = "Swipe left or right to preview more themes \uD83C\uDFA8\u2728",
                    time = "12:14",
                    isDarkMode = isDarkMode
                )

                // Outgoing bubble colored with the previewed theme
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .widthIn(max = 280.dp)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                        .background(outgoingBrush)
                        .padding(horizontal = 13.dp, vertical = 9.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Only your chat will change.",
                            fontSize = 14.sp,
                            color = Color.White,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "12:15",
                                fontSize = 10.5.sp,
                                color = Color.White.copy(alpha = 0.80f)
                            )
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = "Read",
                                tint = Color(0xFF93C5FD),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                PreviewIncomingBubble(
                    text = "This is how your MegaChat will really look.",
                    time = "12:15",
                    isDarkMode = isDarkMode
                )
            }

            PreviewFakeInputBar(
                isDarkMode = isDarkMode,
                iconAccent = inputColors.iconAccent,
                micBrush = inputColors.micSendBrush,
                inputBorderColor = inputColors.inputBorderColor
            )
        }
    }
}

@Composable
private fun ChatBubbleFullPreviewPage(
    bubbleSpec: MegaBubbleStyleSpec,
    savedThemeSpec: MegaChatThemeSpec,
    isDarkMode: Boolean,
    isOwner: Boolean
) {
    val inputColors = rememberMegaChatInputThemeColors(
        themeSpec = savedThemeSpec,
        isOwner = isOwner,
        isDarkMode = isDarkMode
    )

    ChatWallpaperBackground(
        chatBackgroundId = savedThemeSpec.id,
        isDarkMode = isDarkMode,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                PreviewTodayPill(isDarkMode = isDarkMode, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(modifier = Modifier.height(6.dp))

                PreviewIncomingBubble(
                    text = "Swipe left or right to preview more bubbles \uD83D\uDCAC",
                    time = "12:14",
                    isDarkMode = isDarkMode
                )

                // Real-size outgoing bubble with live shape/border/animation
                val previewDefaultShape = if (bubbleSpec.id == MegaAppearanceCatalog.DEFAULT_CHAT_BUBBLE_ID && !isOwner) {
                    RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
                } else {
                    RoundedCornerShape(12.dp)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .widthIn(max = 285.dp)
                        .then(
                            if (bubbleSpec.tier == AppearanceTier.FREE) {
                                Modifier.background(
                                    savedThemeSpec.accentStart,
                                    previewDefaultShape
                                )
                            } else Modifier
                        )
                        .megaStyledChatBubble(
                            spec = bubbleSpec,
                            isMine = true,
                            isDarkMode = isDarkMode,
                            defaultShape = previewDefaultShape
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "This is how your MegaChat bubble will look! \u2728",
                            fontSize = 14.sp,
                            color = Color.White,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "12:15",
                                fontSize = 10.5.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = "Read",
                                tint = Color(0xFF93C5FD),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .widthIn(max = 220.dp)
                        .then(
                            if (bubbleSpec.tier == AppearanceTier.FREE) {
                                Modifier.background(
                                    savedThemeSpec.accentStart,
                                    previewDefaultShape
                                )
                            } else Modifier
                        )
                        .megaStyledChatBubble(
                            spec = bubbleSpec,
                            isMine = true,
                            isDarkMode = isDarkMode,
                            defaultShape = previewDefaultShape
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Nice one",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = "12:16",
                            fontSize = 10.5.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = "Read",
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            PreviewFakeInputBar(
                isDarkMode = isDarkMode,
                iconAccent = inputColors.iconAccent,
                micBrush = inputColors.micSendBrush,
                inputBorderColor = inputColors.inputBorderColor
            )
        }
    }
}

@Composable
private fun CommentBubbleFullPreviewPage(
    bubbleSpec: MegaBubbleStyleSpec,
    savedThemeSpec: MegaChatThemeSpec,
    isDarkMode: Boolean
) {
    val surfaceBg = if (isDarkMode) Color(0xFF100A20) else Color(0xFFF6F3FD)
    val nameColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val metaColor = if (isDarkMode) Color(0xFFBDAEE0) else Color(0xFF6B5E86)
    val commentTextColor = if (bubbleSpec.tier == AppearanceTier.FREE && !isDarkMode) {
        Color(0xFF1F2937)
    } else {
        Color.White
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        surfaceBg,
                        savedThemeSpec.accentStart.copy(alpha = if (isDarkMode) 0.16f else 0.08f)
                    )
                )
            )
            .padding(horizontal = 18.dp, vertical = 22.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = if (isDarkMode) Color(0xFF1E1436) else Color.White,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Comments preview",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = metaColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            // Short comment sample
            PreviewCommentRow(
                name = "MegaChat User",
                message = "Nice one",
                timeLabel = "Just now",
                bubbleSpec = bubbleSpec,
                isDarkMode = isDarkMode,
                nameColor = nameColor,
                metaColor = metaColor,
                textColor = commentTextColor
            )

            // Longer comment sample
            PreviewCommentRow(
                name = "MegaChat User",
                message = "This is how your comment bubble will really look on posts and live streams! \u2728",
                timeLabel = "2m ago",
                bubbleSpec = bubbleSpec,
                isDarkMode = isDarkMode,
                nameColor = nameColor,
                metaColor = metaColor,
                textColor = commentTextColor
            )
        }
    }
}

@Composable
private fun PreviewCommentRow(
    name: String,
    message: String,
    timeLabel: String,
    bubbleSpec: MegaBubbleStyleSpec,
    isDarkMode: Boolean,
    nameColor: Color,
    metaColor: Color,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(DeepPurplePrimary)
        ) {
            Text(
                text = "M",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = nameColor,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .megaStyledCommentBubble(
                        spec = bubbleSpec,
                        isDarkMode = isDarkMode
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor,
                    lineHeight = 19.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$timeLabel  •  Like  •  Reply",
                fontSize = 11.5.sp,
                color = metaColor,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
private fun PreviewTodayPill(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isDarkMode) Color(0xFF1E1633).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f),
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Text(
            text = "Today",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDarkMode) Color(0xFFD8D0EC) else Color(0xFF4B445E),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PreviewIncomingBubble(
    text: String,
    time: String,
    isDarkMode: Boolean
) {
    val bg = if (isDarkMode) Color(0xFF211938) else Color.White
    val txtColor = if (isDarkMode) Color.White else Color(0xFF18122B)
    val timeColor = if (isDarkMode) Color(0xFFBDAEE0) else Color(0xFF6B5E86)

    Box(
        modifier = Modifier
            .widthIn(max = 280.dp)
            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
            .background(bg)
            .padding(horizontal = 13.dp, vertical = 9.dp)
    ) {
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = text,
                fontSize = 14.sp,
                color = txtColor,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = time,
                fontSize = 10.5.sp,
                color = timeColor
            )
        }
    }
}

@Composable
private fun PreviewFakeInputBar(
    isDarkMode: Boolean,
    iconAccent: Color,
    micBrush: Brush,
    inputBorderColor: Color
) {
    val barBg = if (isDarkMode) Color(0xFF1A1230).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.96f)
    val hintColor = if (isDarkMode) Color(0xFFBDAEE0) else Color(0xFF7B6E94)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(barBg)
                .border(1.dp, inputBorderColor, RoundedCornerShape(24.dp))
                .padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.EmojiEmotions,
                contentDescription = "Emoji",
                tint = iconAccent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Message",
                fontSize = 14.5.sp,
                color = hintColor,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.AttachFile,
                contentDescription = "Attachment",
                tint = iconAccent,
                modifier = Modifier
                    .size(21.dp)
                    .rotate(45f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = "Camera",
                tint = iconAccent,
                modifier = Modifier.size(21.dp)
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(micBrush)
                .testTag("appearance_preview_mic_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = "Voice message",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun PreviewPagerDots(
    totalCount: Int,
    currentPage: Int,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (totalCount <= 1) return
    val maxVisible = 9
    val startIdx = if (totalCount <= maxVisible) {
        0
    } else {
        (currentPage - maxVisible / 2).coerceIn(0, totalCount - maxVisible)
    }
    val endIdx = (startIdx + maxVisible).coerceAtMost(totalCount)
    val activeColor = DeepPurplePrimary
    val inactiveColor = if (isDarkMode) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.25f)

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (isDarkMode) Color.Black.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.65f)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("appearance_preview_dots")
    ) {
        for (i in startIdx until endIdx) {
            val isActive = i == currentPage
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(if (isActive) 16.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (isActive) activeColor else inactiveColor)
            )
        }
    }
}
