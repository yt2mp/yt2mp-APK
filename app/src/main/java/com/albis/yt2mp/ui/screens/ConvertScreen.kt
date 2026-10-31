package com.albis.yt2mp.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.download.Converter
import com.albis.yt2mp.model.Progress
import com.albis.yt2mp.ui.components.InlineProgress
import com.albis.yt2mp.ui.components.PrimaryButton
import com.albis.yt2mp.ui.components.SectionLabel
import com.albis.yt2mp.ui.components.clickableNoRipple
import com.albis.yt2mp.ui.theme.LocalAccent
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.Type

/**
 * The converter: pick files from the phone, pick the format they should
 * become, press Convert. Everything runs on the phone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConvertScreen(
    files: List<ConvertItem>,
    target: String?,
    onPicked: (List<Uri>) -> Unit,
    onTarget: (String) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    onStart: () -> Unit,
    onStop: (Int) -> Unit,
) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { onPicked(it) }

    val chosen = target?.let(Converter::target)
    val kinds = files.map { it.file.kind }.toSet()

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PrimaryButton(
            label = if (files.isEmpty()) "Choose files" else "Add more files",
            loading = false,
            enabled = true,
            onClick = { picker.launch(arrayOf("video/*", "audio/*", "image/*")) },
            modifier = Modifier.fillMaxWidth(),
        )

        if (files.isEmpty()) {
            Text(
                text = "Pick a video, a song or a picture from your phone and turn it into " +
                    "another format. Nothing leaves the phone.",
                style = Type.sub,
                color = palette.text3,
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Radius.card)
                .background(palette.surface)
                .border(1.dp, palette.border, Radius.card),
        ) {
            files.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(color = palette.border)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = item.file.name,
                            style = Type.label,
                            color = palette.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.progress is Progress.Idle) {
                            Text(
                                text = item.file.kind.name.lowercase(),
                                style = Type.sub,
                                color = palette.text3,
                            )
                        } else {
                            InlineProgress(
                                progress = item.progress,
                                onStop = { onStop(item.id) },
                                onRetry = onStart,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    Text(
                        text = "✕",
                        style = Type.sub,
                        color = palette.text3,
                        modifier = Modifier
                            .clip(Radius.micro)
                            .clickableNoRipple { onRemove(item.id) }
                            .padding(6.dp),
                    )
                }
            }
        }

        Converter.Group.entries
            // The group matching what was picked comes first.
            .sortedBy { g -> if (kinds.any { groupMatches(g, it) }) 0 else 1 }
            .forEach { group ->
                val formats = Converter.TARGETS.filter { t ->
                    t.group == group && files.all { Converter.accepts(t, it.file.kind) }
                }
                if (formats.isEmpty()) return@forEach
                Column {
                    SectionLabel(group.title)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        formats.forEach { t ->
                            val on = t.id == target
                            Text(
                                text = t.label,
                                style = Type.button,
                                color = if (on) accent.on else palette.text,
                                modifier = Modifier
                                    .clip(Radius.control)
                                    .background(if (on) accent.color else palette.surface2)
                                    .border(1.dp, if (on) accent.color else palette.borderStrong, Radius.control)
                                    .clickableNoRipple { onTarget(t.id) }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }

        chosen?.let {
            Text(
                text = Converter.hintFor(it, kinds.singleOrNull()),
                style = Type.sub,
                color = palette.text3,
            )
        }

        val running = files.any { it.progress is Progress.Running }
        PrimaryButton(
            label = if (chosen != null) "Convert to ${chosen.label}" else "Convert",
            loading = running,
            enabled = chosen != null && !running,
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = "Clear list",
            style = Type.sub,
            color = palette.text3,
            modifier = Modifier
                .clip(Radius.micro)
                .clickableNoRipple(onClear)
                .padding(6.dp),
        )
    }
}

private fun groupMatches(group: Converter.Group, kind: Converter.Kind) = when (kind) {
    Converter.Kind.Video -> group == Converter.Group.Video
    Converter.Kind.Audio -> group == Converter.Group.Audio
    Converter.Kind.Image -> group == Converter.Group.Image
}
