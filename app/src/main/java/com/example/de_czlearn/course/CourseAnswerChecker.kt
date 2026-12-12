package com.example.de_czlearn.course

import com.example.de_czlearn.domain.TextNormalizer
import java.util.Locale

enum class ItemCheckStatus {
    UNANSWERED,
    CORRECT,
    ALMOST,
    INCORRECT
}

object CourseAnswerChecker {

    private val invisibleCharsRegex = Regex("[\\u200B-\\u200D\\uFEFF\\u00AD]")
    private val anyWhitespaceRegex = Regex("[\\s\\u00A0\\u2007\\u202F]+")
    private val parentheticalRegex = Regex("\\([^)]*\\)")
    private val trailingPunctuationRegex = Regex("[.!?,;:\"„“‚‘…]+$")
    private val leadingPunctuationRegex = Regex("^[„“‚‘\"….]+")
    private val germanArticlesSet = setOf("der", "die", "das", "dem", "den", "des", "ein", "eine", "einem", "einen", "einer")
    private val contractablePreps = setOf("an", "auf", "in", "vor", "hinter", "über", "unter")

    fun sanitize(input: String): String {
        return invisibleCharsRegex.replace(input, "")
            .replace(anyWhitespaceRegex, " ")
            .trim()
    }

    fun expandAcceptedVariants(rawAccepted: List<String>): List<String> {
        val out = LinkedHashSet<String>()
        for (raw in rawAccepted) {
            val clean = sanitize(raw)
            if (clean.isEmpty()) continue
            out += clean

            // 1. Parenthetical optional segment e.g. "(in der Mitte) an der Decke"
            if ('(' in clean && ')' in clean) {
                val withoutParens = sanitize(parentheticalRegex.replace(clean, " "))
                if (withoutParens.isNotEmpty()) out += withoutParens
                val withParenContent = sanitize(clean.replace("(", "").replace(")", ""))
                if (withParenContent.isNotEmpty()) out += withParenContent
            }

            // 2. Plural suffix after comma e.g. "der Teppich, -e" or "das Bad, ¨-er"
            val commaIdx = clean.indexOf(',')
            if (commaIdx > 1) {
                val tail = clean.substring(commaIdx + 1).trim()
                if (tail.startsWith("-") || tail.startsWith("¨") || tail.startsWith("⸚")) {
                    out += clean.substring(0, commaIdx).trim()
                }
            }

            // 3. Slash variants e.g. "mit einem / keinem Chef", "vor das / vors Bett", "mit Ø / keinen Kollegen"
            if (" / " in clean) {
                val clauseParts = clean.split(" / ").map { it.trim() }.filter { it.isNotEmpty() }
                val tokens = clean.split(" ").filter { it.isNotEmpty() }
                val slashIdx = tokens.indexOf("/")
                val determinerOrZero = germanArticlesSet + setOf("kein", "keine", "keinem", "keinen", "keiner", "ø")

                val handledContraction = if (slashIdx in 2 until tokens.lastIndex) {
                    val prevWord = tokens[slashIdx - 2]
                    val leftWord = tokens[slashIdx - 1]
                    val rightWord = tokens[slashIdx + 1]
                    if (prevWord.lowercase(Locale.GERMAN) in contractablePreps &&
                        leftWord.lowercase(Locale.GERMAN) in germanArticlesSet &&
                        (rightWord.lowercase(Locale.GERMAN).startsWith(prevWord.lowercase(Locale.GERMAN).take(2)) ||
                            rightWord.equals("im", ignoreCase = true) ||
                            rightWord.equals("am", ignoreCase = true))
                    ) {
                        // Contraction pattern e.g. "vor das / vors Bett" -> "vor das Bett" & "vors Bett"
                        val prefixWithoutPrep = tokens.subList(0, slashIdx - 2)
                        val suffix = tokens.subList(slashIdx + 2, tokens.size)
                        out += (prefixWithoutPrep + prevWord + leftWord + suffix).joinToString(" ").trim()
                        out += (prefixWithoutPrep + rightWord + suffix).joinToString(" ").trim()
                        true
                    } else false
                } else false

                if (!handledContraction) {
                    if ('=' in clean) {
                        clauseParts.forEach { part ->
                            out += part
                            if ('=' in part) {
                                part.split("=").map { it.trim() }.filter { it.isNotEmpty() }.forEach { out += it }
                            }
                        }
                    } else if (slashIdx in 1 until tokens.lastIndex && (
                            !clauseParts.all { ' ' in it } ||
                                (tokens[slashIdx - 1].lowercase(Locale.GERMAN) in determinerOrZero &&
                                    tokens[slashIdx + 1].lowercase(Locale.GERMAN) in determinerOrZero)
                            )
                    ) {
                        val leftWord = tokens[slashIdx - 1]
                        val rightWord = tokens[slashIdx + 1]
                        val prefix = tokens.subList(0, slashIdx - 1)
                        val suffix = tokens.subList(slashIdx + 2, tokens.size)
                        out += if (leftWord == "Ø") {
                            (prefix + suffix).joinToString(" ").trim()
                        } else {
                            (prefix + leftWord + suffix).joinToString(" ").trim()
                        }
                        out += if (rightWord == "Ø") {
                            (prefix + suffix).joinToString(" ").trim()
                        } else {
                            (prefix + rightWord + suffix).joinToString(" ").trim()
                        }
                    } else {
                        clauseParts.forEach { out += it }
                    }
                }
            }

            // 4. Ellipsis snippets in error correction e.g. "aber ich kann leider ..." or "... ich kann ihn nicht ..."
            if (clean.contains("...") || clean.contains("…")) {
                val strippedBoth = clean
                    .removePrefix("...").removePrefix("…")
                    .removeSuffix("...").removeSuffix("…")
                    .trim()
                if (strippedBoth.isNotEmpty()) out += strippedBoth
            }
        }
        return out.toList()
    }

    fun checkTextAnswer(
        userInput: String,
        acceptedAnswers: List<String>,
        strictDiacritics: Boolean
    ): ItemCheckStatus {
        val cleanInput = normalizeClean(userInput)
        if (cleanInput.isEmpty()) return ItemCheckStatus.UNANSWERED
        if (acceptedAnswers.isEmpty()) return ItemCheckStatus.CORRECT

        val variants = expandAcceptedVariants(acceptedAnswers)
        var almostMatch = false

        for (target in variants) {
            val cleanTarget = normalizeClean(target)
            if (cleanTarget.isEmpty()) continue

            // Exact match (case-insensitive, punctuation-trimmed)
            if (cleanInput == cleanTarget) return ItemCheckStatus.CORRECT

            // Ellipsis prefix/substring match when target had "..."
            val rawCleanTarget = sanitize(target)
            if ((rawCleanTarget.contains("...") || rawCleanTarget.contains("…")) &&
                cleanTarget.length >= 4 &&
                cleanInput.contains(cleanTarget)
            ) {
                return ItemCheckStatus.CORRECT
            }

            if (!strictDiacritics) {
                val inNoExpand = TextNormalizer.normalizeGermanLooseAscii(cleanInput, expandDigraphs = false)
                val tgNoExpand = TextNormalizer.normalizeGermanLooseAscii(cleanTarget, expandDigraphs = false)
                val inExpand = TextNormalizer.normalizeGermanLooseAscii(cleanInput, expandDigraphs = true)
                val tgExpand = TextNormalizer.normalizeGermanLooseAscii(cleanTarget, expandDigraphs = true)
                if (inNoExpand == tgNoExpand || inExpand == tgExpand || inNoExpand == tgExpand || inExpand == tgNoExpand) {
                    almostMatch = true
                    continue
                }
                if (cleanTarget.length >= 5 && TextNormalizer.levenshtein(cleanInput, cleanTarget) == 1) {
                    almostMatch = true
                }
            }
        }
        return if (almostMatch) ItemCheckStatus.ALMOST else ItemCheckStatus.INCORRECT
    }

    private fun normalizeClean(text: String): String {
        val s = sanitize(text)
            .lowercase(Locale.GERMAN)
            .let { leadingPunctuationRegex.replace(it, "") }
            .let { trailingPunctuationRegex.replace(it, "") }
            .replace("€", " euro")
            .replace(anyWhitespaceRegex, " ")
            .trim()
        return s
    }

    /**
     * Builds a gentle progressive hint without immediately revealing the whole answer.
     * Level 1: first letter + underscores per word ("auf der Fensterbank" -> "a__ d__ F__________")
     * Level 2: first half of each word ("au_ de_ Fenst______")
     */
    fun buildGentleHint(expected: String, level: Int): String {
        val clean = sanitize(expected)
        if (clean.isEmpty()) return ""
        val words = clean.split(" ").filter { it.isNotEmpty() }
        return words.joinToString(" ") { w ->
            if (w.length <= 2) {
                if (level <= 1) w.first() + "_".repeat((w.length - 1).coerceAtLeast(0)) else w
            } else {
                val reveal = if (level <= 1) 1 else (w.length + 1) / 2
                w.substring(0, reveal) + "_".repeat(w.length - reveal)
            }
        }
    }
}
