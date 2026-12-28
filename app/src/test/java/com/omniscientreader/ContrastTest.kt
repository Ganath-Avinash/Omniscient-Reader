package com.omniscientreader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.omniscientreader.ui.theme.Accent
import com.omniscientreader.ui.theme.DarkInk
import com.omniscientreader.ui.theme.HighContrastInk
import com.omniscientreader.ui.theme.InkColors
import com.omniscientreader.ui.theme.LightInk
import com.omniscientreader.ui.theme.TextSizes
import com.omniscientreader.ui.theme.ThemeMode
import com.omniscientreader.ui.theme.inkFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA: normal text needs a contrast ratio of at least 4.5:1 in every theme. */
class ContrastTest {
    private fun ratio(a: Color, b: Color): Float {
        val hi = maxOf(a.luminance(), b.luminance()); val lo = minOf(a.luminance(), b.luminance())
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun check(name: String, c: InkColors, minAccent: Float = 4.5f) {
        val pairs = mapOf(
            "ink on paper" to ratio(c.ink, c.paper),
            "ink on panel" to ratio(c.ink, c.panel),
            "paper on ink (buttons)" to ratio(c.paper, c.ink),
            "dark text on accent buttons" to ratio(Color(0xFF1A1A1A), c.accent),
        )
        pairs.forEach { (what, r) -> assertTrue("$name: $what is only ${"%.2f".format(r)}:1", r >= 4.5f) }
        val onPaper = ratio(c.accentText, c.paper); val onPanel = ratio(c.accentText, c.panel)
        assertTrue("$name: accent text on paper is only ${"%.2f".format(onPaper)}:1", onPaper >= minAccent)
        assertTrue("$name: accent text on panel is only ${"%.2f".format(onPanel)}:1", onPanel >= minAccent)
    }

    @Test fun light() = check("light", LightInk)
    @Test fun dark() = check("dark", DarkInk)
    @Test fun highContrast() = check("high contrast", HighContrastInk)

    // Every accent the reader can pick must stay readable in every theme (high contrast aims for 7:1).
    @Test fun everyAccentInEveryTheme() {
        for (a in Accent.entries) {
            check("light + ${a.label}", inkFor(ThemeMode.LIGHT, a))
            check("dark + ${a.label}", inkFor(ThemeMode.DARK, a))
            check("high contrast + ${a.label}", inkFor(ThemeMode.HIGH_CONTRAST, a), minAccent = 7f)
        }
    }

    @Test fun textSizesSnapToTheThreeLevels() {
        assertEquals(1.0f, TextSizes.snap(0.5f)); assertEquals(1.0f, TextSizes.snap(1.05f))
        assertEquals(1.15f, TextSizes.snap(1.2f)); assertEquals(1.3f, TextSizes.snap(1.6f)); assertEquals(1.3f, TextSizes.snap(2.0f))
    }
}
