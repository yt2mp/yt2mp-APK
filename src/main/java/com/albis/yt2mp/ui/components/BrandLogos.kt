package com.albis.yt2mp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.model.Source

/**
 * The sites' own marks, in their own colours, and the app's own for the tabs
 * that are not a site. The path data is the desktop app's BrandLogos.tsx,
 * copied verbatim: the published logos, not redrawings. X and TikTok's note
 * have an official light and an official dark form, so they follow the theme.
 *
 * The logos are trademarks of their owners and are used only to name the site
 * each tab downloads from.
 */
@Composable
fun SourceLogo(source: Source, dark: Boolean, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    val ink = if (dark) Color.White else Color.Black
    Canvas(modifier.size(size)) {
        when (source) {
            Source.YouTube -> box(28.57f, 20f) {
                fill(YOUTUBE_BODY, Color(0xFFFF0000))
                fill("M11.4253 14.2854L18.8477 10.0004L11.4253 5.71533V14.2854Z", Color.White)
            }
            Source.Spotify -> box(24f, 24f) {
                drawCircle(Color.Black, 11f, Offset(12f, 12f))
                fill(SPOTIFY, Color(0xFF1ED760))
            }
            Source.TikTok -> box(256f, 290f) {
                fill(TIKTOK_RED, Color(0xFFFF004F))
                fill(TIKTOK_INK, ink)
                fill(TIKTOK_CYAN, Color(0xFF00F2EA))
            }
            Source.Instagram -> box(132f, 132f) {
                val gradient = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFDD55), Color(0xFFFF543E), Color(0xFFC837AB)),
                    start = Offset(0f, 132f),
                    end = Offset(132f, 0f),
                )
                withTransform({ translate(1.004f, 1f) }) { fillBrush(INSTAGRAM_BODY, gradient) }
                withTransform({ translate(1.004f, 1f) }) {
                    fillBrush(
                        INSTAGRAM_BODY,
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF3771C8), Color(0x003771C8)),
                            center = Offset(10f, 8f),
                            radius = 95f,
                        ),
                    )
                }
                fill(INSTAGRAM_GLYPH, Color.White)
            }
            Source.X -> box(251f, 256f) { fill(X_MARK, ink) }
            Source.Twitch -> box(2400f, 2800f) {
                val purple = Color(0xFF9146FF)
                val poly = Path().apply {
                    moveTo(2200f, 1300f); lineTo(1800f, 1700f); lineTo(1400f, 1700f)
                    lineTo(1050f, 2050f); lineTo(1050f, 1700f); lineTo(600f, 1700f)
                    lineTo(600f, 200f); lineTo(2200f, 200f); close()
                }
                drawPath(poly, Color.White)
                fill(
                    "M500,0L0,500v1800h600v500l500-500h400l900-900V0H500z M2200,1300l-400,400h-400l-350,350v-350H600V200h1600V1300z",
                    purple,
                )
                drawRect(purple, Offset(1700f, 550f), Size(200f, 600f))
                drawRect(purple, Offset(1150f, 550f), Size(200f, 600f))
            }
            Source.Link -> tile(Color(0xFF2563EB)) {
                line("M10 14a4.6 4.6 0 0 0 6.5 0l3.2-3.2a4.6 4.6 0 0 0-6.5-6.5l-1.3 1.3")
                line("M14 10a4.6 4.6 0 0 0-6.5 0l-3.2 3.2a4.6 4.6 0 0 0 6.5 6.5l1.3-1.3")
            }
            Source.Ai -> tile(Color(0xFFC026D3)) {
                fill(
                    "M12 2l2.2 6.1L20.4 10l-6.2 2.2L12 18.4 9.8 12.2 3.6 10l6.2-1.9L12 2zm6.6 12.2l1 2.7 2.8 1-2.8 1-1 2.8-1-2.8-2.7-1 2.7-1 1-2.7z",
                    Color.White,
                )
            }
            Source.Convert -> tile(Color(0xFF16A34A)) {
                line("M3.5 8h15.5M15 4l4 4-4 4")
                line("M20.5 16H5M9 12l-4 4 4 4")
            }
            Source.Find -> tile(Color(0xFF0891B2)) {
                strokeCircle(Offset(10.5f, 10.5f), 6.5f)
                line("M15.5 15.5 21 21")
            }
            Source.History -> tile(Color(0xFFD97706)) {
                strokeCircle(Offset(12f, 12f), 8.5f)
                line("M12 7.5V12l3 2")
            }
        }
    }
}

/** yt2mp's own mark: the "2" of the name turning into an arrow. */
@Composable
fun AppMark(dark: Boolean, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    val ground = if (dark) Color(0xFF141217) else Color(0xFFF1EADB)
    val edge = if (dark) Color(0xFF2E2A33) else Color(0xFFD9CEB8)
    val ink = if (dark) Color(0xFFF1EADB) else Color(0xFF141217)
    Canvas(modifier.size(size)) {
        box(100f, 100f) {
            drawRoundRect(ground, Offset(0.5f, 0.5f), Size(99f, 99f), CornerRadius(22f))
            drawRoundRect(edge, Offset(0.5f, 0.5f), Size(99f, 99f), CornerRadius(22f), style = Stroke(1f))
            drawPath(
                parse("M30 35 A18 18 0 1 1 58.5 50 L28 71"),
                ink,
                style = Stroke(16f, join = StrokeJoin.Round),
            )
            val arrow = Path().apply {
                moveTo(19f, 64f); lineTo(59f, 64f); lineTo(59f, 54f); lineTo(82f, 72.5f)
                lineTo(59f, 91f); lineTo(59f, 81f); lineTo(19f, 81f); close()
            }
            // Stroke first, fill over it: the edge shows only outside the arrow.
            drawPath(arrow, ground, style = Stroke(9f, join = StrokeJoin.Round))
            drawPath(arrow, Color(0xFFFF4A1C))
        }
    }
}

// ---------- drawing helpers ----------

private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()

/** Scales a drawing authored in a [w] x [h] box to fit the canvas, centred. */
private fun DrawScope.box(w: Float, h: Float, block: DrawScope.() -> Unit) {
    val s = minOf(size.width / w, size.height / h)
    withTransform({
        translate((size.width - w * s) / 2, (size.height - h * s) / 2)
        scale(s, s, Offset.Zero)
    }) { block() }
}

private fun DrawScope.fill(d: String, color: Color) = drawPath(parse(d), color)

private fun DrawScope.fillBrush(d: String, brush: Brush) = drawPath(parse(d), brush)

/** A filled rounded tile in the tab's colour with a white line mark, as desktop draws them. */
private fun DrawScope.tile(color: Color, block: DrawScope.() -> Unit) = box(24f, 24f) {
    drawRoundRect(color, Offset.Zero, Size(24f, 24f), CornerRadius(6f))
    withTransform({
        translate(4.5f, 4.5f)
        scale(0.625f, 0.625f, Offset.Zero)
    }) { block() }
}

private fun DrawScope.line(d: String) = drawPath(
    parse(d),
    Color.White,
    style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
)

private fun DrawScope.strokeCircle(center: Offset, radius: Float) = drawCircle(
    Color.White, radius, center, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
)

private const val YOUTUBE_BODY =
    "M27.9727 3.12324C27.6435 1.89323 26.6768 0.926623 25.4468 0.597366C23.2197 2.24288e-07 14.285 0 14.285 0C14.285 0 5.35042 2.24288e-07 3.12323 0.597366C1.89323 0.926623 0.926623 1.89323 0.597366 3.12324C2.24288e-07 5.35042 0 10 0 10C0 10 2.24288e-07 14.6496 0.597366 16.8768C0.926623 18.1068 1.89323 19.0734 3.12323 19.4026C5.35042 20 14.285 20 14.285 20C14.285 20 23.2197 20 25.4468 19.4026C26.6768 19.0734 27.6435 18.1068 27.9727 16.8768C28.5701 14.6496 28.5701 10 28.5701 10C28.5701 10 28.5677 5.35042 27.9727 3.12324Z"

private const val SPOTIFY =
    "M12 0C5.4 0 0 5.4 0 12s5.4 12 12 12 12-5.4 12-12S18.66 0 12 0zm5.521 17.34c-.24.359-.66.48-1.021.24-2.82-1.74-6.36-2.101-10.561-1.141-.418.122-.779-.179-.899-.539-.12-.421.18-.78.54-.9 4.56-1.021 8.52-.6 11.64 1.32.42.18.479.659.301 1.02zm1.44-3.3c-.301.42-.841.6-1.262.3-3.239-1.98-8.159-2.58-11.939-1.38-.479.12-1.02-.12-1.14-.6-.12-.48.12-1.021.6-1.141C9.6 9.9 15 10.561 18.72 12.84c.361.181.54.78.241 1.2zm.12-3.36C15.24 8.4 8.82 8.16 5.16 9.301c-.6.179-1.2-.181-1.38-.721-.18-.601.18-1.2.72-1.381 4.26-1.26 11.28-1.02 15.721 1.621.539.3.719 1.02.419 1.56-.299.421-1.02.599-1.559.3z"

private const val TIKTOK_RED =
    "M189.720224,104.421475 C208.398189,117.766281 231.279538,125.618095 255.992548,125.618095 L255.992548,78.0872726 C251.315611,78.0882654 246.650588,77.6008156 242.074913,76.6318726 L242.074913,114.045382 C217.363889,114.045382 194.485518,106.193568 175.80259,92.8497541 L175.80259,189.846306 C175.80259,238.368905 136.447224,277.701437 87.902784,277.701437 C69.7897057,277.701437 52.9543216,272.228299 38.9691786,262.841664 C54.9309256,279.153859 77.1908018,289.273158 101.81744,289.273158 C150.364858,289.273158 189.72221,249.940626 189.72221,201.416041 L189.72221,104.421475 L189.720224,104.421475 Z M206.889179,56.4687254 C197.343701,46.0456391 191.076347,32.5757434 189.720224,17.6842019 L189.720224,11.5707278 L176.531282,11.5707278 C179.851103,30.497877 191.174632,46.6681056 206.889179,56.4687254 L206.889179,56.4687254 Z M69.6735517,225.606854 C64.3403943,218.617757 61.4583846,210.068027 61.4712906,201.277053 C61.4712906,179.084685 79.472186,161.090739 101.680438,161.090739 C105.819294,161.089747 109.933331,161.723134 113.877603,162.974023 L113.877603,114.380938 C109.268175,113.749536 104.616057,113.481488 99.9659254,113.579773 L99.9659254,151.402303 C96.0186741,150.151413 91.9026521,149.516041 87.7628035,149.520012 C65.5545513,149.520012 47.5546487,167.511972 47.5546487,189.707318 C47.5546487,205.401018 56.552118,218.98806 69.6735517,225.606854 Z"

private const val TIKTOK_INK =
    "M175.80259,92.8487613 C194.485518,106.192575 217.363889,114.044389 242.074913,114.044389 L242.074913,76.6308799 C228.281375,73.6942679 216.070311,66.4897401 206.889179,56.4687254 C191.173639,46.6671128 179.851103,30.4968842 176.531282,11.5707278 L141.8876,11.5707278 L141.8876,201.414056 C141.809172,223.545865 123.839052,241.466346 101.678453,241.466346 C88.6195635,241.466346 77.0180599,235.24466 69.6705734,225.606854 C56.5501325,218.98806 47.5526631,205.400025 47.5526631,189.708311 C47.5526631,167.51495 65.5525657,149.521004 87.760818,149.521004 C92.0158278,149.521004 96.1169583,150.183182 99.9639399,151.403295 L99.9639399,113.580765 C52.272289,114.565593 13.9166419,153.513923 13.9166419,201.415048 C13.9166419,225.326893 23.4680767,247.004014 38.9701714,262.842657 C52.9553144,272.228299 69.7906985,277.70243 87.9037768,277.70243 C136.449209,277.70243 175.803582,238.367912 175.803582,189.846306 L175.803582,92.8487613 L175.80259,92.8487613 Z"

private const val TIKTOK_CYAN =
    "M242.074913,76.6308799 L242.074913,66.5145593 C229.636505,66.5334219 217.442318,63.0517795 206.889179,56.4677326 C216.231139,66.6902795 228.532545,73.7389425 242.074913,76.6308799 Z M176.531282,11.5707278 C176.214589,9.76190185 175.971361,7.9411627 175.80259,6.11347418 L175.80259,0 L127.968973,0 L127.968973,189.845313 C127.89253,211.974144 109.923403,229.894625 87.760818,229.894625 C81.2542071,229.894625 75.1109499,228.350869 69.6705734,225.607847 C77.0180599,235.24466 88.6195635,241.465353 101.678453,241.465353 C123.837066,241.465353 141.810164,223.546857 141.8876,201.415048 L141.8876,11.5707278 L176.531282,11.5707278 Z M99.9659254,113.580765 L99.9659254,102.811203 C95.9690357,102.265179 91.9393845,101.991175 87.9047695,101.99315 C39.3553659,101.99315 0,141.326686 0,189.845313 C0,220.263769 15.4673478,247.071522 38.9711641,262.840672 C23.4690694,247.003021 13.9176347,225.324907 13.9176347,201.414056 C13.9176347,153.513923 52.272289,114.565593 99.9659254,113.580765 Z"

private const val INSTAGRAM_BODY =
    "M65.03 0C37.888 0 29.95.028 28.407.156c-5.57.463-9.036 1.34-12.812 3.22-2.91 1.445-5.205 3.12-7.47 5.468C4 13.126 1.5 18.394.595 24.656c-.44 3.04-.568 3.66-.594 19.188-.01 5.176 0 11.988 0 21.125 0 27.12.03 35.05.16 36.59.45 5.42 1.3 8.83 3.1 12.56 3.44 7.14 10.01 12.5 17.75 14.5 2.68.69 5.64 1.07 9.44 1.25 1.61.07 18.02.12 34.44.12 16.42 0 32.84-.02 34.41-.1 4.4-.207 6.955-.55 9.78-1.28 7.79-2.01 14.24-7.29 17.75-14.53 1.765-3.64 2.66-7.18 3.065-12.317.088-1.12.125-18.977.125-36.81 0-17.836-.04-35.66-.128-36.78-.41-5.22-1.305-8.73-3.127-12.44-1.495-3.037-3.155-5.305-5.565-7.624C116.9 4 111.64 1.5 105.372.596 102.335.157 101.73.027 86.19 0H65.03z"

private const val INSTAGRAM_GLYPH =
    "M66.004 18c-13.036 0-14.672.057-19.792.29-5.11.234-8.598 1.043-11.65 2.23-3.157 1.226-5.835 2.866-8.503 5.535-2.67 2.668-4.31 5.346-5.54 8.502-1.19 3.053-2 6.542-2.23 11.65C18.06 51.327 18 52.964 18 66s.058 14.667.29 19.787c.235 5.11 1.044 8.598 2.23 11.65 1.227 3.157 2.867 5.835 5.536 8.503 2.667 2.67 5.345 4.314 8.5 5.54 3.054 1.187 6.543 1.996 11.652 2.23 5.12.233 6.755.29 19.79.29 13.037 0 14.668-.057 19.788-.29 5.11-.234 8.602-1.043 11.656-2.23 3.156-1.226 5.83-2.87 8.497-5.54 2.67-2.668 4.31-5.346 5.54-8.502 1.18-3.053 1.99-6.542 2.23-11.65.23-5.12.29-6.752.29-19.788 0-13.036-.06-14.672-.29-19.792-.24-5.11-1.05-8.598-2.23-11.65-1.23-3.157-2.87-5.835-5.54-8.503-2.67-2.67-5.34-4.31-8.5-5.535-3.06-1.187-6.55-1.996-11.66-2.23-5.12-.233-6.75-.29-19.79-.29zm-4.306 8.65c1.278-.002 2.704 0 4.306 0 12.816 0 14.335.046 19.396.276 4.68.214 7.22.996 8.912 1.653 2.24.87 3.837 1.91 5.516 3.59 1.68 1.68 2.72 3.28 3.592 5.52.657 1.69 1.44 4.23 1.653 8.91.23 5.06.28 6.58.28 19.39s-.05 14.33-.28 19.39c-.214 4.68-.996 7.22-1.653 8.91-.87 2.24-1.912 3.835-3.592 5.514-1.68 1.68-3.275 2.72-5.516 3.59-1.69.66-4.232 1.44-8.912 1.654-5.06.23-6.58.28-19.396.28-12.817 0-14.336-.05-19.396-.28-4.68-.216-7.22-.998-8.913-1.655-2.24-.87-3.84-1.91-5.52-3.59-1.68-1.68-2.72-3.276-3.592-5.517-.657-1.69-1.44-4.23-1.653-8.91-.23-5.06-.276-6.58-.276-19.398s.046-14.33.276-19.39c.214-4.68.996-7.22 1.653-8.912.87-2.24 1.912-3.84 3.592-5.52 1.68-1.68 3.28-2.72 5.52-3.592 1.692-.66 4.233-1.44 8.913-1.655 4.428-.2 6.144-.26 15.09-.27zm29.928 7.97c-3.18 0-5.76 2.577-5.76 5.758 0 3.18 2.58 5.76 5.76 5.76 3.18 0 5.76-2.58 5.76-5.76 0-3.18-2.58-5.76-5.76-5.76zm-25.622 6.73c-13.613 0-24.65 11.037-24.65 24.65 0 13.613 11.037 24.645 24.65 24.645C79.617 90.645 90.65 79.613 90.65 66S79.616 41.35 66.003 41.35zm0 8.65c8.836 0 16 7.163 16 16 0 8.836-7.164 16-16 16-8.837 0-16-7.164-16-16 0-8.837 7.163-16 16-16z"

private const val X_MARK =
    "M149.078767,108.398529 L242.331303,0 L220.233437,0 L139.262272,94.1209195 L74.5908396,0 L0,0 L97.7958952,142.3275 L0,256 L22.0991185,256 L107.606755,156.605109 L175.904525,256 L250.495364,256 L149.07334,108.398529 L149.078767,108.398529 Z M118.810995,143.581438 L108.902233,129.408828 L30.0617399,16.6358981 L64.0046968,16.6358981 L127.629893,107.647252 L137.538655,121.819862 L220.243874,240.120681 L186.300917,240.120681 L118.810995,143.586865 L118.810995,143.581438 Z"
