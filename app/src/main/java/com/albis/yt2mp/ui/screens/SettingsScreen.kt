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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.data.SaveLocation
import com.albis.yt2mp.download.FormatOptions
import com.albis.yt2mp.ui.components.SectionLabel
import com.albis.yt2mp.ui.components.SegmentedChoice
import com.albis.yt2mp.ui.components.SettingRow
import com.albis.yt2mp.ui.components.SmallButton
import com.albis.yt2mp.ui.components.TextSetting
import com.albis.yt2mp.ui.components.clickableNoRipple
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.ThemePref
import com.albis.yt2mp.ui.theme.Type

@Composable
fun SettingsScreen(
    theme: ThemePref,
    defaultAudio: String,
    saveLocation: String,
    aiEndpoint: String,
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
    onSaveLocationChange: (String) -> Unit,
    onAiEndpointChange: (String) -> Unit,
    onCheckForUpdate: () -> Unit,
    onCheckForAppUpdate: () -> Unit,
    onInstallAppUpdate: () -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalPalette.current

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
                    .clickableNoRipple(onBack)
                    .padding(6.dp),
            )
            Text("Settings", style = Type.button, color = palette.text2)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 40.dp),
        ) {
            SectionLabel("Appearance")
            SettingRow(
                name = "Theme",
                hint = "Follow the phone, or pick one.",
            ) {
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
                            }
                        )
                    },
                )
            }

            HorizontalDivider(color = palette.border)

            SectionLabel("Downloads")
            SettingRow(
                name = "Audio format",
                hint = "M4A saves straight away. MP3 has to be converted " +
                    "first, which takes longer and warms up the phone.",
            ) {
                SegmentedChoice(
                    options = listOf("M4A", "MP3"),
                    selectedIndex = if (defaultAudio == FormatOptions.MP3) 1 else 0,
                    onSelect = {
                        onDefaultAudioChange(
                            if (it == 1) FormatOptions.MP3 else FormatOptions.M4A
                        )
                    },
                )
            }

            HorizontalDivider(color = palette.border)

            Column(Modifier.padding(vertical = 4.dp)) {
                SectionLabel("Where files go")
                Text(
                    text = when (saveLocation) {
                        SaveLocation.FILES_ONLY ->
                            "Saved to your Downloads folder. You'll find them in " +
                                "the Files app."
                        else ->
                            "Songs are saved to your Music folder so music apps " +
                                "list them, and to Downloads so the Files app has " +
                                "them too. Videos always go to Downloads."
                    },
                    style = Type.sub,
                    color = palette.text3,
                    modifier = Modifier.padding(bottom = 10.dp),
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
                            }
                        )
                    },
                )
            }

            HorizontalDivider(color = palette.border)

            SectionLabel("Updates")
            SettingRow(
                name = "yt2mp",
                hint = buildString {
                    append("Version ").append(appVersion).append(".")
                    when {
                        appUpdateProgress != null ->
                            append("  Downloading ")
                                .append((appUpdateProgress * 100).toInt())
                                .append("%.")
                        appUpdateVersion != null ->
                            append("  Version ").append(appUpdateVersion).append(" is available.")
                        appUpdateMessage != null -> append("  ").append(appUpdateMessage)
                        else -> append("  The app itself.")
                    }
                },
            ) {
                // Two steps on purpose, like the desktop build: looking is
                // separate from installing, so nothing large downloads until
                // the user has agreed to it.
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
                    append("The part that fetches videos. Update it if a site ")
                    append("stops working.")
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

            HorizontalDivider(color = palette.border)

            SectionLabel("AI search")
            Column(Modifier.padding(vertical = 4.dp)) {
                Text(
                    text = "The search service the AI tab asks (5 free searches a " +
                        "day). Leave it empty and the AI tab stays switched off.",
                    style = Type.sub,
                    color = palette.text3,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                TextSetting(
                    value = aiEndpoint,
                    placeholder = "https://…",
                    onValueChange = onAiEndpointChange,
                )
            }

            HorizontalDivider(color = palette.border, modifier = Modifier.padding(top = 14.dp))

            SectionLabel("About")
            Text(
                text = "yt2mp is free and open source, licensed under the " +
                    "GPL-3.0-or-later. No account, no ads, nothing is uploaded " +
                    "anywhere — everything happens on this phone.",
                style = Type.sub,
                color = palette.text3,
                modifier = Modifier.padding(bottom = 14.dp),
            )

            Box(Modifier.padding(bottom = 8.dp))
        }
    }
}
