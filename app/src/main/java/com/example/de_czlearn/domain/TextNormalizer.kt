package com.example.de_czlearn.domain

import com.example.de_czlearn.model.VocabWord
import java.text.Normalizer
import java.util.Locale

object TextNormalizer {

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val whitespaceRegex = Regex("\\s+")

    /**
     * Normalizes Czech and German text for forgiving dictionary search:
     * lowercases, turns ß -> ss, ä -> a, ö -> o, ü -> u, and strips Czech diacritics.
     */
    fun normalizeForSearch(text: String): String {
        val lower = text.lowercase(Locale.GERMAN)
            .replace("ß", "ss")
            .replace("ä", "a")
            .replace("ö", "o")
            .replace("ü", "u")
        val decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD)
        return combiningMarksRegex.replace(decomposed, "")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    /**
     * Normalizes German input while preserving ä/ö/ü/ß for strict spelling comparison.
     */
    fun normalizeGermanStrict(text: String): String {
        return text.trim()
            .lowercase(Locale.GERMAN)
            .replace(whitespaceRegex, " ")
            .trimEnd('.', '!', '?', ',', ';')
    }

    /**
     * Converts German umlauts/ß to ASCII equivalents (both single-letter and digraphs)
     * so missing umlaut or writing ae/oe/ue/ss can be recognized as a minor typo.
     */
    fun normalizeGermanLooseAscii(text: String, expandDigraphs: Boolean): String {
        val base = normalizeGermanStrict(text)
            .replace("é", "e")
            .replace("è", "e")
            .replace("ê", "e")
        return if (expandDigraphs) {
            base.replace("ä", "ae")
                .replace("ö", "oe")
                .replace("ü", "ue")
                .replace("ß", "ss")
        } else {
            base.replace("ä", "a")
                .replace("ö", "o")
                .replace("ü", "u")
                .replace("ß", "ss")
        }
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = minOf(
                    curr[j] + 1,
                    prev[j + 1] + 1,
                    prev[j] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    /**
     * Inserts [snippet] at the current selection [start]..[end] (clamped safely)
     * and returns the updated text together with the new cursor index right after [snippet].
     */
    fun insertAtSelection(
        text: String,
        start: Int,
        end: Int,
        snippet: String
    ): Pair<String, Int> {
        val safeStart = minOf(start, end).coerceIn(0, text.length)
        val safeEnd = maxOf(start, end).coerceIn(0, text.length)
        val updated = buildString(text.length - (safeEnd - safeStart) + snippet.length) {
            append(text, 0, safeStart)
            append(snippet)
            append(text, safeEnd, text.length)
        }
        return updated to (safeStart + snippet.length)
    }

    fun searchWords(words: List<VocabWord>, query: String): List<VocabWord> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return words
        val qNorm = normalizeForSearch(trimmed)
        if (qNorm.isEmpty()) return words

        return words.mapNotNull { word ->
            val deWordNorm = normalizeForSearch(word.german)
            val deFullNorm = normalizeForSearch(word.displayGerman)
            val czNorm = normalizeForSearch(word.czech)
            val noteNorm = normalizeForSearch(word.note.orEmpty())
            val pluralNorm = normalizeForSearch(word.plural.orEmpty())

            val score = when {
                deWordNorm == qNorm || deFullNorm == qNorm || czNorm == qNorm -> 0
                deWordNorm.startsWith(qNorm) || czNorm.startsWith(qNorm) -> 1
                deFullNorm.startsWith(qNorm) -> 2
                deWordNorm.contains(qNorm) || czNorm.contains(qNorm) -> 3
                deFullNorm.contains(qNorm) || pluralNorm.contains(qNorm) -> 4
                noteNorm.contains(qNorm) -> 5
                else -> null
            }
            score?.let { word to it }
        }
            .sortedWith(compareBy({ it.second }, { it.first.german.length }))
            .map { it.first }
    }
}
