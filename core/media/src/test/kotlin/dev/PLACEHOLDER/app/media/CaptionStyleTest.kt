package dev.PLACEHOLDER.app.media

import org.junit.Assert.*
import org.junit.Test

class CaptionStyleTest {
    @Test fun invalidPreferencesAreClamped() {
        val style = CaptionStyle("unknown", 999, 0x00123456, 0x00765432, Float.NaN).validated()
        assertEquals("sans", style.font)
        assertEquals(32, style.size)
        assertEquals(0xFF123456L, style.textColor)
        assertEquals(0xFF765432L, style.backgroundColor)
        assertEquals(0.6f, style.backgroundOpacity)
        assertEquals(0f, CaptionStyle(backgroundOpacity = -1f).validated().backgroundOpacity)
        assertEquals(1f, CaptionStyle(backgroundOpacity = 2f).validated().backgroundOpacity)
    }

    @Test fun everyOfferedFontAndEffectSurvivesValidation() {
        for (font in captionFontFamilies.keys) {
            for (edge in listOf("none", "outline", "shadow")) {
                val style = CaptionStyle(font = font, bold = true, italic = true, edge = edge, textOpacity = .7f)
                assertEquals(style, style.validated())
            }
        }
    }
    @Test fun invalidReadabilityPreferencesUseSafeValues() {
        assertEquals("outline", CaptionStyle(edge = "invalid").validated().edge)
        assertEquals(1f, CaptionStyle(textOpacity = Float.NaN).validated().textOpacity)
        assertEquals(.25f, CaptionStyle(textOpacity = -1f).validated().textOpacity)
        assertEquals(1f, CaptionStyle(textOpacity = 3f).validated().textOpacity)
    }
}
