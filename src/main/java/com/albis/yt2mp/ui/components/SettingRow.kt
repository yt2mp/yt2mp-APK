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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.ui.theme.LocalAccent
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.Type

/**
 * One setting: name and a plain-language line saying what it does, with the
 * control on the right. The explanation is not optional — most people here
 * will not know what an audio container is.
 */
@Composable
fun SettingRow(
    name: String,
    hint: String,
    modifier: Modifier = Modifier,
    control: @Composable () -> Unit,
) {
    val palette = LocalPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = Type.label, color = palette.text)
            Text(hint, style = Type.sub, color = palette.text3)
        }
        control()
    }
}

/** A row of mutually exclusive choices, e.g. System / Light / Dark. */
@Composable
fun SegmentedChoice(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current

    Row(
        modifier = modifier
            .clip(Radius.control)
            .background(palette.surface2)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, option ->
            val active = index == selectedIndex
            Text(
                text = option,
                style = Type.sub,
                color = if (active) accent.on else palette.text2,
                modifier = Modifier
                    .clip(Radius.micro)
                    .background(if (active) accent.color else palette.surface2)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
fun TextSetting(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.control)
            .background(palette.surface)
            .border(1.dp, palette.borderStrong, Radius.control)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        if (value.isEmpty()) {
            Text(placeholder, style = Type.sub, color = palette.text3)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = Type.sub.copy(color = palette.text),
            cursorBrush = SolidColor(accent.color),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** An on/off switch, drawn in the tab's accent. */
@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current

    Box(
        modifier = modifier
            .clip(Radius.pill)
            .background(if (on) accent.color else palette.surface3)
            .clickable { onChange(!on) }
            .padding(3.dp),
    ) {
        Row {
            if (on) Box(Modifier.padding(horizontal = 11.dp))
            Box(
                Modifier
                    .clip(Radius.pill)
                    .background(if (on) accent.on else palette.text3)
                    .padding(9.dp),
            )
            if (!on) Box(Modifier.padding(horizontal = 11.dp))
        }
    }
}

/** An outlined action sitting at the end of a setting row. */
@Composable
fun SmallButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current

    Text(
        text = label,
        style = Type.sub,
        color = if (enabled) palette.text else palette.text3,
        modifier = modifier
            .clip(Radius.control)
            .border(1.dp, palette.borderStrong, Radius.control)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}
