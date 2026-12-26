package com.cyzer.cyzergen.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Central palette shared with Cyzer Pass so the two apps read as one suite.
 * Keep hex literals here (and nowhere else) — screens reference these tokens.
 */
object CyzerColors {
    val Background = Color(0xFF111111)
    val Surface = Color(0xFF1A1A1A)
    val SurfaceElevated = Color(0xFF222222)
    val SurfaceHighlight = Color(0xFF2A2A2A)
    val Outline = Color(0xFF333333)
    // Cyzer brand palette (Identidade Visual v3): Signal is the accent,
    // Growth is the slightly deeper companion.
    val Accent = Color(0xFF00CF6A)
    val AccentSoft = Color(0x1500CF6A)
    val AccentBorder = Color(0x5000CF6A)
    val AccentTrack = Color(0x3000CF6A)
    val Growth = Color(0xFF06B051)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB0B0B0)
    val TextMuted = Color(0xFF8A8A8A)
    val Warning = Color(0xFFFFC857)
    val WarningSoft = Color(0x1AFFC857)
    val Danger = Color(0xFFFF6B6B)

    // Dark glass tokens shared with Cyzer Pass: translucent dark fill,
    // hairline border and top highlight. Blurred variants are used when real
    // backdrop blur is live (Android 12+); older devices get flat surfaces.
    val GlassCardFill = Color(0xD00E110F)
    val GlassBarFill = Color(0xC80F1210)
    val GlassSheetFill = Color(0xD80D100E)
    val GlassCardFillBlurred = Color(0x990A0D0B)
    val GlassSheetFillBlurred = Color(0xA8080B09)
    val GlassHighlight = Color(0x33FFFFFF)
    // Secondary translucent layers for controls nested inside a glass surface.
    val GlassLayerFill = Color(0x12FFFFFF)
    val GlassLayerBorder = Color(0x1FFFFFFF)
    val AmbientGlow = Color(0x1700CF6A)
    val AmbientGlowSoft = Color(0x0F00CF6A)
    // Lock-screen blooms: slightly denser than the ambient glows so the Haze blur on
    // the unlock card has a visible frosted edge to diffuse.
    val LockBloomPrimary = Color(0x3800CF6A)
    val LockBloomPrimarySoft = Color(0x1A00CF6A)
    val LockBloomSecondary = Color(0x2E06B051)
    val LockBloomSecondarySoft = Color(0x1406B051)
}
