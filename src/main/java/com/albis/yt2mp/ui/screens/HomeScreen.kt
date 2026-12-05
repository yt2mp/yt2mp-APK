package com.albis.yt2mp.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.albis.yt2mp.model.Progress
import com.albis.yt2mp.model.Source
import com.albis.yt2mp.model.notice
import com.albis.yt2mp.ui.components.AppMark
import com.albis.yt2mp.ui.components.EmptyHistory
import com.albis.yt2mp.ui.components.ErrorNotice
import com.albis.yt2mp.ui.components.InfoNotice
import com.albis.yt2mp.ui.components.FoundList
import com.albis.yt2mp.ui.components.PlaylistCard
import com.albis.yt2mp.download.DownloadCoordinator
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

@Composable
fun HomeScreen(initialUrl: String? = null) {
    val viewModel: HomeViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // Referenced so progress redraws as the coordinator updates.
    val downloads by viewModel.downloads.collectAsState()

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            viewModel.onUrlChange(initialUrl)
            viewModel.onSubmit()
        }
    }

    // Back steps out of settings, then back to the first tab, before it leaves the app.
    BackHandler(enabled = state.showSettings || state.source != Source.entries.first()) {
        if (state.showSettings) viewModel.onCloseSettings() else viewModel.onSourceChange(Source.entries.first())
    }

    Yt2mpTheme(pref = state.theme, source = state.source) {
        val palette = LocalPalette.current

        if (state.showSettings) {
            val history by viewModel.history.collectAsState()
            SettingsScreen(
                theme = state.theme,
                defaultAudio = state.defaultAudio,
                videoCodec = state.videoCodec,
                saveLocation = state.saveLocation,
                keepHistory = state.keepHistory,
                historyCount = history.size,
                checkOnStart = state.checkOnStart,
                groqKey = state.groqKey,
                aiLeft = state.aiLeft,
                aiPerDay = AI_PER_DAY,
                downloaderVersion = state.downloaderVersion,
                updating = state.updating,
                updateMessage = state.updateMessage,
                appVersion = state.appVersion,
                appUpdateVersion = state.appUpdate?.version,
                appUpdateBusy = state.appUpdateBusy,
                appUpdateMessage = state.appUpdateMessage,
                appUpdateProgress = state.appUpdateProgress,
                onThemeChange = viewModel::onThemeChange,
                onDefaultAudioChange = viewModel::onDefaultAudioChange,
                onSaveLocationChange = viewModel::onSaveLocationChange,
                onVideoCodecChange = viewModel::onCodecChange,
                onKeepHistoryChange = viewModel::onKeepHistoryChange,
                onClearHistory = viewModel::onHistoryClear,
                onCheckOnStartChange = viewModel::onCheckOnStartChange,
                onGroqKeyChange = viewModel::onGroqKeyChange,
                onCheckForUpdate = viewModel::onCheckForUpdate,
                onCheckForAppUpdate = viewModel::onCheckForAppUpdate,
                onInstallAppUpdate = viewModel::onInstallAppUpdate,
                onBack = viewModel::onCloseSettings,
            )
            return@Yt2mpTheme
        }

        // Asked for once, and only when a download starts — the notification
        // is how progress stays visible, but refusing it must not block the
        // download itself.
        val askNotifications = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
                .systemBarsPadding()
                .imePadding(),
        ) {
            TopBar(
                dark = state.theme != ThemePref.Light,
                onToggleTheme = viewModel::onThemeToggle,
                onOpenSettings = viewModel::onOpenSettings,
            )

            SourceTabs(
                selected = state.source,
                dark = state.theme != ThemePref.Light,
                onSelect = viewModel::onSourceChange,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(top = 18.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (state.source == Source.Convert) {
                    ConvertScreen(
                        files = state.convertFiles,
                        target = state.convertTarget,
                        onPicked = viewModel::onConvertPicked,
                        onTarget = viewModel::onConvertTarget,
                        onRemove = viewModel::onConvertRemove,
                        onClear = viewModel::onConvertClear,
                        onStart = viewModel::onConvertStart,
                        onStop = viewModel::onConvertStop,
                    )
                    state.error?.let { ErrorNotice(it) }
                    return@Column
                }
                if (state.source == Source.History) {
                    val history by viewModel.history.collectAsState()
                    HistoryScreen(
                        entries = history,
                        onAgain = viewModel::onHistoryAgain,
                        onRemove = viewModel::onHistoryRemove,
                        onClear = viewModel::onHistoryClear,
                    )
                    return@Column
                }
                val aiBlocked = state.source.isAi && !state.aiConfigured

                UrlEntry(
                    value = state.url,
                    placeholder = state.source.placeholder,
                    submitLabel = when {
                        state.source.isAi -> "Search"
                        state.source == Source.Find -> "Scan"
                        else -> "Fetch"
                    },
                    loading = state.fetching,
                    enabled = !aiBlocked,
                    onValueChange = viewModel::onUrlChange,
                    onSubmit = viewModel::onSubmit,
                )

                if (aiBlocked) {
                    InfoNotice(
                        "AI search isn't switched on yet. It'll start working once " +
                            "the search service is set up — nothing for you to do."
                    )
                }

                state.appUpdate?.let {
                    InfoNotice("Version ${it.version} is available. Open Settings, then Updates.")
                }

                state.engineProblem?.let {
                    ErrorNotice("The downloader couldn't start up. $it")
                }

                state.source.notice?.let { WarnNotice(it) }

                state.error?.let { ErrorNotice(it) }

                state.found?.takeIf { it.isNotEmpty() }?.let { items ->
                    FoundList(items, viewModel::onFoundOpen)
                    return@Column
                }

                val playlist = state.playlist
                if (playlist != null) {
                    PlaylistCard(
                        playlist = playlist,
                        picked = state.picked,
                        progressFor = { downloads[it]?.progress ?: Progress.Idle },
                        onToggle = viewModel::onPlaylistToggle,
                        onAll = viewModel::onPlaylistAll,
                        onDownload = { audio ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.onPlaylistDownload(audio)
                        },
                        onStop = { DownloadCoordinator.stop(context, it) },
                        onRetry = { DownloadCoordinator.retry(context, it) },
                        withVideo = state.source != Source.Spotify,
                    )
                    return@Column
                }

                val media = state.media
                if (media != null) {
                    ResultCard(
                        media = media,
                        codec = state.videoCodec,
                        onCodecChange = viewModel::onCodecChange,
                        progressFor = { downloads[it.id]?.progress ?: Progress.Idle },
                        onDownload = { format ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.onDownload(format)
                        },
                        onStop = viewModel::onStop,
                        onRetry = viewModel::onRetry,
                    )
                } else if (!state.fetching) {
                    EmptyHistory()
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    dark: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.chrome)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppMark(dark = dark, size = 22.dp)
        Box(Modifier.padding(start = 8.dp))
        Text("yt2mp", style = Type.button, color = palette.text)

        Box(Modifier.weight(1f))

        Icon(
            imageVector = if (dark) Icons.Default.LightMode else Icons.Default.DarkMode,
            contentDescription = "Switch theme",
            tint = palette.text2,
            modifier = Modifier
                .clip(Radius.micro)
                .clickableNoRipple(onToggleTheme)
                .padding(12.dp),
        )

        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "Settings",
            tint = palette.text2,
            modifier = Modifier
                .clip(Radius.micro)
                .clickableNoRipple(onOpenSettings)
                .padding(12.dp),
        )
    }
}
