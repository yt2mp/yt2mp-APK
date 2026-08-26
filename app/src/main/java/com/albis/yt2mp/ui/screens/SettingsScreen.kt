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
    aiEndpoint: String,
    downloaderVersion: String?,
    updating: Boolean,
    updateMessage: String?,
    onThemeChange: (ThemePref) -> Unit,
    onDefaultAudioChange: (String) -> Unit,
    onAiEndpointChange: (String) -> Unit,
    onCheckForUpdate: () -> Unit,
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
                    text = "Everything is saved to your Downloads folder, in a " +
                        "folder called yt2mp. Your music player and gallery " +
                        "will find them there.",
                    style = Type.sub,
                    color = palette.text3,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }

            HorizontalDivider(color = palette.border)

            SectionLabel("Updates")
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
                    text = "The address of the search service. Leave it empty " +
                        "and the AI tab stays switched off.",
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
