package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaBubbleStyleSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Official MegaChat Go verified badge: ALWAYS Deep Purple #4A0E8A with white check (never blue).
 */
@Composable
fun OfficialDeepPurpleBadge(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val points = 16
            val outerR = minOf(w, h) * 0.50f
            val innerR = minOf(w, h) * 0.41f
            val path = Path()
            for (i in 0 until points) {
                val angle = (i * 2.0 * PI / points) - PI / 2.0
                val r = if (i % 2 == 0) outerR else innerR
                val px = cx + (cos(angle) * r).toFloat()
                val py = cy + (sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path = path, color = DeepPurplePrimary)
        }
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = "Official verified badge",
            tint = Color.White,
            modifier = Modifier.size(size * 0.60f)
        )
    }
}

/**
 * Displays the official MegaChat Go avatar_url everywhere with a crisp fallback inside #4A0E8A.
 */
@Composable
fun OfficialAvatar(
    avatarUrl: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val cleanUrl = avatarUrl.trim()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(DeepPurplePrimary)
    ) {
        if (cleanUrl.startsWith("http", ignoreCase = true)) {
            AsyncImage(
                model = cleanUrl,
                contentDescription = "MegaChat Go avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "MG",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.36f).sp
            )
        }
    }
}

private val ANNOUNCEMENT_URL_REGEX = Regex(
    """(https?://[^\s<>"')\]]+|www\.[^\s<>"')\]]+)""",
    RegexOption.IGNORE_CASE
)

/**
 * Renders announcement text with tappable links styled in Deep Purple #4A0E8A underline.
 * Validates http/https schemes before launching the browser.
 */
@Suppress("DEPRECATION")
@Composable
fun LinkifiedAnnouncementText(
    text: String,
    textColor: Color,
    linkColor: Color = DeepPurplePrimary,
    fontSize: TextUnit = 15.sp,
    lineHeight: TextUnit = 21.sp,
    modifier: Modifier = Modifier,
    onLinkOpened: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val annotated = remember(text, textColor, linkColor) {
        buildAnnotatedString {
            var cursor = 0
            for (match in ANNOUNCEMENT_URL_REGEX.findAll(text)) {
                val start = match.range.first
                val raw = match.value.trimEnd('.', ',', '!', '?', ';', ':')
                if (start > cursor) {
                    append(text.substring(cursor, start))
                }
                val normalizedUrl = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) {
                    raw
                } else {
                    "https://$raw"
                }
                val endIdx = length + raw.length
                pushStringAnnotation(tag = "URL", annotation = normalizedUrl)
                pushStyle(
                    SpanStyle(
                        color = linkColor,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                append(raw)
                pop()
                pop()
                cursor = start + raw.length
            }
            if (cursor < text.length) {
                append(text.substring(cursor))
            }
        }
    }

    ClickableText(
        text = annotated,
        style = TextStyle(
            color = textColor,
            fontSize = fontSize,
            lineHeight = lineHeight
        ),
        modifier = modifier,
        onClick = { offset ->
            val hit = annotated.getStringAnnotations(tag = "URL", start = offset, end = offset).firstOrNull()
            if (hit != null) {
                val url = hit.item.trim()
                val lower = url.lowercase()
                if (lower.startsWith("https://") || lower.startsWith("http://")) {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                        onLinkOpened?.invoke(url)
                    }.onFailure {
                        Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    )
}

/**
 * Official announcements NEVER have a tail on any bubble style (including Spider).
 */
fun officialNoTailBubbleShape(cornerRadius: Dp = 18.dp): Shape = RoundedCornerShape(cornerRadius)

/**
 * Applies the owner-selected bubble style edge-to-edge with strictly NO tail.
 */
@Composable
fun Modifier.officialAnnouncementBubbleSurface(
    spec: MegaBubbleStyleSpec,
    isDarkMode: Boolean
): Modifier {
    val noTailShape = RoundedCornerShape(18.dp)
    return if (spec.id == "default" || spec.tier == com.example.ui.theme.AppearanceTier.FREE) {
        val bg = if (isDarkMode) Color(0xFF23173B) else Color.White
        this
            .clip(noTailShape)
            .background(bg, noTailShape)
    } else {
        this.megaStyledChatBubble(
            spec = spec,
            isMine = false,
            isDarkMode = isDarkMode,
            defaultShape = noTailShape
        )
    }
}
