/*
 * Adapted from ArchiveTune (2026), GPL-3.0, ui/component/LyricsEnhanced.kt (buildSyncedLyrics,
 * buildLineSyncedLrcLine, buildWrappingKaraokeSyllables, toKaraokeSyllables) and
 * ui/component/LyricsTextWrapping.kt at 2973fbbeb805235d159dc7e2f54c04827f8eed49.
 * SUNAA changes only the input: ArchiveTune's LyricsEntry becomes SUNAA's LyricLine.
 * Rendering, scrolling and the word sweep are the MochaRealm Accompanist library's
 * (KaraokeLyricsView), Apache-2.0 — the same library ArchiveTune Enhanced uses.
 */
package com.music.spotui.ui.look

import com.mocharealm.accompanist.lyrics.core.model.ISyncedLine
import com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeAlignment
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeLine
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeSyllable
import com.mocharealm.accompanist.lyrics.core.model.synced.SyncedLine
import com.music.spotui.data.entity.LyricLine
import com.music.spotui.data.entity.Lyrics
import java.text.BreakIterator
import java.util.Locale

private const val MIN_KARAOKE_SYLLABLE_DURATION_MS = 1

/** SUNAA [Lyrics] as the Accompanist library's [SyncedLyrics]: word-timed lines become
 *  [KaraokeLine.MainKaraokeLine]s (backing vocals become accompaniment lines, the second
 *  singer aligns to the end), line-timed lines become [SyncedLine]s. */
fun Lyrics.toAccompanistLyrics(
    translationOf: (Int, LyricLine) -> String?,
    romanizationOf: (Int, LyricLine) -> String?,
): SyncedLyrics {
    if (lines.isEmpty()) return SyncedLyrics(emptyList())
    val out = mutableListOf<ISyncedLine>()
    lines.forEachIndexed { index, line ->
        if (isGapLine(line)) return@forEachIndexed
        val translation = translationOf(index, line)?.trim()?.takeIf { it.isNotEmpty() }
        val romanized = romanizationOf(index, line)?.trim()?.takeIf { it.isNotEmpty() }
        val mainWords = line.words.orEmpty().filter { it.text.isNotBlank() }
        val start = line.timeMs.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        if (mainWords.isNotEmpty()) {
            val syllables = mainWords.mapIndexed { wi, word ->
                val s = word.startMs.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
                val e = wordEndMs(word.endMs, mainWords.getOrNull(wi + 1)?.startMs, s).coerceAtLeast(s + MIN_KARAOKE_SYLLABLE_DURATION_MS)
                KaraokeSyllable(content = word.text, start = s, end = e, phonetic = null)
            }
            val lineEnd = syllables.maxOf(KaraokeSyllable::end).coerceAtLeast(start + 1)
            val accompaniment = line.backgroundWords?.takeIf { it.isNotEmpty() }?.let { bgWords ->
                val bg = bgWords.filter { it.text.isNotBlank() }.mapIndexed { wi, word ->
                    val s = word.startMs.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
                    val e = wordEndMs(word.endMs, bgWords.getOrNull(wi + 1)?.startMs, s).coerceAtLeast(s + MIN_KARAOKE_SYLLABLE_DURATION_MS)
                    KaraokeSyllable(content = word.text.replace("(", "").replace(")", ""), start = s, end = e)
                }.filter { it.content.isNotBlank() }
                if (bg.isEmpty()) null
                else listOf(
                    KaraokeLine.AccompanimentKaraokeLine(
                        syllables = bg,
                        translation = null,
                        alignment = KaraokeAlignment.Start,
                        start = bg.minOf(KaraokeSyllable::start),
                        end = bg.maxOf(KaraokeSyllable::end),
                        phonetic = null,
                    ),
                )
            }
            out += KaraokeLine.MainKaraokeLine(
                syllables = syllables,
                translation = translation,
                alignment = if (line.voice == 2) KaraokeAlignment.End else KaraokeAlignment.Start,
                start = start,
                end = lineEnd,
                accompanimentLines = accompaniment,
            )
        } else if (synced) {
            val next = lines.getOrNull(index + 1)?.timeMs
            val end = when {
                next != null && next > line.timeMs -> {
                    val gap = next - line.timeMs
                    if (gap > 3000L) minOf(next - 1L, line.timeMs + 4000L) else next - 1L
                }
                else -> line.timeMs + 4000L
            }.coerceIn(line.timeMs + 1L, Int.MAX_VALUE.toLong()).toInt()
            out += buildLineSyncedLine(line.text, romanized, translation, start, end)
        } else {
            out += SyncedLine(content = line.text, translation = translation, start = start, end = start + 4000)
        }
    }
    return SyncedLyrics(lines = out)
}

/** ArchiveTune buildLineSyncedLrcLine: a plain line, or karaoke syllables when romanized. */
private fun buildLineSyncedLine(
    text: String,
    romanizedText: String?,
    translation: String?,
    start: Int,
    end: Int,
): ISyncedLine {
    if (romanizedText == null) {
        return SyncedLine(content = text, translation = translation, start = start, end = end)
    }
    return KaraokeLine.MainKaraokeLine(
        syllables = buildWrappingKaraokeSyllables(text, romanizedText, start, end),
        translation = translation,
        alignment = KaraokeAlignment.Start,
        start = start,
        end = end,
    )
}

/** ArchiveTune buildWrappingKaraokeSyllables, word for word. */
private fun buildWrappingKaraokeSyllables(
    content: String,
    romanizedText: String,
    start: Int,
    end: Int,
): List<KaraokeSyllable> {
    val contentUnits = content.toLyricsWrappingUnits().ifEmpty { listOf(content) }
    val phoneticWords = romanizedText.split(Regex("\\s+")).filter(String::isNotEmpty)
    val phoneticAnchorIndices =
        contentUnits.indices.filter { index ->
            contentUnits[index].any(Char::isLetterOrDigit)
        }
    val phoneticsByUnit = MutableList<String?>(contentUnits.size) { null }

    if (phoneticAnchorIndices.isNotEmpty()) {
        phoneticWords.forEachIndexed { wordIndex, word ->
            val anchorIndex = wordIndex * phoneticAnchorIndices.size / phoneticWords.size
            val unitIndex = phoneticAnchorIndices[anchorIndex]
            phoneticsByUnit[unitIndex] = listOfNotNull(phoneticsByUnit[unitIndex], word).joinToString(" ")
        }
    }

    val duration = (end - start).coerceAtLeast(contentUnits.size)
    return contentUnits.mapIndexed { index, unit ->
        val unitStart = start + (duration.toLong() * index / contentUnits.size).toInt()
        val unitEnd = start + (duration.toLong() * (index + 1) / contentUnits.size).toInt()
        KaraokeSyllable(
            content = unit,
            start = unitStart,
            end = unitEnd.coerceAtLeast(unitStart + MIN_KARAOKE_SYLLABLE_DURATION_MS),
            phonetic = phoneticsByUnit[index],
        )
    }
}

/** ArchiveTune LyricsTextWrapping.kt, word for word (CJK characters split on their own). */
internal fun String.toLyricsWrappingUnits(): List<String> {
    if (isEmpty()) return emptyList()

    val units = mutableListOf<String>()
    val currentWord = StringBuilder()
    val characterIterator = BreakIterator.getCharacterInstance(Locale.ROOT)
    characterIterator.setText(this)

    fun flushCurrentWord() {
        if (currentWord.isNotEmpty()) {
            units += currentWord.toString()
            currentWord.clear()
        }
    }

    var start = characterIterator.first()
    var end = characterIterator.next()
    while (end != BreakIterator.DONE) {
        val grapheme = substring(start, end)
        val codePoint = grapheme.codePointAt(0)
        when {
            grapheme.all(Char::isWhitespace) -> {
                currentWord.append(grapheme)
                flushCurrentWord()
            }

            codePoint.isCjkCodePoint() -> {
                flushCurrentWord()
                units += grapheme
            }

            else -> {
                currentWord.append(grapheme)
            }
        }
        start = end
        end = characterIterator.next()
    }
    flushCurrentWord()

    return units
}

private fun Int.isCjkCodePoint(): Boolean =
    when (Character.UnicodeScript.of(this)) {
        Character.UnicodeScript.HAN,
        Character.UnicodeScript.HANGUL,
        Character.UnicodeScript.HIRAGANA,
        Character.UnicodeScript.KATAKANA,
        -> true

        else -> false
    }

private fun isGapLine(line: LyricLine): Boolean =
    line.text.isBlank() || line.text.trim() == "♪"

/** A word's end: its own endMs, or (SUNAA's convention for legacy word fragments) the next word's start. */
private fun wordEndMs(endMs: Long, nextStartMs: Long?, fallbackStart: Int): Int {
    if (endMs > 0L) return endMs.toInt()
    return (nextStartMs ?: (fallbackStart + 100).toLong()).toInt().coerceAtLeast(fallbackStart)
}
