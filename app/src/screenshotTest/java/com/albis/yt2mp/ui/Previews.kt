package com.albis.yt2mp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.fake.FakePreviewData
import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.Progress
import com.albis.yt2mp.model.Source
import com.albis.yt2mp.ui.components.EmptyHistory
import com.albis.yt2mp.ui.components.ResultCard
import com.albis.yt2mp.ui.components.SourceTabs
import com.albis.yt2mp.ui.components.UrlEntry
import com.albis.yt2mp.ui.components.WarnNotice
import com.albis.yt2mp.ui.screens.SettingsScreen
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.ThemePref
import com.albis.yt2mp.ui.theme.Yt2mpTheme

@Composable
fun Frame(
    dark: Boolean,
    source: Source = Source.YouTube,
    content: @Composable () -> Unit,
) {
    Yt2mpTheme(pref = if (dark) ThemePref.Dark else ThemePref.Light, source = source) {
        val palette = LocalPalette.current
        Column(
            Modifier
                .fillMaxWidth()
                .background(palette.bg)
                .padding(18.dp),
        ) { content() }
    }
}

@PreviewTest
@Preview(name = "Result card · dark", widthDp = 400, heightDp = 760)
@Composable
fun ResultCardDark() = Frame(dark = true) {
    ResultCard(
        media = FakePreviewData.media,
        progressFor = { Progress.Idle },
        onDownload = {}, onStop = {}, onRetry = {},
    )
}

@PreviewTest
@Preview(name = "Result card · light", widthDp = 400, heightDp = 760)
@Composable
fun ResultCardLight() = Frame(dark = false) {
    ResultCard(
        media = FakePreviewData.media,
        progressFor = { Progress.Idle },
        onDownload = {}, onStop = {}, onRetry = {},
    )
}

@PreviewTest
@Preview(name = "Downloading", widthDp = 400, heightDp = 760)
@Composable
fun ResultCardDownloading() = Frame(dark = true) {
    ResultCard(
        media = FakePreviewData.media,
        progressFor = { format: Format ->
            when (format.id) {
                "m4a" -> Progress.Running(0.62f, format.bytes)
                "1080" -> Progress.Failed("Couldn't reach the site.")
                "720" -> Progress.Done("Download/yt2mp")
                else -> Progress.Idle
            }
        },
        onDownload = {}, onStop = {}, onRetry = {},
    )
}

@PreviewTest
@Preview(name = "Empty screen", widthDp = 400, heightDp = 400)
@Composable
fun EmptyScreen() = Frame(dark = true) {
    UrlEntry(
        value = "",
        placeholder = Source.YouTube.placeholder,
        submitLabel = "Fetch",
        loading = false,
        enabled = true,
        onValueChange = {}, onSubmit = {},
    )
    EmptyHistory(Modifier.padding(top = 14.dp))
}

@PreviewTest
@Preview(name = "Tabs · degraded source", widthDp = 400, heightDp = 200)
@Composable
fun TabsDegraded() = Yt2mpTheme(source = Source.TikTok) {
    val palette = LocalPalette.current
    Column(Modifier.background(palette.bg)) {
        SourceTabs(selected = Source.TikTok, dark = true, onSelect = {})
        WarnNotice(
            text = "TikTok downloads aren't working at the moment.",
            modifier = Modifier.padding(18.dp),
        )
    }
}

@PreviewTest
@Preview(name = "Settings · dark", widthDp = 400, heightDp = 900)
@Composable
fun SettingsDark() = Yt2mpTheme(pref = ThemePref.Dark, source = Source.YouTube) {
    SettingsScreen(
        theme = ThemePref.Dark,
        defaultAudio = "m4a",
        saveLocation = com.albis.yt2mp.data.SaveLocation.MUSIC_AND_FILES,
        aiEndpoint = "",
        downloaderVersion = "2026.08.19",
        updating = false,
        updateMessage = null,
        appVersion = "0.1.3",
        appUpdateVersion = null,
        appUpdateBusy = false,
        appUpdateMessage = null,
        appUpdateProgress = null,
        onThemeChange = {},
        onDefaultAudioChange = {},
        onSaveLocationChange = {},
        onAiEndpointChange = {},
        onCheckForUpdate = {},
        onCheckForAppUpdate = {},
        onInstallAppUpdate = {},
        onBack = {},
    )
}

@PreviewTest
@Preview(name = "Download failed", widthDp = 400, heightDp = 760)
@Composable
fun ResultCardFailed() = Frame(dark = true) {
    ResultCard(
        media = FakePreviewData.media,
        progressFor = { format: Format ->
            when (format.id) {
                "m4a" -> Progress.Done("Never Gonna Give You Up.m4a")
                "1080" -> Progress.Failed("Couldn't reach the site.")
                else -> Progress.Idle
            }
        },
        onDownload = {}, onStop = {}, onRetry = {},
    )
}
