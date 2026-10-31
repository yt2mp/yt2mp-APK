package com.albis.yt2mp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.Media
import com.albis.yt2mp.model.Progress
import com.albis.yt2mp.model.VideoCodec
import com.albis.yt2mp.model.formatDuration
import com.albis.yt2mp.ui.theme.LocalAccent
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.Type

@Composable
fun ResultCard(
    media: Media,
    codec: VideoCodec,
    onCodecChange: (VideoCodec) -> Unit,
    progressFor: (Format) -> Progress,
    onDownload: (Format) -> Unit,
    onStop: (Format) -> Unit,
    onRetry: (Format) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.card)
            .background(palette.surface)
            .border(1.dp, palette.border, Radius.card),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
        ) {
            AsyncImage(
                model = media.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Text(
                text = media.source.label,
                style = Type.overline.copy(letterSpacing = Type.tab.letterSpacing),
                color = Color.White,
                modifier = Modifier
                    .padding(10.dp)
                    .clip(Radius.badge)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }

        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp)) {
            Text(
                text = media.title,
                style = Type.cardTitle,
                color = palette.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(Modifier.height(3.dp))
            Text(
                text = "${media.uploader} · ${formatDuration(media.durationSeconds)}",
                style = Type.sub,
                color = palette.text3,
            )

            SectionLabel("Audio")
            media.audio.forEachIndexed { index, format ->
                if (index == 0) {
                    AudioButton(
                        format = format,
                        progress = progressFor(format),
                        onClick = { onDownload(format) },
                        onStop = { onStop(format) },
                        onRetry = { onRetry(format) },
                    )
                } else {
                    HorizontalDivider(color = palette.border)
                    FormatRow(
                        format = format,
                        progress = progressFor(format),
                        onClick = { onDownload(format) },
                        onStop = { onStop(format) },
                        onRetry = { onRetry(format) },
                    )
                }
            }

            if (media.video.isNotEmpty()) {
                SectionLabel("Video")
                val hasChoice = media.video.any { it.h264Bytes != null && it.av1Bytes != null }
                if (hasChoice) CodecSwitch(codec, onCodecChange)
                media.video.forEachIndexed { index, row ->
                    if (index > 0) HorizontalDivider(color = palette.border)
                    // The size on the row is the size of the file this codec
                    // gives; a height with no H.264 comes as AV1 and says so.
                    val av1 = hasChoice && row.av1Bytes != null &&
                        (codec == VideoCodec.Av1 || row.h264Bytes == null)
                    val format = if (av1) row.copy(bytes = row.av1Bytes, note = "AV1") else row
                    FormatRow(
                        format = format,
                        progress = progressFor(format),
                        onClick = { onDownload(format) },
                        onStop = { onStop(format) },
                        onRetry = { onRetry(format) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CodecSwitch(codec: VideoCodec, onChange: (VideoCodec) -> Unit) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current
    Column(Modifier.padding(bottom = 6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VideoCodec.entries.forEach { option ->
                val on = option == codec
                Text(
                    text = option.label,
                    style = Type.sub,
                    color = if (on) accent.on else palette.text2,
                    modifier = Modifier
                        .clip(Radius.control)
                        .background(if (on) accent.color else palette.border)
                        .clickableNoRipple { onChange(option) }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
        Text(
            text = if (codec == VideoCodec.H264) {
                "H.264 plays on every phone. Higher resolutions only come as AV1."
            } else {
                "AV1 is smaller, but older phones may stutter on it."
            },
            style = Type.sub,
            color = palette.text3,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Text(
        text = text.uppercase(),
        style = Type.overline,
        color = palette.text3,
        modifier = modifier.padding(top = 16.dp, bottom = 6.dp),
    )
}
