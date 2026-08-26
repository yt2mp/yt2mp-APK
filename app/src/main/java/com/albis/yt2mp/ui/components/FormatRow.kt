package com.albis.yt2mp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.Progress
import com.albis.yt2mp.model.formatBytes
import com.albis.yt2mp.ui.theme.LocalAccent
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.Type

/**
 * A file listing, not a row of buttons: label left, exact size right in
 * tabular figures, so sizes form a column you can compare down.
 */
@Composable
fun FormatRow(
    format: Format,
    progress: Progress,
    onClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val busy = progress !is Progress.Idle

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.control)
            .then(if (busy) Modifier else Modifier.clickable(onClick = onClick))
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = format.label,
            style = Type.label,
            color = palette.text,
            modifier = Modifier.width(72.dp),
        )

        if (busy) {
            InlineProgress(
                progress = progress,
                onPause = onPause,
                onResume = onResume,
                onStop = onStop,
                modifier = Modifier.weight(1f),
            )
        } else {
            // The note takes the slack so every size lands on the same right
            // edge — that column is meant to be compared down.
            Text(
                text = format.note.orEmpty(),
                style = Type.sub,
                color = palette.text3,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatBytes(format.bytes),
                style = Type.mono,
                color = palette.text3,
            )
        }
    }
}

/**
 * The one filled control on the screen. Narrow, sized to its content — it is
 * the thing to press, while the video rows below are a list to scan.
 */
@Composable
fun AudioButton(
    format: Format,
    progress: Progress,
    onClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccent.current
    val palette = LocalPalette.current
    val busy = progress !is Progress.Idle

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(Radius.control)
                .background(accent.color)
                .then(if (busy) Modifier else Modifier.clickableNoRipple(onClick))
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(format.label, style = Type.button, color = accent.on)
            Text(
                text = formatBytes(format.bytes),
                style = Type.mono,
                color = accent.on.copy(alpha = 0.75f),
            )
        }

        if (busy) {
            InlineProgress(
                progress = progress,
                onPause = onPause,
                onResume = onResume,
                onStop = onStop,
                modifier = Modifier.weight(1f),
            )
        } else {
            format.note?.let {
                Text(it, style = Type.sub, color = palette.text3)
            }
        }
    }
}

@Composable
private fun InlineProgress(
    progress: Progress,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current

    val fraction = when (progress) {
        is Progress.Running -> progress.fraction
        is Progress.Paused -> progress.fraction
        is Progress.Done -> 1f
        else -> 0f
    }
    val animated by animateFloatAsState(fraction, label = "progress")

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (progress !is Progress.Stopped && progress !is Progress.Failed) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(Radius.bar)
                    .background(palette.surface3),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animated)
                        .height(4.dp)
                        .clip(Radius.bar)
                        .background(
                            when (progress) {
                                is Progress.Done -> palette.ok
                                // A paused transfer is held, not killed, so the
                                // bar keeps its width but drains of colour.
                                is Progress.Paused -> palette.text3
                                else -> accent.color
                            }
                        ),
                )
            }
        } else {
            Box(Modifier.weight(1f))
        }

        Text(
            text = statusText(progress),
            style = if (progress is Progress.Failed) Type.sub else Type.monoSmall,
            color = when (progress) {
                is Progress.Failed -> palette.danger
                is Progress.Done -> palette.ok
                else -> palette.text2
            },
        )

        when (progress) {
            is Progress.Running -> {
                MicroButton("Pause", onPause)
                MicroButton("Stop", onStop, danger = true)
            }
            is Progress.Paused -> MicroButton("Resume", onResume)
            is Progress.Stopped, is Progress.Failed -> MicroButton("Retry", onResume)
            else -> Unit
        }
    }
}

private fun statusText(progress: Progress): String = when (progress) {
    is Progress.Running -> "${(progress.fraction * 100).toInt()}%"
    is Progress.Paused -> "Paused"
    is Progress.Done -> "Saved"
    is Progress.Stopped -> "Stopped"
    is Progress.Failed -> progress.message
    Progress.Idle -> ""
}

@Composable
private fun MicroButton(label: String, onClick: () -> Unit, danger: Boolean = false) {
    val palette = LocalPalette.current
    Text(
        text = label,
        style = Type.sub,
        color = if (danger) palette.danger else palette.text2,
        modifier = Modifier
            .clip(Radius.micro)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
