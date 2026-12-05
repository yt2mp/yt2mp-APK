package com.albis.yt2mp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.albis.yt2mp.ui.theme.LocalAccent
import com.albis.yt2mp.ui.theme.LocalPalette
import com.albis.yt2mp.ui.theme.Radius
import com.albis.yt2mp.ui.theme.Type

/**
 * The first thing on screen. No heading above it — someone opening the app
 * should see where the link goes, not a title telling them where they are.
 */
@Composable
fun UrlEntry(
    value: String,
    placeholder: String,
    submitLabel: String,
    loading: Boolean,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val accent = LocalAccent.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Radius.control)
                .background(palette.surface)
                .border(1.dp, palette.borderStrong, Radius.control)
                .padding(start = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
            if (value.isEmpty()) {
                Text(placeholder, style = Type.body, color = palette.text3)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = Type.body.copy(color = palette.text),
                cursorBrush = SolidColor(accent.color),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
          }
          // One tap instead of long-press, select, paste.
          Text(
              text = if (value.isEmpty()) "Paste" else "Clear",
              style = Type.button,
              color = accent.color,
              modifier = Modifier
                  .clickableNoRipple {
                      if (value.isEmpty()) clipboard.getText()?.text?.trim()?.let(onValueChange)
                      else onValueChange("")
                  }
                  .padding(horizontal = 14.dp, vertical = 14.dp),
          )
        }

        PrimaryButton(
            label = submitLabel,
            loading = loading,
            enabled = enabled && value.isNotBlank() && !loading,
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun PrimaryButton(
    label: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccent.current
    val palette = LocalPalette.current
    val active = enabled || loading

    // An empty input is the normal opening state, not a fault, so the idle
    // button sits quiet on the surface ramp instead of a dimmed accent —
    // a washed-out red reads as broken.
    Box(
        modifier = modifier
            .clip(Radius.control)
            .background(if (active) accent.color else palette.surface2)
            .then(if (enabled) Modifier.clickableNoRipple(onClick) else Modifier)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = accent.on,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = Type.button,
                color = if (active) accent.on else palette.text3,
            )
        }
    }
}
