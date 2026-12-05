package com.albis.yt2mp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.data.SaveLocation
import com.albis.yt2mp.download.FormatOptions
import com.albis.yt2mp.model.VideoCodec
import com.albis.yt2mp.ui.components.SegmentedChoice
import com.albis.yt2mp.ui.components.SettingRow
import com.albis.yt2mp.ui.components.SmallButton
import com.albis.yt2mp.ui.components.TextSetting
import com.albis.yt2mp.ui.components.Toggle
import com.albis.yt2mp.ui.components.clickableNoRipple
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.ThemePref
import com.albis.yt2mp.ui.theme.Type

private enum class Page(val title: String, val hint: String) {
    Appearance("Appearance", "Light, dark or follow the phone"),
    Downloads("Downloads", "Audio format, video codec, where files go"),
    History("History", "Keep the list, or clear it"),
    Ai("AI", "Daily searches, your own Groq key"),
    Updates("Updates", "The app and the downloader"),
    About("About", "Licence and privacy"),
}

/**
 * Settings as pages, the way the desktop app lays them out: a short list of
 * categories first, and one category at a time behind it, so no screen is a
 * long scroll of unrelated switches.
 */
@Composable
fun SettingsScreen(
    theme: ThemePref,
    defaultAudio: String,
    videoCodec: VideoCodec,
    saveLocation: String,
    keepHistory: Boolean,
    historyCount: Int,
    checkOnStart: Boolean,
    groqKey: String,
    aiLeft: Int,
    aiPerDay: Int,
    downloaderVersion: String?,
    updating: Boolean,
    updateMessage: String?,
    appVersion: String,
    appUpdateVersion: String?,
    appUpdateBusy: Boolean,
    appUpdateMessage: String?,
    appUpdateProgress: Float?,
    onThemeChange: (ThemePref) -> Unit,
    onDefaultAudioChange: (String) -> Unit,
    onVideoCodecChange: (VideoCodec) -> Unit,
    onSaveLocationChange: (String) -> Unit,
    onKeepHistoryChange: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onCheckOnStartChange: (Boolean) -> Unit,
    onGroqKeyChange: (String) -> Unit,
    onCheckForUpdate: () -> Unit,
    onCheckForAppUpdate: () -> Unit,
    onInstallAppUpdate: () -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalPalette.current
    var pageName by rememberSaveable { mutableStateOf<String?>(null) }
    val page = pageName?.let { name -> Page.entries.firstOrNull { it.name == name } }

    BackHandler(enabled = page != null) { pageName = null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .systemBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.chrome)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = palette.text2,
                modifier = Modifier
                    .clip(Radius.micro)
                    .clickableNoRipple { if (page != null) pageName = null else onBack() }
                    .padding(6.dp),
            )
            Text(page?.title ?: "Settings", style = Type.button, color = palette.text2)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 18.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (page == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Radius.card)
                        .background(palette.surface)
                        .border(1.dp, palette.border, Radius.card),
                ) {
                    Page.entries.forEachIndexed { index, entry ->
                        if (index > 0) HorizontalDivider(color = palette.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { pageName = entry.name }
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.title, style = Type.label, color = palette.text)
                                Text(entry.hint, style = Type.sub, color = palette.text3)
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.text3,
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Radius.card)
                        .background(palette.surface)
                        .border(1.dp, palette.border, Radius.card)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    when (page) {
                        Page.Appearance -> AppearancePage(theme, onThemeChange)
                        Page.Downloads -> DownloadsPage(
                            defaultAudio, videoCodec, saveLocation,
                            onDefaultAudioChange, onVideoCodecChange, onSaveLocationChange,
                        )
                        Page.History -> HistoryPage(
                            keepHistory, historyCount, onKeepHistoryChange, onClearHistory,
                        )
                        Page.Ai -> AiPage(groqKey, aiLeft, aiPerDay, onGroqKeyChange)
                        Page.Updates -> UpdatesPage(
                            checkOnStart, downloaderVersion, updating, updateMessage,
                            appVersion, appUpdateVersion, appUpdateBusy, appUpdateMessage,
                            appUpdateProgress, onCheckOnStartChange, onCheckForUpdate,
                            onCheckForAppUpdate, onInstallAppUpdate,
                        )
                        Page.About -> AboutPage(appVersion)
                        null -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearancePage(theme: ThemePref, onThemeChange: (ThemePref) -> Unit) {
    SettingRow(name = "Theme", hint = "Follow the phone, or pick one.") {
        SegmentedChoice(
            options = listOf("Auto", "Light", "Dark"),
            selectedIndex = when (theme) {
                ThemePref.System -> 0
                ThemePref.Light -> 1
                ThemePref.Dark -> 2
            },
            onSelect = {
                onThemeChange(
                    when (it) {
                        0 -> ThemePref.System
                        1 -> ThemePref.Light
                        else -> ThemePref.Dark
                    },
                )
            },
        )
    }
}

@Composable
private fun DownloadsPage(
    defaultAudio: String,
    videoCodec: VideoCodec,
    saveLocation: String,
    onDefaultAudioChange: (String) -> Unit,
    onVideoCodecChange: (VideoCodec) -> Unit,
    onSaveLocationChange: (String) -> Unit,
) {
    val palette = LocalPalette.current

    SettingRow(
        name = "Audio format",
        hint = "M4A saves straight away. MP3 has to be converted first, " +
            "which takes longer and warms up the phone.",
    ) {
        SegmentedChoice(
            options = listOf("M4A", "MP3"),
            selectedIndex = if (defaultAudio == FormatOptions.MP3) 1 else 0,
            onSelect = {
                onDefaultAudioChange(if (it == 1) FormatOptions.MP3 else FormatOptions.M4A)
            },
        )
    }

    HorizontalDivider(color = palette.border)

    SettingRow(
        name = "Video codec",
        hint = "H.264 plays on every phone. AV1 is smaller, but older phones " +
            "may stutter on it. Playlists always use H.264.",
    ) {
        SegmentedChoice(
            options = VideoCodec.entries.map { it.label },
            selectedIndex = VideoCodec.entries.indexOf(videoCodec),
            onSelect = { onVideoCodecChange(VideoCodec.entries[it]) },
        )
    }

    HorizontalDivider(color = palette.border)

    Column(Modifier.padding(vertical = 14.dp)) {
        Text("Where files go", style = Type.label, color = palette.text)
        Text(
            text = when (saveLocation) {
                SaveLocation.FILES_ONLY ->
                    "Saved to your Downloads folder. You'll find them in the Files app."
                SaveLocation.PLAYERS_MUSIC_FILES ->
                    "Like Music, plus a plain copy in a Music/yt2mp folder for players " +
                        "that browse folders directly."
                else ->
                    "Songs are saved to your Music folder so music apps list them, and " +
                        "to Downloads so the Files app has them too. Videos always go to Downloads."
            },
            style = Type.sub,
            color = palette.text3,
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
        )
        SegmentedChoice(
            options = listOf("Files", "Music", "Players"),
            selectedIndex = when (saveLocation) {
                SaveLocation.FILES_ONLY -> 0
                SaveLocation.PLAYERS_MUSIC_FILES -> 2
                else -> 1
            },
            onSelect = {
                onSaveLocationChange(
                    when (it) {
                        0 -> SaveLocation.FILES_ONLY
                        2 -> SaveLocation.PLAYERS_MUSIC_FILES
                        else -> SaveLocation.MUSIC_AND_FILES
                    },
                )
            },
        )
    }
}

@Composable
private fun HistoryPage(
    keepHistory: Boolean,
    historyCount: Int,
    onKeepHistoryChange: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
) {
    val palette = LocalPalette.current

    SettingRow(
        name = "Keep a history",
        hint = "Lists what you downloaded in the History tab, so one tap fetches it again. " +
            "It stays on this phone.",
    ) {
        Toggle(keepHistory, onKeepHistoryChange)
    }

    HorizontalDivider(color = palette.border)

    SettingRow(
        name = "Clear history",
        hint = if (historyCount == 0) "Nothing to clear." else "$historyCount downloads in the list. The files stay where they are.",
    ) {
        SmallButton("Clear", enabled = historyCount > 0, onClick = onClearHistory)
    }
}

@Composable
private fun AiPage(
    groqKey: String,
    aiLeft: Int,
    aiPerDay: Int,
    onGroqKeyChange: (String) -> Unit,
) {
    val palette = LocalPalette.current

    SettingRow(
        name = "AI search today",
        hint = if (groqKey.isNotBlank()) {
            "No limit: your own key is in use."
        } else {
            "$aiLeft of $aiPerDay free searches left in the last 24 hours. " +
                "Past that, paste a link, or add your own key below."
        },
    ) {}

    HorizontalDivider(color = palette.border)

    Column(Modifier.padding(vertical = 14.dp)) {
        Text("Your own Groq key", style = Type.label, color = palette.text)
        Text(
            text = "Optional. A free key from console.groq.com removes the daily limit, " +
                "and your searches go straight to Groq instead of through yt2mp's server.",
            style = Type.sub,
            color = palette.text3,
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
        )
        TextSetting(
            value = groqKey,
            placeholder = "gsk_…",
            onValueChange = onGroqKeyChange,
        )
    }
}

@Composable
private fun UpdatesPage(
    checkOnStart: Boolean,
    downloaderVersion: String?,
    updating: Boolean,
    updateMessage: String?,
    appVersion: String,
    appUpdateVersion: String?,
    appUpdateBusy: Boolean,
    appUpdateMessage: String?,
    appUpdateProgress: Float?,
    onCheckOnStartChange: (Boolean) -> Unit,
    onCheckForUpdate: () -> Unit,
    onCheckForAppUpdate: () -> Unit,
    onInstallAppUpdate: () -> Unit,
) {
    val palette = LocalPalette.current

    SettingRow(
        name = "Check when yt2mp starts",
        hint = "Looks for a newer version on GitHub. Nothing installs until you press Update.",
    ) {
        Toggle(checkOnStart, onCheckOnStartChange)
    }

    HorizontalDivider(color = palette.border)

    SettingRow(
        name = "yt2mp",
        hint = buildString {
            append("Version ").append(appVersion).append(".")
            when {
                appUpdateProgress != null ->
                    append("  Downloading ").append((appUpdateProgress * 100).toInt()).append("%.")
                appUpdateVersion != null ->
                    append("  Version ").append(appUpdateVersion).append(" is available.")
                appUpdateMessage != null -> append("  ").append(appUpdateMessage)
                else -> append("  The app itself.")
            }
        },
    ) {
        // Two steps on purpose: looking is separate from installing, so
        // nothing large downloads until the user has agreed to it.
        if (appUpdateVersion != null) {
            SmallButton(
                label = if (appUpdateBusy) "Working…" else "Update",
                enabled = !appUpdateBusy,
                onClick = onInstallAppUpdate,
            )
        } else {
            SmallButton(
                label = if (appUpdateBusy) "Checking…" else "Check",
                enabled = !appUpdateBusy,
                onClick = onCheckForAppUpdate,
            )
        }
    }

    HorizontalDivider(color = palette.border)

    SettingRow(
        name = "Downloader",
        hint = buildString {
            append("The part that fetches videos. Update it if a site stops working.")
            downloaderVersion?.let { append("  Version ").append(it).append(".") }
            updateMessage?.let { append("  ").append(it) }
        },
    ) {
        SmallButton(
            label = if (updating) "Checking…" else "Check",
            enabled = !updating,
            onClick = onCheckForUpdate,
        )
    }
}

@Composable
private fun AboutPage(appVersion: String) {
    val palette = LocalPalette.current

    Column(Modifier.padding(vertical = 14.dp)) {
        Text("yt2mp $appVersion", style = Type.label, color = palette.text)
        Text(
            text = "Free and open source, licensed under the GPL-3.0-or-later. No account, " +
                "no ads, no tracking. Downloads, history and settings stay on this phone.",
            style = Type.sub,
            color = palette.text3,
            modifier = Modifier.padding(top = 4.dp),
        )
    }

    HorizontalDivider(color = palette.border)

    Column(Modifier.padding(vertical = 14.dp)) {
        Text("What leaves the phone", style = Type.label, color = palette.text)
        Text(
            text = "The link you paste goes to the site it belongs to. AI search sends the " +
                "words you typed to yt2mp's server, which passes them to Groq and keeps no " +
                "copy (with your own key they go straight to Groq). The update check asks " +
                "GitHub whether a newer version exists. Nothing else.",
            style = Type.sub,
            color = palette.text3,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
