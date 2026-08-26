package com.albis.yt2mp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.Type

@Composable
fun WarnNotice(text: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Text(
        text = text,
        style = Type.sub,
        color = palette.warn,
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.control)
            .background(palette.warnBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

@Composable
fun InfoNotice(text: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Text(
        text = text,
        style = Type.sub,
        color = palette.text2,
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.control)
            .background(palette.surface2)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

@Composable
fun ErrorNotice(text: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Text(
        text = text,
        style = Type.body,
        color = palette.danger,
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.control)
            .background(palette.danger.copy(alpha = 0.08f))
            .padding(horizontal = 13.dp, vertical = 10.dp),
    )
}
