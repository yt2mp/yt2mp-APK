package com.albis.yt2mp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.model.Playlist
import com.albis.yt2mp.model.Progress
import com.albis.yt2mp.model.formatDuration
import com.albis.yt2mp.ui.theme.LocalAccent
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.Type

/**
 * A playlist as a checklist: everything ticked to begin with, and one press
 * downloads the ticked ones as audio or as video.
 */
@Composable
fun PlaylistCard(
    playlist: Playlist,
    picked: Set<String>,
    progressFor: (String) -> Progress,
    onToggle: (String) -> Unit,
    onAll: (Boolean) -> Unit,
    onDownload: (audio: Boolean) -> Unit,
    onStop: (String) -> Unit,
    onRetry: (String) -> Unit,
    /** Spotify lists are songs only, so they get no video button. */
    withVideo: Boolean = true,
) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current
    val allPicked = picked.size == playlist.entries.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.card)
            .background(palette.surface)
            .border(1.dp, palette.border, Radius.card)
            .padding(top = 16.dp, bottom = 10.dp),
    ) {
        Column(Modifier.padding(horizontal = 18.dp)) {
            Text(
                text = playlist.title,
                style = Type.cardTitle,
                color = palette.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOf(playlist.uploader, "${playlist.entries.size} videos")
                    .filter { it.isNotBlank() }.joinToString(" · "),
                style = Type.sub,
                color = palette.text3,
                modifier = Modifier.padding(top = 3.dp),
            )

            Row(
                modifier = Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val enabled = picked.isNotEmpty()
                ActionPill("Audio · ${picked.size}", enabled) { onDownload(true) }
                if (withVideo) {
                    ActionPill("Video · ${picked.size}", enabled, filled = false) { onDownload(false) }
                }
                Box(Modifier.weight(1f))
                Text(
                    text = if (allPicked) "None" else "All",
                    style = Type.sub,
                    color = accent.color,
                    modifier = Modifier
                        .clip(Radius.micro)
                        .clickableNoRipple { onAll(!allPicked) }
                        .padding(8.dp),
                )
            }
        }

        Box(Modifier.padding(top = 8.dp))

        playlist.entries.forEachIndexed { index, entry ->
            if (index > 0) HorizontalDivider(color = palette.border)
            val progress = progressFor(entry.id)
            val busy = progress !is Progress.Idle

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (busy) Modifier else Modifier.clickable { onToggle(entry.id) })
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(Radius.badge)
                        .background(if (entry.id in picked) accent.color else palette.surface3)
                        .border(1.dp, palette.borderStrong, Radius.badge),
                    contentAlignment = Alignment.Center,
                ) {
                    if (entry.id in picked) Text("✓", style = Type.sub, color = accent.on)
                }

                Column(Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = Type.label,
                        color = palette.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (busy) {
                        InlineProgress(
                            progress = progress,
                            onStop = { onStop(entry.id) },
                            onRetry = { onRetry(entry.id) },
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    } else {
                        entry.durationSeconds?.let {
                            Text(formatDuration(it), style = Type.monoSmall, color = palette.text3)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPill(label: String, enabled: Boolean, filled: Boolean = true, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current

    Text(
        text = label,
        style = Type.button,
        color = when {
            !enabled -> palette.text3
            filled -> accent.on
            else -> palette.text
        },
        modifier = Modifier
            .clip(Radius.control)
            .background(if (enabled && filled) accent.color else palette.surface2)
            .border(1.dp, if (filled && enabled) accent.color else palette.borderStrong, Radius.control)
            .then(if (enabled) Modifier.clickableNoRipple(onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}
