package com.music.spotui.ui.immersive.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.myspoti.engine.R
import com.music.spotui.ui.theme.ColourPalettePicker

/**
 * Colour Palette in the Immersive settings: its own page in the Display category, in the same
 * grouped card as the others (the Classic look has its own, ui/screens/ColourPaletteSettings.kt).
 * SUNAA's picker, shared with Classic; both write ColourPalettePref.
 */
@Composable
internal fun PalettePage(back: () -> Unit) {
    ImmersivePage(title = stringResource(R.string.color_palette), onBack = back) {
        immersiveGroup("palette", footerRes = R.string.palette_detail) {
            row {
                ColourPalettePicker()
            }
        }
    }
}
