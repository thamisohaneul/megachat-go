package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepPurplePrimary

/**
 * Ambient handler for @mention clicks throughout the app (routes to /@handle or peep profile).
 */
val LocalOnMentionClick = staticCompositionLocalOf<((String) -> Unit)?> { null }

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
        maxLines = maxLines,
        overflow = overflow,
        onMentionClick = onMentionClick
    )
}

/**
 * Reusable LinkifiedText component for MegaChat Go.
 * Formats URLs and @mentions with clickable links and profile navigation.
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
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    onMentionClick: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val ambientMentionClick = LocalOnMentionClick.current
    val effectiveMentionClick = onMentionClick ?: ambientMentionClick

    val urlRegex = remember {
        Regex("""(https?://[^\s]+|www\.[^\s]+|megachat\.go/[^\s]+|mc\.lyno/[^\s]+)""")
    }
    val mentionRegex = remember {
        Regex("""(@[A-Za-z0-9_.]+)""")
    }

    val linkColor = if (isOwn) Color(0xFFE9D5FF) else DeepPurplePrimary

    val annotatedString = remember(text, isOwn, color, linkColor, mentionColor, mentionFontWeight) {
        buildAnnotatedString {
            // Combined regex matching URLs and mentions
            val combinedRegex = Regex("""(https?://[^\s]+|www\.[^\s]+|megachat\.go/[^\s]+|mc\.lyno/[^\s]+|@[A-Za-z0-9_.]+)""")
            var lastIdx = 0
            val matches = combinedRegex.findAll(text)

            for (match in matches) {
                if (match.range.first > lastIdx) {
                    append(text.substring(lastIdx, match.range.first))
                }
                val token = match.value
                val isUrl = urlRegex.matches(token)
                val isMention = mentionRegex.matches(token) && !token.equals("@highlight", ignoreCase = true)

                if (isUrl) {
                    pushStringAnnotation(tag = "URL", annotation = token)
                    pushStringAnnotation(tag = "CLICKABLE", annotation = "URL:$token")
                    withStyle(
                        style = SpanStyle(
                            color = linkColor,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append(token)
                    }
                    pop()
                    pop()
                } else if (isMention) {
                    pushStringAnnotation(tag = "MENTION", annotation = token)
                    pushStringAnnotation(tag = "CLICKABLE", annotation = "MENTION:$token")
                    withStyle(
                        style = SpanStyle(
                            color = mentionColor,
                            fontWeight = mentionFontWeight
                        )
                    ) {
                        append(token)
                    }
                    pop()
                    pop()
                } else {
                    append(token)
                }
                lastIdx = match.range.last + 1
            }
            if (lastIdx < text.length) {
                append(text.substring(lastIdx))
            }
        }
    }

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = annotatedString,
        modifier = modifier.pointerInput(annotatedString, effectiveMentionClick) {
            detectTapGestures { pos ->
                textLayoutResult?.let { layoutResult ->
                    val offset = layoutResult.getOffsetForPosition(pos)
                    val urlAnnotation = annotatedString.getStringAnnotations("URL", offset, offset).firstOrNull()
                    if (urlAnnotation != null) {
                        val rawUrl = urlAnnotation.item
                        val finalUrl = if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) {
                            "https://$rawUrl"
                        } else {
                            rawUrl
                        }
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl))
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                        return@detectTapGestures
                    }

                    val mentionAnnotation = annotatedString.getStringAnnotations("MENTION", offset, offset).firstOrNull()
                    if (mentionAnnotation != null && effectiveMentionClick != null) {
                        effectiveMentionClick(mentionAnnotation.item)
                    }
                }
            }
        },
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        maxLines = maxLines,
        overflow = overflow,
        onTextLayout = { textLayoutResult = it }
    )
}
