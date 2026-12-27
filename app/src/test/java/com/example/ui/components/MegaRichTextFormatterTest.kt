package com.example.ui.components

import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MegaRichTextFormatterTest {

    @Test
    fun singleAndDoubleAsteriskBoldWorksAndStripsDelimiters() {
        val single = formatMegaRichText("Hello *Lyno* world")
        assertEquals("Hello Lyno world", single.text)
        assertTrue(single.spanStyles.any {
            it.item.fontWeight == FontWeight.Bold &&
                single.text.substring(it.start, it.end) == "Lyno"
        })

        val doubled = formatMegaRichText("Hello **Lyno** world")
        assertEquals("Hello Lyno world", doubled.text)
        assertTrue(doubled.spanStyles.any {
            it.item.fontWeight == FontWeight.Bold &&
                doubled.text.substring(it.start, it.end) == "Lyno"
        })
    }

    @Test
    fun slashItalicAndAngleCancelledWork() {
        val formatted = formatMegaRichText("Look /Lyno/ and <Cancelled>")
        assertEquals("Look Lyno and Cancelled", formatted.text)
        assertTrue(formatted.spanStyles.any {
            it.item.fontStyle == FontStyle.Italic &&
                formatted.text.substring(it.start, it.end) == "Lyno"
        })
        assertTrue(formatted.spanStyles.any {
            it.item.textDecoration == TextDecoration.LineThrough &&
                formatted.text.substring(it.start, it.end) == "Cancelled"
        })
    }

    @Test
    fun spacingAdjacentToDelimitersDisablesFormatting() {
        val cases = listOf(
            "* Lyno*",
            "*Lyno *",
            "* Lyno *",
            "** Lyno**",
            "**Lyno **",
            "/ Lyno/",
            "/Lyno /",
            "< Lyno>",
            "<Lyno >",
            "a < b > c",
            "12/05/2026",
            "a/b/c",
            "2*3*4"
        )
        cases.forEach { raw ->
            val result = formatMegaRichText(raw)
            assertEquals("Expected literal preservation for '$raw'", raw, result.text)
            assertTrue(
                "Expected no formatting spans for '$raw'",
                result.spanStyles.none {
                    it.item.fontWeight == FontWeight.Bold ||
                        it.item.fontStyle == FontStyle.Italic ||
                        it.item.textDecoration == TextDecoration.LineThrough
                }
            )
        }
    }

    @Test
    fun multiWordInsideDelimitersAndNestedFormatsWork() {
        val multi = formatMegaRichText("*Lyno is live* and /very fast/")
        assertEquals("Lyno is live and very fast", multi.text)
        assertTrue(multi.spanStyles.any {
            it.item.fontWeight == FontWeight.Bold &&
                multi.text.substring(it.start, it.end) == "Lyno is live"
        })
        assertTrue(multi.spanStyles.any {
            it.item.fontStyle == FontStyle.Italic &&
                multi.text.substring(it.start, it.end) == "very fast"
        })

        val nested = formatMegaRichText("*/Lyno/*")
        assertEquals("Lyno", nested.text)
        assertTrue(nested.spanStyles.any {
            it.item.fontWeight == FontWeight.Bold &&
                it.item.fontStyle == FontStyle.Italic &&
                nested.text.substring(it.start, it.end) == "Lyno"
        })
    }

    @Test
    fun urlsAndMentionsRemainIntactInLinkifiedRichText() {
        val urlRich = buildMegaRichAnnotatedText("Visit https://example.com/a/b and *@lyno*")
        assertEquals("Visit https://example.com/a/b and @lyno", urlRich.text)
        assertTrue(urlRich.spanStyles.none {
            it.item.fontStyle == FontStyle.Italic
        })
        assertTrue(urlRich.spanStyles.any {
            it.item.fontWeight == FontWeight.Bold &&
                urlRich.text.substring(it.start, it.end) == "@lyno"
        })
    }
}
