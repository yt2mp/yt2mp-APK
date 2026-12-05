package com.albis.yt2mp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.model.Source
import com.albis.yt2mp.model.isDegraded
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Type
import com.albis.yt2mp.ui.theme.accentFor

/**
 * Colour marks the active tab, but never alone — it is also bolder and
 * underlined, so the state survives a colourblind reading.
 */
@Composable
fun SourceTabs(
    selected: Source,
    dark: Boolean,
    onSelect: (Source) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.chrome)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Source.entries.forEach { source ->
            val active = source == selected
            val accent = accentFor(source, dark)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                    .clickable { onSelect(source) }
                    .padding(horizontal = 14.dp)
                    .padding(top = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SourceLogo(source, dark, size = 18.dp)
                    Text(
                        text = source.label,
                        style = Type.tab,
                        color = if (active) accent.color else palette.text3,
                    )
                    if (source.isDegraded) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.warn),
                        )
                    }
                }

                Box(Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .width(if (active) 28.dp else 0.dp)
                        .height(2.dp)
                        .background(accent.color),
                )
            }
        }
    }
}
