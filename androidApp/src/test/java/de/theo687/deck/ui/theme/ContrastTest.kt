package de.theo687.deck.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sichert die Lesbarkeit der Palette (WCAG AA, 4.5:1 für Text). */
class ContrastTest {
    private fun ratio(a: Color, b: Color): Float {
        val l1 = maxOf(a.luminance(), b.luminance())
        val l2 = minOf(a.luminance(), b.luminance())
        return (l1 + 0.05f) / (l2 + 0.05f)
    }

    @Test fun darkAccentButton() = assertTrue(ratio(GraphiteDark.Accent, GraphiteDark.AccentInk) >= 4.5f)
    @Test fun lightAccentButton() = assertTrue(ratio(GraphiteLight.Accent, GraphiteLight.AccentInk) >= 4.5f)
    @Test fun darkBodyText() = assertTrue(ratio(GraphiteDark.Ink, GraphiteDark.Bg) >= 4.5f)
    @Test fun lightBodyText() = assertTrue(ratio(GraphiteLight.Ink, GraphiteLight.Bg) >= 4.5f)
    @Test fun darkSecondaryText() = assertTrue(ratio(GraphiteDark.Ink2, GraphiteDark.Bg) >= 4.5f)
    @Test fun lightSecondaryText() = assertTrue(ratio(GraphiteLight.Ink2, GraphiteLight.Bg) >= 4.5f)
}
