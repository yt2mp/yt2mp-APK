package com.albis.yt2mp.ui.components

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
import com.albis.yt2mp.download.Scan
import com.albis.yt2mp.model.formatDuration
import com.albis.yt2mp.ui.theme.LocalAccent
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.Type

/** What a page held: each row says where it was found and opens in its own tab. */
@Composable
fun FoundList(items: List<Scan.Found>, onOpen: (Scan.Found) -> Unit) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current

    Column(Modifier.fillMaxWidth()) {
        SectionLabel("${items.size} found")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Radius.card)
                .background(palette.surface)
                .border(1.dp, palette.border, Radius.card),
        ) {
            items.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(color = palette.border)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = Type.label,
                            color = palette.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOf(
                                item.site,
                                item.uploader,
                                if (item.seconds > 0) formatDuration(item.seconds) else "",
                                if (item.embedded) "embedded player" else "linked",
                            ).filter { it.isNotBlank() }.joinToString(" · "),
                            style = Type.sub,
                            color = palette.text3,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Text(
                        text = "Open",
                        style = Type.button,
                        color = accent.on,
                        modifier = Modifier
                            .clip(Radius.control)
                            .background(accent.color)
                            .clickableNoRipple { onOpen(item) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
