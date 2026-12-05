package com.albis.yt2mp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Type

/**
 * An empty screen is an invitation to act, not a mood — so this says what will
 * appear here and what to do with it.
 */
@Composable
fun EmptyHistory(modifier: Modifier = Modifier) {
    val palette = LocalPalette.current

    Column(modifier = modifier.fillMaxWidth()) {
        SectionLabel("History")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        color = palette.border,
                        cornerRadius = CornerRadius(11.dp.toPx()),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                            ),
                        ),
                    )
                }
                .padding(vertical = 26.dp, horizontal = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Your downloads show up here.",
                style = Type.sub,
                color = palette.text3,
            )
        }
    }
}
