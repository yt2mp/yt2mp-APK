package com.albis.yt2mp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.albis.yt2mp.model.Source

enum class ThemePref { System, Light, Dark }

@Composable
fun Yt2mpTheme(
    pref: ThemePref = ThemePref.Dark,
    source: Source = Source.YouTube,
    content: @Composable () -> Unit,
) {
    val dark = when (pref) {
        ThemePref.System -> isSystemInDarkTheme()
        ThemePref.Light -> false
        ThemePref.Dark -> true
    }

    val palette = if (dark) DarkPalette else LightPalette
    val accent = accentFor(source, dark)

    // M3's scheme is filled in so stock components (ripples, text fields) land
    // on the right colours, but layout code reads LocalPalette directly.
    val scheme = if (dark) {
        darkColorScheme(
            primary = accent.color,
            onPrimary = accent.on,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.text3,
            outline = palette.borderStrong,
            outlineVariant = palette.border,
            error = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = accent.color,
            onPrimary = accent.on,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.text3,
            outline = palette.borderStrong,
            outlineVariant = palette.border,
            error = palette.danger,
        )
    }

    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalAccent provides accent,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
