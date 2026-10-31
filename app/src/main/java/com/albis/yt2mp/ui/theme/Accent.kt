package com.albis.yt2mp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.albis.yt2mp.model.Source

@Immutable
data class Accent(val color: Color, val pressed: Color, val on: Color)

private val White = Color(0xFFFFFFFF)
private val Black = Color(0xFF000000)

// Every dark-theme accent is a light tint, so filled controls take dark ink
// (white on them measured under 3:1), the same warm near-black as desktop.
private val Ink = Color(0xFF1A1714)

private fun a(light: Long, lightPress: Long, dark: Long, darkPress: Long, dk: Boolean) =
    if (dk) Accent(Color(dark), Color(darkPress), Ink) else Accent(Color(light), Color(lightPress), White)

/** The same colours as desktop's `.page-*` rules, one per tab. */
fun accentFor(source: Source, dark: Boolean): Accent = when (source) {
    Source.YouTube -> a(0xFFD70029, 0xFFB30022, 0xFFFF4D67, 0xFFFF7186, dark)
    Source.Spotify -> Accent(
        Color(0xFF1ED760), Color(if (dark) 0xFF3BE477 else 0xFF1DB954), Black,
    )
    Source.TikTok -> a(0xFF00868A, 0xFF026E71, 0xFF25DBD3, 0xFF5AE7E1, dark)
    Source.Instagram -> a(0xFFC62D78, 0xFFA72463, 0xFFFF5FA2, 0xFFFF85B8, dark)
    Source.X -> a(0xFF38424E, 0xFF232C36, 0xFF9FB0C4, 0xFFBCCADB, dark)
    Source.Twitch -> a(0xFF7B3FE4, 0xFF6832C4, 0xFFA87BFF, 0xFFBD9BFF, dark)
    Source.Link -> a(0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA, 0xFF93C5FD, dark)
    Source.Ai -> a(0xFFC026D3, 0xFFA21CAF, 0xFFE879F9, 0xFFF0ABFC, dark)
    Source.Convert -> a(0xFF15803D, 0xFF166534, 0xFF4ADE80, 0xFF86EFAC, dark)
    Source.Find -> a(0xFF0E7490, 0xFF155E75, 0xFF22D3EE, 0xFF67E8F9, dark)
    Source.History -> a(0xFFB45309, 0xFF92400E, 0xFFFBBF24, 0xFFFCD34D, dark)
}

val LocalAccent = staticCompositionLocalOf {
    Accent(Color(0xFF2F6FED), Color(0xFF2559C8), White)
}

val LocalPalette = staticCompositionLocalOf { DarkPalette }
