package dev.aurastore.store.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/**
 * Text contrast, measured and corrected rather than assumed.
 *
 * The house scheme is drawn by hand and can be checked by eye, but two of the three palettes are not:
 * Material You's dynamic colours come from the wallpaper, and [monetScheme] comes from whatever the
 * user drags the wheel to. Both keep the platform's tone pairs, which clear WCAG AA and still leave
 * secondary lines looking washed out on a phone in daylight. The rule here is stronger than AA: the
 * body ink has to reach [BODY_TEXT_MIN] and the secondary ink [META_TEXT_MIN] against the page they
 * are drawn on, and a scheme that does not is moved along its own tone scale until it does.
 *
 * Moving the tone rather than mixing towards black or white keeps the hue the palette chose. A warm
 * scheme stays warm; the correction only deepens or lifts it.
 */

/** Body copy, on `surface` and `background`: AAA, with room for a subpixel-thin face. */
internal const val BODY_TEXT_MIN = 12.0

/**
 * Secondary copy and the small labels under a title.
 *
 * 9.0 is above AAA's 7.0 on purpose. The old house secondary sat at 7.4:1 and users reported it as
 * light, so the floor is set where a shelf of meta lines reads as text rather than as a hint.
 */
internal const val META_TEXT_MIN = 9.0

/** WCAG 2.x contrast ratio between two opaque colours. */
internal fun contrastRatio(a: Color, b: Color): Double {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/**
 * [this] walked along its tone scale until it reads at [minRatio] against [background].
 *
 * The walk is one tone unit at a time so the result is the nearest legible colour rather than a jump
 * to black or white, and it stops at the end of the scale if even that cannot reach the target. A
 * translucent ink is returned untouched: its alpha belongs to the caller, and a solid replacement
 * would change what the colour is for.
 */
internal fun Color.readableOn(background: Color, minRatio: Double): Color {
    if (alpha < 1f) return this
    if (contrastRatio(this, background) >= minRatio) return this
    val lch = toArgb().toLch()
    // Walk towards whichever end of the scale the background leaves more room on, so a mid-tone page
    // still gets the nearest legible ink instead of a walk that runs out of scale.
    val lighten = contrastRatio(Color.White, background) >= contrastRatio(Color.Black, background)
    val step = if (lighten) 1.0 else -1.0
    var tone = lch.tone
    while (tone > 0.0 && tone < 100.0) {
        tone = (tone + step).coerceIn(0.0, 100.0)
        val candidate = Color(argbOf(lch.copy(tone = tone)))
        if (contrastRatio(candidate, background) >= minRatio) return candidate
    }
    return Color(argbOf(lch.copy(tone = if (lighten) 100.0 else 0.0)))
}
