package com.music.spotui.data.api

import app.myspoti.extensions.Romanize
import com.music.spotui.data.entity.Lyrics

/**
 * Romanizations from the extensions ([com.music.spotui.extensions.Extensions.romanize]) for the
 * lines of lyrics their source left in another script than Latin without one. What the source
 * gave stays: an extension only fills the lines left empty.
 */
object LyricsRomanize {
    /**
     * Whether [text]'s script is switched on for a romanization (ArchiveTune's Romanization group
     * at 2973fbb). The first letter's script decides: Japanese and Korean by their own scripts and
     * kana for Japanese words, Chinese and Hindi by theirs, every other non-Latin script "Other".
     */
    fun allowed(text: String): Boolean {
        val p = com.music.spotui.data.preferences.LyricsRomanizeLanguagesPref
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            if (Character.isLetter(cp)) {
                val script = Character.UnicodeScript.of(cp)
                if (script != Character.UnicodeScript.LATIN && script != Character.UnicodeScript.COMMON && script != Character.UnicodeScript.INHERITED) {
                    return when (script) {
                        Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA -> p.japanese
                        Character.UnicodeScript.HANGUL -> p.korean
                        Character.UnicodeScript.HAN -> p.chinese
                        Character.UnicodeScript.DEVANAGARI -> p.hindi
                        else -> p.other
                    }
                }
            }
            i += Character.charCount(cp)
        }
        return true
    }

    /** The lines of [lyrics] a romanization is asked for: index → text. */
    fun wanted(lyrics: Lyrics): Map<Int, String> =
        Romanize.wanted(lyrics.lines, { it.text }, { !it.romanization.isNullOrBlank() || !allowed(it.text) })

    /**
     * [lyrics] with [found] (index → romanization) on its lines that have none and need one; a
     * romanization that only repeats its line is left out, as a source's is. The same instance when
     * nothing is added.
     */
    fun apply(lyrics: Lyrics, found: Map<Int, String>): Lyrics {
        if (found.isEmpty()) return lyrics
        var added = false
        val lines = lyrics.lines.mapIndexed { i, line ->
            val ro = found[i]?.takeIf {
                line.romanization.isNullOrBlank() && allowed(line.text) && Romanize.needs(line.text) && LyricsMatch.key(it) != LyricsMatch.key(line.text)
            }
            if (ro == null) line else line.copy(romanization = ro).also { added = true }
        }
        return if (added) lyrics.copy(lines = lines) else lyrics
    }
}
