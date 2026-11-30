package dev.aurastore.store.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The floor every palette is held to before it reaches a screen.
 *
 * The house ramp is written by hand and the generated ones are arithmetic, so the rule is asserted on
 * both: body text at [BODY_TEXT_MIN], secondary text at [META_TEXT_MIN], in light and in dark. This is
 * the check the complaint about light text asks for — a scheme may change hue, but it may not fade.
 */
class TextContrastTest {

    private fun assertReads(scheme: androidx.compose.material3.ColorScheme, label: String) {
        val body = contrastRatio(scheme.onSurface, scheme.surface)
        val page = contrastRatio(scheme.onBackground, scheme.background)
        val meta = contrastRatio(scheme.onSurfaceVariant, scheme.surface)
        assertTrue("$label body on surface only reaches %.2f".format(body), body >= BODY_TEXT_MIN)
        assertTrue("$label body on background only reaches %.2f".format(page), page >= BODY_TEXT_MIN)
        assertTrue("$label meta on surface only reaches %.2f".format(meta), meta >= META_TEXT_MIN)
        // The meta line is drawn on cards as well as on the page. It only has to clear AA there.
        val onCard = contrastRatio(scheme.onSurfaceVariant, scheme.surfaceContainerHigh)
        assertTrue("$label meta on the highest card only reaches %.2f".format(onCard), onCard >= 4.5)
    }

    @Test
    fun `the house scheme reads in both modes`() {
        assertReads(LightColors.legibleText(), "light")
        assertReads(DarkColors.legibleText(), "dark")
    }

    @Test
    fun `a generated scheme reads at every hue`() {
        for (hue in 0 until 360 step 20) {
            val seed = hsvToArgb(Hsv(hue.toDouble(), 0.55, 0.85))
            for (dark in booleanArrayOf(false, true)) {
                assertReads(
                    monetScheme(seed, dark).legibleText(),
                    "${if (dark) "dark" else "light"} hue $hue",
                )
            }
        }
    }

    @Test
    fun `a colour that already reads is left where the palette put it`() {
        val ink = Color(0xFF1F1A15)
        val paper = Color(0xFFFFFFFF)
        assertEquals(ink, ink.readableOn(paper, META_TEXT_MIN))
    }

    @Test
    fun `a translucent ink keeps its alpha`() {
        // Alpha belongs to the caller (a scrim, a disabled state); correcting it would change the role.
        val faded = Color(0x801F1A15)
        assertEquals(faded, faded.readableOn(Color(0xFFFFFFFF), META_TEXT_MIN))
    }

    @Test
    fun `a light ink on a light page is deepened, not replaced with black`() {
        val pale = Color(0xFFB9AB9B)
        val fixed = pale.readableOn(Color(0xFFFFFFFF), META_TEXT_MIN)
        assertTrue(contrastRatio(fixed, Color(0xFFFFFFFF)) >= META_TEXT_MIN)
        // The hue survives the correction: the result is still warmer in red than in blue.
        assertTrue("hue was lost: ${fixed.toArgb().toString(16)}", fixed.red > fixed.blue)
    }
}
