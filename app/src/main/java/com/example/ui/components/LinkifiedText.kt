package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ambient handler for @mention clicks throughout the app (routes to /@handle or peep profile).
 */
val LocalOnMentionClick = staticCompositionLocalOf<((String) -> Unit)?> { null }

/**
 * Ambient handler for internal app links (routes to /@handle, posts, waves, chats without reloading the app).
 */
val LocalOnInternalLinkClick = staticCompositionLocalOf<((String) -> Unit)?> { null }

private const val INLINE_OWNER_BADGE_ID = "owner_mention_badge"

fun extractHashtagsFromText(text: String): List<String> {
    val regex = Regex("""(#[A-Za-z0-9_]+)""")
    return regex.findAll(text).map { it.value.trim() }.distinct().toList()
}

fun stripTrailingUrlPunctuation(raw: String): Pair<String, String> {
    var end = raw.length
    while (end > 0 && raw[end - 1] in charArrayOf('.', ',', '!', '?', ';', ':', ')', ']')) {
        end--
    }
    return raw.substring(0, end) to raw.substring(end)
}

fun isInternalMegaChatUrl(rawUrl: String): Boolean {
    val clean = rawUrl.trim().lowercase()
    return clean.startsWith("/") ||
        clean.startsWith("megachat://") ||
        clean.startsWith("megachatgo://") ||
        clean.startsWith("#") ||
        clean.contains("megachat.app") ||
        clean.contains("megachatgo.app") ||
        clean.contains("megachat-go.vercel.app") ||
        clean.contains("megachatgo.vercel.app") ||
        clean.contains("megachat.go") ||
        clean.contains("mc.megachat.go") ||
        clean.contains("mc.lyno")
}

fun handleMegaChatLinkClick(
    rawUrl: String,
    context: Context,
    onInternalLinkClick: ((String) -> Unit)?,
    onMentionClick: ((String) -> Unit)? = null
) {
    val cleanUrl = stripTrailingUrlPunctuation(rawUrl.trim()).first
    if (cleanUrl.isBlank()) return
    if (isInternalMegaChatUrl(cleanUrl) && onInternalLinkClick != null) {
        onInternalLinkClick(cleanUrl)
        return
    }
    if (cleanUrl.startsWith("@") && onMentionClick != null) {
        onMentionClick(cleanUrl)
        return
    }
    val finalUrl = if (
        !cleanUrl.startsWith("http://", ignoreCase = true) &&
        !cleanUrl.startsWith("https://", ignoreCase = true) &&
        !cleanUrl.contains("://")
    ) {
        "https://$cleanUrl"
    } else {
        cleanUrl
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

/**
 * Linkify matching the user's React Linkify specification:
 * export function Linkify({ text }: { text: string })
 * Parts matching (@[a-z0-9_.]+) are rendered in #1d9bf0 with medium font weight (500),
 * and route to /@username on click.
 */
@Composable
fun Linkify(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    mentionColor: Color = Color(0xFF1D9BF0),
    fontSize: TextUnit = 14.sp,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Normal,
    fontFamily: FontFamily? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    onMentionClick: ((String) -> Unit)? = null
) {
    LinkifiedText(
        text = text,
        modifier = modifier,
        isOwn = false,
        color = color,
        mentionColor = mentionColor,
        mentionFontWeight = FontWeight.Medium,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        onMentionClick = onMentionClick
    )
}

/**
 * Reusable LinkifiedText component for MegaChat Go.
 * Uses LinkAnnotation.Clickable so parent containers keep long-press/double-tap gestures intact
 * while URLs, internal routes, @mentions, and #hashtags navigate directly inside the app.
 */
@Composable
fun LinkifiedText(
    text: String,
    modifier: Modifier = Modifier,
    isOwn: Boolean = false,
    color: Color = Color.Unspecified,
    mentionColor: Color = if (isOwn) Color(0xFFE9D5FF) else Color(0xFF1D9BF0),
    mentionFontWeight: FontWeight = FontWeight.Medium,
    fontSize: TextUnit = 14.sp,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Normal,
    fontFamily: FontFamily? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    onMentionClick: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val ambientMentionClick = LocalOnMentionClick.current
    val ambientInternalLinkClick = LocalOnInternalLinkClick.current
    val badgeDirectory = LocalMegaChatBadgeDirectory.current
    val effectiveMentionClick = onMentionClick ?: ambientMentionClick

    val urlPattern = remember {
        Regex("""(https?://[^\s]+|www\.[^\s]+|megachat(?:go)?://[^\s]+|megachat\.app/[^\s]+|megachatgo\.app/[^\s]+|megachat-go\.vercel\.app/[^\s]+|megachatgo\.vercel\.app/[^\s]+|megachat\.go/[^\s]+|mc\.megachat\.go/[^\s]+|mc\.lyno/[^\s]+|/(?:post|user|profile|wave|join|story|chat|messages|p|s|share)/[^\s]+|/@[A-Za-z0-9_.]+)""")
    }
    val mentionRegex = remember {
        Regex("""(@[A-Za-z0-9_.]+)""")
    }
    val hashtagRegex = remember {
        Regex("""(#[A-Za-z0-9_]+)""")
    }

    val linkColor = if (isOwn) Color(0xFF93C5FD) else Color(0xFF3B82F6)

    val inlineContent = remember(fontSize) {
        val baseSp = if (fontSize == TextUnit.Unspecified) 14f else fontSize.value
        val badgeDp = (baseSp + 2f).coerceIn(13f, 18f).dp
        val widthSp = ((baseSp + 2f).coerceIn(13f, 18f) * 2f + 6f).sp
        val heightSp = (baseSp + 2f).coerceIn(13f, 18f).sp
        mapOf(
            INLINE_OWNER_BADGE_ID to InlineTextContent(
                Placeholder(
                    width = widthSp,
                    height = heightSp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MegaChatVerifiedAndOwnerBadges(
                        isVerified = true,
                        isOwner = true,
                        badgeSize = badgeDp,
                        leadingSpacing = 3.dp
                    )
                }
            }
        )
    }

    val annotatedString = remember(
        text,
        isOwn,
        color,
        linkColor,
        mentionColor,
        mentionFontWeight,
        ambientInternalLinkClick,
        effectiveMentionClick,
        badgeDirectory
    ) {
        buildAnnotatedString {
            val combinedRegex = Regex("""(https?://[^\s]+|www\.[^\s]+|megachat(?:go)?://[^\s]+|megachat\.app/[^\s]+|megachatgo\.app/[^\s]+|megachat-go\.vercel\.app/[^\s]+|megachatgo\.vercel\.app/[^\s]+|megachat\.go/[^\s]+|mc\.megachat\.go/[^\s]+|mc\.lyno/[^\s]+|/(?:post|user|profile|wave|join|story|chat|messages|p|s|share)/[^\s]+|/@[A-Za-z0-9_.]+|@[A-Za-z0-9_.]+|#[A-Za-z0-9_]+)""")
            var lastIdx = 0
            val matches = combinedRegex.findAll(text)

            for (match in matches) {
                if (match.range.first > lastIdx) {
                    append(text.substring(lastIdx, match.range.first))
                }
                val rawToken = match.value
                val (token, trailingPunct) = stripTrailingUrlPunctuation(rawToken)
                val isUrl = urlPattern.matches(token) || token.startsWith("/")
                val isMention = !isUrl && mentionRegex.matches(token) && !token.equals("@highlight", ignoreCase = true)
                val isHashtag = !isUrl && !isMention && hashtagRegex.matches(token)

                when {
                    isUrl && token.isNotBlank() -> {
                        val targetUrl = token
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "URL",
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = linkColor,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = TextDecoration.Underline
                                    )
                                ),
                                linkInteractionListener = {
                                    handleMegaChatLinkClick(
                                        rawUrl = targetUrl,
                                        context = context,
                                        onInternalLinkClick = ambientInternalLinkClick,
                                        onMentionClick = effectiveMentionClick
                                    )
                                }
                            )
                        ) {
                            append(token)
                        }
                        if (trailingPunct.isNotEmpty()) append(trailingPunct)
                    }
                    isMention && token.length > 1 -> {
                        val mentionToken = token
                        val isOwnerMention = isOwnerMentionHandle(mentionToken, badgeDirectory)
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "MENTION",
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = mentionColor,
                                        fontWeight = mentionFontWeight,
                                        textDecoration = TextDecoration.Underline
                                    )
                                ),
                                linkInteractionListener = {
                                    if (effectiveMentionClick != null) {
                                        effectiveMentionClick(mentionToken)
                                    } else {
                                        ambientInternalLinkClick?.invoke("/@${mentionToken.removePrefix("@")}")
                                    }
                                }
                            )
                        ) {
                            append(token)
                        }
                        if (isOwnerMention) {
                            appendInlineContent(INLINE_OWNER_BADGE_ID, " [Owner]")
                        }
                        if (trailingPunct.isNotEmpty()) append(trailingPunct)
                    }
                    isHashtag && token.length > 1 -> {
                        val hashtagToken = token
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "HASHTAG",
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = linkColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                ),
                                linkInteractionListener = {
                                    ambientInternalLinkClick?.invoke(hashtagToken)
                                }
                            )
                        ) {
                            append(token)
                        }
                        if (trailingPunct.isNotEmpty()) append(trailingPunct)
                    }
                    else -> {
                        append(rawToken)
                    }
                }
                lastIdx = match.range.last + 1
            }
            if (lastIdx < text.length) {
                append(text.substring(lastIdx))
            }
        }
    }

    Text(
        text = annotatedString,
        inlineContent = inlineContent,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow
    )
}

