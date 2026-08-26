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
    bg = Color(0xFFF7F7F6),
    chrome = Color(0xFFECEBE9),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF2F1EF),
    surface3 = Color(0xFFE7E5E2),
    border = Color(0xFFDCD9D5),
    borderStrong = Color(0xFFC4C0BA),
    text = Color(0xFF16171A),
    text2 = Color(0xFF55585E),
    text3 = Color(0xFF85888E),
    danger = Color(0xFFD1343C),
    warn = Color(0xFF9A6410),
    warnBg = Color(0xFFFDF5E6),
    ok = Color(0xFF1A7F52),
)

// Not pure black: a warm charcoal, so thumbnails sit on it without the halo
// a #000 ground gives them.
val DarkPalette = Palette(
    bg = Color(0xFF131316),
    chrome = Color(0xFF0E0E11),
    surface = Color(0xFF1A1A1E),
    surface2 = Color(0xFF212127),
    surface3 = Color(0xFF292930),
    border = Color(0xFF2C2C33),
    borderStrong = Color(0xFF3D3D46),
    text = Color(0xFFF2F2F3),
    text2 = Color(0xFFA9ABB2),
    text3 = Color(0xFF7C7F87),
    danger = Color(0xFFFF6B70),
    warn = Color(0xFFE0A94A),
    warnBg = Color(0xFF2A2213),
    ok = Color(0xFF4AC48A),
)
