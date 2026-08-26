package com.albis.yt2mp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.albis.yt2mp.model.Source

@Immutable
data class Accent(val color: Color, val pressed: Color, val on: Color)

private val White = Color(0xFFFFFFFF)

// Dark text on the light accents, which would be unreadable under white.
private val Ink = Color(0xFF15161A)

fun accentFor(source: Source, dark: Boolean): Accent = when (source) {
    Source.YouTube -> if (dark) Accent(Color(0xFFFF4D67), Color(0xFFFF7186), White)
    else Accent(Color(0xFFD70029), Color(0xFFB30022), White)

    Source.TikTok -> if (dark) Accent(Color(0xFF25DBD3), Color(0xFF5AE7E1), Ink)
    else Accent(Color(0xFF00868A), Color(0xFF026E71), White)

    Source.Instagram -> if (dark) Accent(Color(0xFFFF5FA2), Color(0xFFFF85B8), White)
    else Accent(Color(0xFFC62D78), Color(0xFFA72463), White)

    Source.X -> if (dark) Accent(Color(0xFF9FB0C4), Color(0xFFBCCADB), Ink)
    else Accent(Color(0xFF38424E), Color(0xFF232C36), White)

    Source.Twitch -> if (dark) Accent(Color(0xFFA87BFF), Color(0xFFBD9BFF), White)
    else Accent(Color(0xFF7B3FE4), Color(0xFF6832C4), White)

    Source.Link -> if (dark) Accent(Color(0xFF5B8DFF), Color(0xFF7BA3FF), White)
    else Accent(Color(0xFF2F6FED), Color(0xFF2559C8), White)

    Source.Ai -> if (dark) Accent(Color(0xFFE3B45C), Color(0xFFEDC77E), Ink)
    else Accent(Color(0xFF97650F), Color(0xFF7D530B), White)
}

val LocalAccent = staticCompositionLocalOf {
    Accent(Color(0xFF2F6FED), Color(0xFF2559C8), White)
}

val LocalPalette = staticCompositionLocalOf { DarkPalette }
