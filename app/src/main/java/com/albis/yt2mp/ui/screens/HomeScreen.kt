package com.albis.yt2mp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.fake.FakePreviewData
import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.Media
import com.albis.yt2mp.model.Progress
import com.albis.yt2mp.model.Source
import com.albis.yt2mp.model.notice
import com.albis.yt2mp.ui.components.EmptyHistory
import com.albis.yt2mp.ui.components.InfoNotice
import com.albis.yt2mp.ui.components.ResultCard
import com.albis.yt2mp.ui.components.SourceTabs
import com.albis.yt2mp.ui.components.UrlEntry
import com.albis.yt2mp.ui.components.WarnNotice
import com.albis.yt2mp.ui.components.clickableNoRipple
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.ThemePref
import com.albis.yt2mp.ui.theme.Type
import com.albis.yt2mp.ui.theme.Yt2mpTheme
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(initialUrl: String? = null) {
    var theme by remember { mutableStateOf(ThemePref.Dark) }
    var source by remember { mutableStateOf(Source.YouTube) }

    val dark = theme != ThemePref.Light

    Yt2mpTheme(pref = theme, source = source) {
        HomeContent(
            source = source,
            dark = dark,
            initialUrl = initialUrl,
            onSourceChange = { source = it },
            onToggleTheme = {
                theme = if (theme == ThemePref.Dark) ThemePref.Light else ThemePref.Dark
            },
        )
    }
}

@Composable
private fun HomeContent(
    source: Source,
    dark: Boolean,
    initialUrl: String?,
    onSourceChange: (Source) -> Unit,
    onToggleTheme: () -> Unit,
) {
    val palette = LocalPalette.current

    var url by remember { mutableStateOf(initialUrl.orEmpty()) }
    var loading by remember { mutableStateOf(false) }
    var media by remember { mutableStateOf<Media?>(null) }
    val progress = remember { mutableStateMapOf<String, Progress>() }

    // Until the engine is wired in, a fetch just waits a moment and hands back
    // the stand-in result so the screens can be judged.
    LaunchedEffect(loading) {
        if (loading) {
            delay(900)
            media = FakePreviewData.forSource(source)
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .systemBarsPadding(),
    ) {
        TopBar(onToggleTheme = onToggleTheme, dark = dark)

        SourceTabs(
            selected = source,
            dark = dark,
            onSelect = {
                onSourceChange(it)
                media = null
                progress.clear()
            },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 18.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val aiUnconfigured = source.isAi

            UrlEntry(
                value = url,
                placeholder = source.placeholder,
                submitLabel = if (source.isAi) "Search" else "Fetch",
                loading = loading,
                enabled = !aiUnconfigured,
                onValueChange = { url = it },
                onSubmit = { if (url.isNotBlank()) loading = true },
            )

            if (aiUnconfigured) {
                InfoNotice(
                    "AI search isn't switched on yet. It'll start working once " +
                        "the search service is set up — nothing for you to do."
                )
            }

            source.notice?.let { WarnNotice(it) }

            val current = media
            if (current != null) {
                ResultCard(
                    media = current,
                    progressFor = { progress[it.id] ?: Progress.Idle },
                    onDownload = { progress[it.id] = Progress.Running(0f, it.bytes) },
                    onPause = { format ->
                        val p = progress[format.id]
                        if (p is Progress.Running) progress[format.id] = Progress.Paused(p.fraction)
                    },
                    onResume = { format ->
                        val p = progress[format.id]
                        val at = if (p is Progress.Paused) p.fraction else 0f
                        progress[format.id] = Progress.Running(at, format.bytes)
                    },
                    onStop = { progress[it.id] = Progress.Stopped },
                )
            } else if (!loading) {
                EmptyHistory()
            }
        }
    }

    FakeProgressDriver(progress)
}

/**
 * Advances any running transfer so the bars actually move while the engine is
 * still disconnected.
 */
@Composable
private fun FakeProgressDriver(progress: androidx.compose.runtime.snapshots.SnapshotStateMap<String, Progress>) {
    LaunchedEffect(Unit) {
        while (true) {
            delay(120)
            progress.keys.toList().forEach { key ->
                val p = progress[key]
                if (p is Progress.Running) {
                    val next = p.fraction + 0.012f
                    progress[key] = if (next >= 1f) {
                        Progress.Done("Download/yt2mp")
                    } else {
                        p.copy(fraction = next)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(dark: Boolean, onToggleTheme: () -> Unit) {
    val palette = LocalPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.chrome)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("yt2mp", style = Type.button, color = palette.text2)

        Box(Modifier.weight(1f))

        Icon(
            imageVector = if (dark) Icons.Default.LightMode else Icons.Default.DarkMode,
            contentDescription = "Switch theme",
            tint = palette.text2,
            modifier = Modifier
                .clip(Radius.micro)
                .clickableNoRipple(onToggleTheme)
                .padding(6.dp),
        )
    }
}
