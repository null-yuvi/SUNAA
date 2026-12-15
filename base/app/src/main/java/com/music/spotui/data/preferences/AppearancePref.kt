package com.music.spotui.data.preferences

/*
 * Appearance choices on top of the look: the wallpaper's colours (Material You) for the Classic
 * look, and the font of both looks. Compose state, so every screen redraws when one changes.
 */

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

private const val PREF = "settings_prefs"

private fun prefs(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)

/**
 * "Dynamic colors (Material You)": the Classic look's accent taken from the wallpaper (Android 12
 * and later), in place of the accent chosen in the settings. Off by default. The Immersive look
 * keeps its own colours, taken from the playing cover.
 */
object DynamicColorPref {
    private const val KEY = "dynamic_color"

    /** The phone has wallpaper colours to give (Android 12 and later). */
    val available: Boolean get() = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    var on by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, false))
        private set

    /** On, and the phone can give the colours. */
    val active: Boolean get() = on && available

    fun set(c: Context, value: Boolean) {
        on = value
        cached = null
        prefs(c).edit().putBoolean(KEY, value).apply()
    }

    // The wallpaper's accent, read once per configuration (see [refresh]): it is asked at every draw.
    @Volatile private var cached: Color? = null

    /** The configuration changed (a new wallpaper recreates the activity): the accent is read again. */
    fun refresh() { cached = null }

    /**
     * The wallpaper's accent for the Classic look, or null (off, Immersive, before Android 12). The
     * same tone Material's dynamic dark scheme gives its primary colour (system_accent1_200).
     */
    fun accent(): Color? {
        if (!on || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S || LookPref.look != Look.CLASSIC) return null
        cached?.let { return it }
        return runCatching { Color(com.music.spotui.di.Graph.app.getColor(android.R.color.system_accent1_200)) }
            .getOrNull()?.also { cached = it }
    }
}

/**
 * "App font": Myspoti's own fonts (Manrope in the Classic look, Inter in the Immersive one, the
 * default) or the phone's system font. No font is bundled for it: the system one is the phone's.
 */
object AppFontPref {
    private const val KEY = "system_font"

    /** True: the phone's system font everywhere in the app. */
    var system by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, false))
        private set

    fun set(c: Context, value: Boolean) {
        system = value
        prefs(c).edit().putBoolean(KEY, value).apply()
    }
}

/**
 * "Download lyrics with songs": a downloaded song's lyrics are looked up and kept with it, so the
 * lyrics show without a connection. On by default.
 */
object LyricsOfflinePref {
    private const val KEY = "download_lyrics"

    var on by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, true))
        private set

    fun set(c: Context, value: Boolean) {
        on = value
        prefs(c).edit().putBoolean(KEY, value).apply()
    }
}

/**
 * "Colour Palette" (from SUNAA): the picked palette's id, or null for the app default.
 * Both looks read it: Classic builds its Material scheme from it (see PaletteScheme.kt),
 * Immersive takes its accent from it. Compose state, so both redraw at once.
 */
object ColourPalettePref {
    private const val KEY = "colour_palette_id"

    var id by mutableStateOf<String?>(prefs(com.music.spotui.di.Graph.app).getString(KEY, null))
        private set

    /** The picked palette, or null when the app default is used. */
    val palette: com.music.spotui.ui.theme.ThemePalette?
        get() = com.music.spotui.ui.theme.ThemePalettes.findById(id)

    fun set(c: Context, value: String?) {
        id = value
        prefs(c).edit().putString(KEY, value).apply()
    }
}

/**
 * "Player styles" (Settings > Appearance, Immersive look only): which full player the Immersive
 * shell shows. Classic is the Classic look's own player, Immersive is SUNAA's, Apple Music is
 * SUNAA's V2 design. Immersive by default, so nothing changes until it is picked.
 */
enum class PlayerStyle {
    CLASSIC, IMMERSIVE, APPLE_MUSIC;

    companion object {
        fun of(name: String?): PlayerStyle = entries.firstOrNull { it.name == name } ?: IMMERSIVE
    }
}

object PlayerStylePref {
    private const val KEY = "player_style"

    var style by mutableStateOf(PlayerStyle.of(prefs(com.music.spotui.di.Graph.app).getString(KEY, null)))
        private set

    fun set(c: Context, value: PlayerStyle) {
        style = value
        prefs(c).edit().putString(KEY, value.name).apply()
    }
}

/**
 * "Slider style" (Settings > Appearance, Immersive look): how the player's seek bar looks.
 * [DEFAULT] is SUNAA's own hairline bar that thickens under the finger; the others are
 * SUNAA's styles (Standard, Wavy, Thick, Circular, Simple, Editorial, SpatialFlow).
 */
enum class SliderStyle {
    DEFAULT, STANDARD, WAVY, THICK, CIRCULAR, SIMPLE, EDITORIAL, SPATIAL_FLOW;

    companion object {
        fun of(name: String?): SliderStyle = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

object SliderStylePref {
    private const val KEY = "player_slider_style"

    var style by mutableStateOf(SliderStyle.of(prefs(com.music.spotui.di.Graph.app).getString(KEY, null)))
        private set

    fun set(c: Context, value: SliderStyle) {
        style = value
        prefs(c).edit().putString(KEY, value.name).apply()
    }
}
