package com.albis.yt2mp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Surfaces and text, carried over verbatim from the desktop app's styles.css
 * so the two builds read as the same product.
 *
 * These sit outside MaterialTheme.colorScheme because the palette is one
 * neutral ramp plus a per-source accent — a shape M3's roles don't express.
 */
@Immutable
data class Palette(
    val bg: Color,
    val chrome: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val danger: Color,
    val warn: Color,
    val warnBg: Color,
    val ok: Color,
)

val LightPalette = Palette(
    bg = Color(0xFFF1EADB),
    chrome = Color(0xFFE8DFCB),
    surface = Color(0xFFF8F4EC),
    surface2 = Color(0xFFECE4D3),
    surface3 = Color(0xFFE2D8C3),
    border = Color(0xFFD9CEB8),
    borderStrong = Color(0xFFC3B69C),
    text = Color(0xFF141217),
    text2 = Color(0xFF57504A),
    text3 = Color(0xFF877E71),
    danger = Color(0xFFD1343C),
    warn = Color(0xFF9A6410),
    warnBg = Color(0xFFFDF5E6),
    ok = Color(0xFF1A7F52),
)

// The cream theme at night, as on desktop: a charcoal that leans brown, with
// the logo's cream as the ink instead of white.
val DarkPalette = Palette(
    bg = Color(0xFF1A1714),
    chrome = Color(0xFF141210),
    surface = Color(0xFF24201C),
    surface2 = Color(0xFF2C2621),
    surface3 = Color(0xFF352E28),
    border = Color(0xFF332D27),
    borderStrong = Color(0xFF463E36),
    text = Color(0xFFF1EADB),
    text2 = Color(0xFFA89F90),
    text3 = Color(0xFF8A8174),
    danger = Color(0xFFFF6B70),
    warn = Color(0xFFE0A94A),
    warnBg = Color(0xFF2A2213),
    ok = Color(0xFF4AC48A),
)
