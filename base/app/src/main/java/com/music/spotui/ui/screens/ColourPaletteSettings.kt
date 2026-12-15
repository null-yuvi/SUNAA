/*
 * Colour Palette in the Classic settings: a row in the Appearance tab that opens a page
 * with SUNAA's picker (ui/theme/ColourPalettePicker.kt). The Immersive look has its own
 * page (ui/immersive/pages/ImmersivePalettePage.kt); both write ColourPalettePref.
 */
package com.music.spotui.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myspoti.engine.R
import com.music.spotui.data.preferences.ColourPalettePref
import com.music.spotui.ui.components.colourPaletteValue
import com.music.spotui.ui.theme.AppAccent
import com.music.spotui.ui.theme.AppMuted
import com.music.spotui.ui.theme.AppText
import com.music.spotui.ui.theme.ColourPalettePicker

/** The row in the Appearance tab: the picked palette, one line. */
@Composable
internal fun ColourPaletteLink(onOpen: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.color_palette), color = AppText, fontSize = 16.sp)
            Text(stringResource(R.string.palette_detail), color = AppMuted, fontSize = 12.sp)
        }
        Text(colourPaletteValue(), color = AppAccent, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(start = 12.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = AppMuted)
    }
}

/** The page: SUNAA's preview card and palette carousel. */
@Composable
internal fun ColourPalettePage() {
    ColourPalettePicker()
}
