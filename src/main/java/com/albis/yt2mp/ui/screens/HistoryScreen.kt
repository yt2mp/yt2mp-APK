package com.albis.yt2mp.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.albis.yt2mp.data.HistoryEntry
import com.albis.yt2mp.ui.components.EmptyHistory
import com.albis.yt2mp.ui.components.SectionLabel
import com.albis.yt2mp.ui.components.clickableNoRipple
import com.albis.yt2mp.ui.theme.LocalAccent
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.Type

/** Everything downloaded, newest first. A tap on "Again" fetches it anew. */
@Composable
fun HistoryScreen(
    entries: List<HistoryEntry>,
    onAgain: (HistoryEntry) -> Unit,
    onRemove: (HistoryEntry) -> Unit,
    onClear: () -> Unit,
) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current

    if (entries.isEmpty()) {
        EmptyHistory()
        return
    }

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionLabel("${entries.size} downloads")
            Text(
                text = "Clear all",
                style = Type.sub,
                color = palette.text3,
                modifier = Modifier
                    .clip(Radius.micro)
                    .clickableNoRipple(onClear)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Radius.card)
                .background(palette.surface)
                .border(1.dp, palette.border, Radius.card),
        ) {
            entries.forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider(color = palette.border)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = Type.label,
                            color = palette.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${entry.label} · " + DateUtils.getRelativeTimeSpanString(
                                entry.at, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
                            ),
                            style = Type.sub,
                            color = palette.text3,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Text(
                        text = "Again",
                        style = Type.button,
                        color = accent.on,
                        modifier = Modifier
                            .clip(Radius.control)
                            .background(accent.color)
                            .clickableNoRipple { onAgain(entry) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                    Text(
                        text = "✕",
                        style = Type.sub,
                        color = palette.text3,
                        modifier = Modifier
                            .clip(Radius.micro)
                            .clickableNoRipple { onRemove(entry) }
                            .padding(6.dp),
                    )
                }
            }
        }
    }
}
