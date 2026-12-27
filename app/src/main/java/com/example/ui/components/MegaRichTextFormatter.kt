package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle

data class RichTextStyleState(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val strikethrough: Boolean = false
) {
    fun toSpanStyle(
        baseColor: Color = Color.Unspecified,
        baseFontWeight: FontWeight? = null,
        extraDecoration: TextDecoration? = null
    ): SpanStyle? {
        val decList = buildList {
            if (extraDecoration != null && extraDecoration != TextDecoration.None) {
                add(extraDecoration)
            }
            if (strikethrough) {
                add(TextDecoration.LineThrough)
            }
        }
        val combinedDec = when (decList.size) {
            0 -> null
            1 -> decList[0]
            else -> TextDecoration.combine(decList)
        }
        val weight = when {
            bold -> FontWeight.Bold
            baseFontWeight != null -> baseFontWeight
            else -> null
        }
        val style = if (italic) FontStyle.Italic else null
        if (baseColor == Color.Unspecified && weight == null && style == null && combinedDec == null) {
            return null
        }
        return SpanStyle(
            color = baseColor,
            fontWeight = weight,
            fontStyle = style,
            textDecoration = combinedDec
        )
    }
}

private val RICH_URL_AT_START_REGEX = Regex(
    """^(https?://[^\s<>"]+|www\.[^\s<>"]+|megachat(?:go)?://[^\s<>"]+|megachat\.app/[^\s<>"]+|megachatgo\.app/[^\s<>"]+|megachat-go\.vercel\.app/[^\s<>"]+|megachatgo\.vercel\.app/[^\s<>"]+|megachat\.go/[^\s<>"]+|mc\.megachat\.go/[^\s<>"]+|mc\.lyno/[^\s<>"]+|/(?:post|user|profile|wave|join|story|chat|messages|p|s|share)/[^\s<>"]+|/@[A-Za-z0-9_.]+)"""
)

private val RICH_MENTION_AT_START_REGEX = Regex("""^(@[A-Za-z0-9_.]+)""")
private val RICH_HASHTAG_AT_START_REGEX = Regex("""^(#[A-Za-z0-9_.]+)""")

private data class RichFormatMatch(
    val openLen: Int,
    val closeStart: Int,
    val closeLen: Int,
    val styleDelta: RichTextStyleState
)

/**
 * Finds a valid inline formatting span starting at [pos] within [start..end):
 * - `**text**` -> Bold
 * - `*text*`   -> Bold
 * - `/text/`   -> Italic
 * - `<text>`   -> Cancelled (strikethrough)
 *
 * Strictly enforces NO spacing adjacent to opening or closing delimiters:
 * `* Lyno*`, `*Lyno *`, `/ Lyno/`, `< Lyno>` do NOT format.
 * Multi-word phrases with spaces inside (e.g. `*hello world*`) format normally.
 */
private fun findInlineFormatMatch(
    text: String,
    pos: Int,
    sliceStart: Int,
    end: Int,
    currentStyle: RichTextStyleState
): RichFormatMatch? {
    if (pos >= end) return null
    val ch = text[pos]
    if (ch != '*' && ch != '/' && ch != '<') return null

    // Left boundary: must be start of text, start of inner formatted slice, or preceded by non-letter/digit
    val leftBoundaryOk = pos == 0 || pos == sliceStart || !text[pos - 1].isLetterOrDigit()
    if (!leftBoundaryOk) return null

    val lineEnd = run {
        var idx = pos
        while (idx < end && text[idx] != '\n' && text[idx] != '\r') {
            idx++
        }
        idx
    }

    if (ch == '*') {
        // Handle duplicated asterisks: **text** (bold)
        if (pos + 1 < lineEnd && text[pos + 1] == '*') {
            val contentStart = pos + 2
            if (contentStart >= lineEnd) return null
            val firstInner = text[contentStart]
            if (firstInner.isWhitespace() || firstInner == '*') return null

            var scan = contentStart + 1
            while (scan + 1 < lineEnd) {
                if (text[scan] == '*' && text[scan + 1] == '*' && text[scan - 1] != '*') {
                    val lastInner = text[scan - 1]
                    if (!lastInner.isWhitespace()) {
                        val afterClose = scan + 2
                        val rightOk = afterClose >= end ||
                            !text[afterClose].isLetterOrDigit() ||
                            text[afterClose] == '<' ||
                            text[afterClose] == '/'
                        if (rightOk) {
                            return RichFormatMatch(
                                openLen = 2,
                                closeStart = scan,
                                closeLen = 2,
                                styleDelta = currentStyle.copy(bold = true)
                            )
                        }
                    }
                }
                scan++
            }
            return null
        }

        // Single asterisk: *text* (bold)
        val contentStart = pos + 1
        if (contentStart >= lineEnd) return null
        val firstInner = text[contentStart]
        if (firstInner.isWhitespace() || firstInner == '*') return null

        var scan = contentStart + 1
        while (scan < lineEnd) {
            if (text[scan] == '*' &&
                text[scan - 1] != '*' &&
                (scan + 1 >= lineEnd || text[scan + 1] != '*')
            ) {
                val lastInner = text[scan - 1]
                if (!lastInner.isWhitespace()) {
                    val afterClose = scan + 1
                    val rightOk = afterClose >= end ||
                        !text[afterClose].isLetterOrDigit() ||
                        text[afterClose] == '<' ||
                        text[afterClose] == '/'
                    if (rightOk) {
                        return RichFormatMatch(
                            openLen = 1,
                            closeStart = scan,
                            closeLen = 1,
                            styleDelta = currentStyle.copy(bold = true)
                        )
                    }
                }
            }
            scan++
        }
        return null
    }

    if (ch == '/') {
        val contentStart = pos + 1
        if (contentStart >= lineEnd) return null
        val firstInner = text[contentStart]
        if (firstInner.isWhitespace() || firstInner == '/') return null

        var scan = contentStart + 1
        while (scan < lineEnd) {
            if (text[scan] == '/') {
                val lastInner = text[scan - 1]
                if (!lastInner.isWhitespace()) {
                    val afterClose = scan + 1
                    val rightOk = afterClose >= end ||
                        !text[afterClose].isLetterOrDigit() ||
                        text[afterClose] == '*' ||
                        text[afterClose] == '<'
                    if (rightOk) {
                        return RichFormatMatch(
                            openLen = 1,
                            closeStart = scan,
                            closeLen = 1,
                            styleDelta = currentStyle.copy(italic = true)
                        )
                    }
                }
            }
            scan++
        }
        return null
    }

    // ch == '<' -> <text> (strikethrough / cancelled)
    val contentStart = pos + 1
    if (contentStart >= lineEnd) return null
    val firstInner = text[contentStart]
    if (firstInner.isWhitespace() || firstInner == '>') return null

    var scan = contentStart + 1
    while (scan < lineEnd) {
        if (text[scan] == '>') {
            val lastInner = text[scan - 1]
            if (!lastInner.isWhitespace()) {
                val afterClose = scan + 1
                val rightOk = afterClose >= end ||
                    !text[afterClose].isLetterOrDigit() ||
                    text[afterClose] == '*' ||
                    text[afterClose] == '/'
                if (rightOk) {
                    return RichFormatMatch(
                        openLen = 1,
                        closeStart = scan,
                        closeLen = 1,
                        styleDelta = currentStyle.copy(strikethrough = true)
                    )
                }
            }
        }
        scan++
    }
    return null
}

/**
 * Formats plain display text with `*bold*`, `**bold**`, `/italic/`, and `<strikethrough>` inline syntax.
 * Respects the strict no-adjacent-spacing rule (`* word*` stays literal).
 */
fun formatMegaRichText(
    text: String,
    baseColor: Color = Color.Unspecified,
    baseFontWeight: FontWeight? = null,
    searchQuery: String = ""
): AnnotatedString {
    if (text.isEmpty()) return AnnotatedString("")
    val formatted = buildAnnotatedString {
        appendRichTextRange(
            text = text,
            start = 0,
            end = text.length,
            style = RichTextStyleState(),
            baseColor = baseColor,
            baseFontWeight = baseFontWeight,
            parseLinksAndMentions = false,
            useLinkAnnotations = false,
            linkColor = Color.Unspecified,
            mentionColor = Color.Unspecified,
            mentionFontWeight = FontWeight.Medium,
            hashtagColor = Color.Unspecified,
            emitClickableCombinedTag = false,
            onUrlClick = null,
            onMentionClick = null,
            onHashtagClick = null,
            onOwnerBadgeInline = null
        )
    }
    return applyRichSearchHighlight(formatted, searchQuery)
}

/**
 * Builds an [AnnotatedString] supporting inline formatting (`*bold*`, `**bold**`, `/italic/`, `<cancelled>`)
 * plus clickable URLs, `@mentions`, `#hashtags`, and optional `LinkAnnotation` or string-annotation emission.
 */
fun buildMegaRichAnnotatedText(
    text: String,
    baseColor: Color = Color.Unspecified,
    baseFontWeight: FontWeight? = null,
    linkColor: Color = Color(0xFF3B82F6),
    mentionColor: Color = Color(0xFF1D9BF0),
    mentionFontWeight: FontWeight = FontWeight.Medium,
    hashtagColor: Color = linkColor,
    useLinkAnnotations: Boolean = false,
    emitClickableCombinedTag: Boolean = false,
    searchQuery: String = "",
    onUrlClick: ((String) -> Unit)? = null,
    onMentionClick: ((String) -> Unit)? = null,
    onHashtagClick: ((String) -> Unit)? = null,
    onOwnerBadgeInline: ((AnnotatedString.Builder, String) -> Unit)? = null
): AnnotatedString {
    if (text.isEmpty()) return AnnotatedString("")
    val built = buildAnnotatedString {
        appendRichTextRange(
            text = text,
            start = 0,
            end = text.length,
            style = RichTextStyleState(),
            baseColor = baseColor,
            baseFontWeight = baseFontWeight,
            parseLinksAndMentions = true,
            useLinkAnnotations = useLinkAnnotations,
            linkColor = linkColor,
            mentionColor = mentionColor,
            mentionFontWeight = mentionFontWeight,
            hashtagColor = hashtagColor,
            emitClickableCombinedTag = emitClickableCombinedTag,
            onUrlClick = onUrlClick,
            onMentionClick = onMentionClick,
            onHashtagClick = onHashtagClick,
            onOwnerBadgeInline = onOwnerBadgeInline
        )
    }
    return applyRichSearchHighlight(built, searchQuery)
}

private fun applyRichSearchHighlight(
    source: AnnotatedString,
    searchQuery: String
): AnnotatedString {
    val q = searchQuery.trim()
    if (q.isEmpty() || source.text.isEmpty()) return source
    val highlightSpan = SpanStyle(
        background = Color(0xFFFFEB3B),
        color = Color.Black,
        fontWeight = FontWeight.Bold
    )
    return buildAnnotatedString {
        append(source)
        var startIdx = 0
        while (true) {
            val matchIdx = source.text.indexOf(q, startIdx, ignoreCase = true)
            if (matchIdx == -1) break
            addStyle(highlightSpan, matchIdx, matchIdx + q.length)
            startIdx = matchIdx + q.length
        }
    }
}

private fun AnnotatedString.Builder.appendRichTextRange(
    text: String,
    start: Int,
    end: Int,
    style: RichTextStyleState,
    baseColor: Color,
    baseFontWeight: FontWeight?,
    parseLinksAndMentions: Boolean,
    useLinkAnnotations: Boolean,
    linkColor: Color,
    mentionColor: Color,
    mentionFontWeight: FontWeight,
    hashtagColor: Color,
    emitClickableCombinedTag: Boolean,
    onUrlClick: ((String) -> Unit)?,
    onMentionClick: ((String) -> Unit)?,
    onHashtagClick: ((String) -> Unit)?,
    onOwnerBadgeInline: ((AnnotatedString.Builder, String) -> Unit)?
) {
    var i = start
    val plainBuffer = StringBuilder()

    fun flushPlain() {
        if (plainBuffer.isEmpty()) return
        val content = plainBuffer.toString()
        plainBuffer.clear()
        val span = style.toSpanStyle(baseColor = baseColor, baseFontWeight = baseFontWeight)
        if (span != null) {
            withStyle(span) { append(content) }
        } else {
            append(content)
        }
    }

    while (i < end) {
        val sliceView = text.subSequence(i, end)

        // 1. Check URLs / internal routes first (only if preceded by non-letter/digit or start of slice)
        if (parseLinksAndMentions && (i == 0 || i == start || !text[i - 1].isLetterOrDigit())) {
            val urlMatch = RICH_URL_AT_START_REGEX.find(sliceView)
            if (urlMatch != null) {
                flushPlain()
                val rawToken = urlMatch.value
                val (token, trailingPunct) = stripTrailingUrlPunctuation(rawToken)
                if (token.isNotBlank()) {
                    val spanStyle = style.toSpanStyle(
                        baseColor = linkColor,
                        baseFontWeight = FontWeight.SemiBold,
                        extraDecoration = TextDecoration.Underline
                    ) ?: SpanStyle(
                        color = linkColor,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline
                    )
                    if (useLinkAnnotations) {
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "URL",
                                styles = TextLinkStyles(style = spanStyle),
                                linkInteractionListener = { onUrlClick?.invoke(token) }
                            )
                        ) {
                            append(token)
                        }
                    } else {
                        pushStringAnnotation(tag = "URL", annotation = token)
                        if (emitClickableCombinedTag) {
                            pushStringAnnotation(tag = "CLICKABLE", annotation = "URL:$token")
                        }
                        withStyle(spanStyle) { append(token) }
                        if (emitClickableCombinedTag) pop()
                        pop()
                    }
                    if (trailingPunct.isNotEmpty()) {
                        plainBuffer.append(trailingPunct)
                    }
                } else {
                    plainBuffer.append(rawToken)
                }
                i += rawToken.length
                continue
            }

            // 2. Check @mentions
            val mentionMatch = RICH_MENTION_AT_START_REGEX.find(sliceView)
            if (mentionMatch != null) {
                val rawToken = mentionMatch.value
                val (token, trailingPunct) = stripTrailingUrlPunctuation(rawToken)
                if (token.length > 1 && !token.equals("@highlight", ignoreCase = true)) {
                    flushPlain()
                    val spanStyle = style.toSpanStyle(
                        baseColor = mentionColor,
                        baseFontWeight = if (style.bold) FontWeight.Bold else mentionFontWeight,
                        extraDecoration = if (useLinkAnnotations) TextDecoration.Underline else null
                    ) ?: SpanStyle(color = mentionColor, fontWeight = mentionFontWeight)

                    if (useLinkAnnotations) {
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "MENTION",
                                styles = TextLinkStyles(style = spanStyle),
                                linkInteractionListener = { onMentionClick?.invoke(token) }
                            )
                        ) {
                            append(token)
                        }
                    } else {
                        pushStringAnnotation(tag = "MENTION", annotation = token)
                        pushStringAnnotation(tag = "MENTION_HANDLE", annotation = token)
                        if (emitClickableCombinedTag) {
                            pushStringAnnotation(tag = "CLICKABLE", annotation = "MENTION:$token")
                        }
                        withStyle(spanStyle) { append(token) }
                        if (emitClickableCombinedTag) pop()
                        pop()
                        pop()
                    }
                    onOwnerBadgeInline?.invoke(this, token)
                    if (trailingPunct.isNotEmpty()) {
                        plainBuffer.append(trailingPunct)
                    }
                    i += rawToken.length
                    continue
                }
            }

            // 3. Check #hashtags
            val hashtagMatch = RICH_HASHTAG_AT_START_REGEX.find(sliceView)
            if (hashtagMatch != null) {
                val rawToken = hashtagMatch.value
                val (token, trailingPunct) = stripTrailingUrlPunctuation(rawToken)
                if (token.length > 1) {
                    flushPlain()
                    val spanStyle = style.toSpanStyle(
                        baseColor = hashtagColor,
                        baseFontWeight = FontWeight.Bold
                    ) ?: SpanStyle(color = hashtagColor, fontWeight = FontWeight.Bold)
                    if (useLinkAnnotations) {
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "HASHTAG",
                                styles = TextLinkStyles(style = spanStyle),
                                linkInteractionListener = { onHashtagClick?.invoke(token) }
                            )
                        ) {
                            append(token)
                        }
                    } else {
                        pushStringAnnotation(tag = "HASHTAG", annotation = token)
                        if (emitClickableCombinedTag) {
                            pushStringAnnotation(tag = "CLICKABLE", annotation = "HASHTAG:$token")
                        }
                        withStyle(spanStyle) { append(token) }
                        if (emitClickableCombinedTag) pop()
                        pop()
                    }
                    if (trailingPunct.isNotEmpty()) {
                        plainBuffer.append(trailingPunct)
                    }
                    i += rawToken.length
                    continue
                }
            }
        }

        // 4. Check inline formatting delimiters: **bold**, *bold*, /italic/, <cancelled>
        val formatMatch = findInlineFormatMatch(text, i, start, end, style)
        if (formatMatch != null) {
            flushPlain()
            appendRichTextRange(
                text = text,
                start = i + formatMatch.openLen,
                end = formatMatch.closeStart,
                style = formatMatch.styleDelta,
                baseColor = baseColor,
                baseFontWeight = baseFontWeight,
                parseLinksAndMentions = parseLinksAndMentions,
                useLinkAnnotations = useLinkAnnotations,
                linkColor = linkColor,
                mentionColor = mentionColor,
                mentionFontWeight = mentionFontWeight,
                hashtagColor = hashtagColor,
                emitClickableCombinedTag = emitClickableCombinedTag,
                onUrlClick = onUrlClick,
                onMentionClick = onMentionClick,
                onHashtagClick = onHashtagClick,
                onOwnerBadgeInline = onOwnerBadgeInline
            )
            i = formatMatch.closeStart + formatMatch.closeLen
            continue
        }

        // If we are at an unmatched ** pair, consume both asterisks literally so the second
        // asterisk cannot mistakenly initiate a single-* bold span.
        if (text[i] == '*' && i + 1 < end && text[i + 1] == '*') {
            plainBuffer.append("**")
            i += 2
            continue
        }

        plainBuffer.append(text[i])
        i++
    }
    flushPlain()
}
