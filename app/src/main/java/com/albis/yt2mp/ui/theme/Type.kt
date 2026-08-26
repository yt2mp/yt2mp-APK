package com.albis.yt2mp.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.albis.yt2mp.R

private fun interWeight(weight: Int) = Font(
    R.font.inter_variable,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    weight = FontWeight(weight),
)

val Inter = FontFamily(
    interWeight(400),
    interWeight(500),
    interWeight(600),
    interWeight(650),
)

val PlexMono = FontFamily(
    Font(R.font.plex_mono_regular, FontWeight.Normal),
    Font(R.font.plex_mono_medium, FontWeight.Medium),
    Font(R.font.plex_mono_semibold, FontWeight.SemiBold),
)

/**
 * The typographic personality is one contrast: headings tracked tight and
 * negative, tiny uppercase overlines tracked wide. Everything else follows.
 */
object Type {
    val title = TextStyle(
        fontFamily = Inter,
        fontSize = 25.sp,
        fontWeight = FontWeight(600),
        letterSpacing = (-0.028).em,
        lineHeight = 28.sp,
    )

    val cardTitle = TextStyle(
        fontFamily = Inter,
        fontSize = 16.sp,
        fontWeight = FontWeight(600),
        letterSpacing = (-0.01).em,
        lineHeight = 21.sp,
    )

    val body = TextStyle(
        fontFamily = Inter,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    )

    val sub = TextStyle(
        fontFamily = Inter,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    val label = TextStyle(
        fontFamily = Inter,
        fontSize = 14.sp,
        fontWeight = FontWeight(600),
        letterSpacing = (-0.005).em,
    )

    val button = TextStyle(
        fontFamily = Inter,
        fontSize = 14.sp,
        fontWeight = FontWeight(600),
    )

    /** Section headers: small, uppercase, widely tracked. */
    val overline = TextStyle(
        fontFamily = Inter,
        fontSize = 11.sp,
        fontWeight = FontWeight(600),
        letterSpacing = 0.09.em,
    )

    val tab = TextStyle(
        fontFamily = Inter,
        fontSize = 12.sp,
        fontWeight = FontWeight(600),
        letterSpacing = 0.01.em,
    )

    /** Every figure in the app, so digits sit in fixed columns. */
    val mono = TextStyle(
        fontFamily = PlexMono,
        fontSize = 12.sp,
        fontFeatureSettings = "tnum",
    )

    val monoSmall = TextStyle(
        fontFamily = PlexMono,
        fontSize = 11.sp,
        fontFeatureSettings = "tnum",
    )
}
