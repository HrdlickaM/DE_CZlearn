package com.example.de_czlearn.domain

import com.example.de_czlearn.model.Gender
import com.example.de_czlearn.model.VocabWord
import java.util.Locale

enum class AnswerGrade(val isPositive: Boolean) {
    EXACT(true),
    ALMOST_CORRECT(true),
    WRONG_ARTICLE(false),
    WRONG(false)
}

data class EvaluationResult(
    val grade: AnswerGrade,
    val feedbackCz: String,
    val expectedDisplay: String
)

object AnswerEvaluator {

    private val germanArticles = setOf("der", "die", "das")
    private val invisibleCharsRegex = Regex("[\\u200B-\\u200D\\uFEFF\\u00AD]")
    private val anyWhitespaceRegex = Regex("[\\s\\u00A0\\u2007\\u202F]+")

    private fun sanitizeInput(input: String): String {
        return invisibleCharsRegex.replace(input, "")
            .replace(anyWhitespaceRegex, " ")
            .trim()
    }

    fun evaluateTyping(
        word: VocabWord,
        typedInput: String,
        selectedArticlePill: String?,
        requireArticles: Boolean,
        strictDiacritics: Boolean
    ): EvaluationResult {
        val expectedDisplay = word.displayGermanWithPlural
        val rawTyped = sanitizeInput(typedInput)

        if (rawTyped.isBlank()) {
            return EvaluationResult(
                grade = AnswerGrade.WRONG,
                feedbackCz = "Nic jsi nenapsal/a. Správně je: $expectedDisplay",
                expectedDisplay = expectedDisplay
            )
        }

        val acceptedNouns = buildSet {
            add(word.german)
            word.altGermanAnswers.forEach { alt ->
                val (altArt, altCore) = stripLeadingArticle(alt)
                if (altArt == null) add(altCore)
            }
        }

        val (typedArticle, typedCore) = stripLeadingArticle(rawTyped)

        val chosenArticle = when {
            !selectedArticlePill.isNullOrBlank() && typedArticle != null -> {
                if (selectedArticlePill.lowercase(Locale.GERMAN) == typedArticle) typedArticle
                else selectedArticlePill.lowercase(Locale.GERMAN)
            }
            !selectedArticlePill.isNullOrBlank() -> selectedArticlePill.lowercase(Locale.GERMAN)
            else -> typedArticle
        }

        // Noun candidate: if user typed "der Stuhl", typedCore is "Stuhl".
        // Edge case: if user selected pill and didn't type an article, typedCore == rawTyped.
        val nounCandidate = if (typedArticle != null) typedCore else rawTyped

        if (requireArticles && word.hasSingularArticle) {
            // Also check full altGermanAnswers that carry their own article (e.g. "die Mieterin")
            for (alt in word.altGermanAnswers) {
                val (altArt, altCore) = stripLeadingArticle(alt)
                if (altArt == null) continue
                val coreMatch = matchAnyCandidate(nounCandidate, setOf(altCore), strictDiacritics)
                if (coreMatch == MatchQuality.EXACT || coreMatch == MatchQuality.ALMOST) {
                    if (chosenArticle == altArt) {
                        return if (coreMatch == MatchQuality.EXACT) {
                            EvaluationResult(
                                grade = AnswerGrade.EXACT,
                                feedbackCz = "Správně! $expectedDisplay",
                                expectedDisplay = expectedDisplay
                            )
                        } else {
                            EvaluationResult(
                                grade = AnswerGrade.ALMOST_CORRECT,
                                feedbackCz = "Téměř správně – pozor na diakritiku/překlep: $expectedDisplay",
                                expectedDisplay = expectedDisplay
                            )
                        }
                    } else {
                        val reason = if (chosenArticle == null) {
                            "Chybí člen! Slovo máš správně, ale nezapomeň na člen: $expectedDisplay"
                        } else {
                            "Slovo máš správně, ale pozor na člen (napsáno „$chosenArticle“): $expectedDisplay"
                        }
                        return EvaluationResult(
                            grade = AnswerGrade.WRONG_ARTICLE,
                            feedbackCz = reason,
                            expectedDisplay = expectedDisplay
                        )
                    }
                }
            }

            val validArticles = (listOfNotNull(word.article) + word.altArticles)
                .map { it.lowercase(Locale.GERMAN) }
                .toSet()

            val nounMatch = matchAnyCandidate(nounCandidate, acceptedNouns, strictDiacritics)

            val articleOk = chosenArticle != null && chosenArticle in validArticles

            return when {
                nounMatch == MatchQuality.EXACT && articleOk -> EvaluationResult(
                    grade = AnswerGrade.EXACT,
                    feedbackCz = "Správně! $expectedDisplay",
                    expectedDisplay = expectedDisplay
                )
                nounMatch == MatchQuality.ALMOST && articleOk -> EvaluationResult(
                    grade = AnswerGrade.ALMOST_CORRECT,
                    feedbackCz = "Téměř správně – pozor na diakritiku/překlep: $expectedDisplay",
                    expectedDisplay = expectedDisplay
                )
                (nounMatch == MatchQuality.EXACT || nounMatch == MatchQuality.ALMOST) && !articleOk -> {
                    val reason = if (chosenArticle == null) {
                        "Chybí člen! Slovo máš správně, ale nezapomeň na člen: ${word.displayGerman}"
                    } else {
                        "Slovo máš správně, ale pozor na člen (napsáno „$chosenArticle“): ${word.displayGerman}"
                    }
                    EvaluationResult(
                        grade = AnswerGrade.WRONG_ARTICLE,
                        feedbackCz = reason,
                        expectedDisplay = expectedDisplay
                    )
                }
                else -> EvaluationResult(
                    grade = AnswerGrade.WRONG,
                    feedbackCz = "Správná odpověď je: $expectedDisplay",
                    expectedDisplay = expectedDisplay
                )
            }
        } else if (requireArticles && word.gender == Gender.PLURAL) {
            val nounMatch = matchAnyCandidate(
                if (typedArticle != null) typedCore else rawTyped,
                setOf(word.german) + word.altGermanAnswers.map { stripLeadingArticle(it).second },
                strictDiacritics
            )
            if (typedArticle != null && typedArticle != "die" && nounMatch != MatchQuality.NONE) {
                return EvaluationResult(
                    grade = AnswerGrade.WRONG_ARTICLE,
                    feedbackCz = "V množném čísle je člen „die“ (napsáno „$typedArticle“): ${word.displayGerman}",
                    expectedDisplay = expectedDisplay
                )
            }
            val candidate = if (typedArticle == "die") rawTyped else if (typedArticle == null) rawTyped else ""
            val directMatch = if (candidate.isNotEmpty()) {
                matchAnyCandidate(candidate, setOf(word.german, word.displayGerman) + word.altGermanAnswers, strictDiacritics)
            } else MatchQuality.NONE
            return when (directMatch) {
                MatchQuality.EXACT -> EvaluationResult(AnswerGrade.EXACT, "Správně! $expectedDisplay", expectedDisplay)
                MatchQuality.ALMOST -> EvaluationResult(AnswerGrade.ALMOST_CORRECT, "Téměř správně – pozor na diakritiku/překlep: $expectedDisplay", expectedDisplay)
                MatchQuality.NONE -> EvaluationResult(AnswerGrade.WRONG, "Správná odpověď je: $expectedDisplay", expectedDisplay)
            }
        } else {
            // Articles not required (either setting disabled, or verb/adj/phrase)
            val allTargets = buildSet {
                add(word.german)
                add(word.displayGerman)
                addAll(word.altGermanAnswers)
            }
            val candidateWithoutOptionalArticle = if (typedArticle != null) typedCore else rawTyped

            val directMatch = matchAnyCandidate(rawTyped, allTargets, strictDiacritics)
            val coreMatch = matchAnyCandidate(candidateWithoutOptionalArticle, allTargets, strictDiacritics)
            val best = maxMatch(directMatch, coreMatch)

            return when (best) {
                MatchQuality.EXACT -> EvaluationResult(
                    grade = AnswerGrade.EXACT,
                    feedbackCz = "Správně! $expectedDisplay",
                    expectedDisplay = expectedDisplay
                )
                MatchQuality.ALMOST -> EvaluationResult(
                    grade = AnswerGrade.ALMOST_CORRECT,
                    feedbackCz = "Téměř správně – pozor na diakritiku/překlep: $expectedDisplay",
                    expectedDisplay = expectedDisplay
                )
                MatchQuality.NONE -> EvaluationResult(
                    grade = AnswerGrade.WRONG,
                    feedbackCz = "Správná odpověď je: $expectedDisplay",
                    expectedDisplay = expectedDisplay
                )
            }
        }
    }

    fun evaluatePhraseTokens(
        word: VocabWord,
        expectedTokens: List<String>,
        chosenTokens: List<String>
    ): EvaluationResult {
        val expectedJoined = expectedTokens.joinToString(" ")
        val chosenJoined = chosenTokens.joinToString(" ")
        return if (expectedJoined.equals(chosenJoined, ignoreCase = true)) {
            EvaluationResult(
                grade = AnswerGrade.EXACT,
                feedbackCz = "Skvěle poskládáno!",
                expectedDisplay = word.displayGerman
            )
        } else {
            EvaluationResult(
                grade = AnswerGrade.WRONG,
                feedbackCz = "Správné pořadí: ${word.displayGerman}",
                expectedDisplay = word.displayGerman
            )
        }
    }

    fun tokenizePhrase(germanPhrase: String): List<String> {
        return germanPhrase
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    private fun stripLeadingArticle(input: String): Pair<String?, String> {
        val trimmed = sanitizeInput(input)
        val firstSpace = trimmed.indexOfFirst { it.isWhitespace() }
        if (firstSpace <= 0) return null to trimmed
        val firstWord = trimmed.substring(0, firstSpace).lowercase(Locale.GERMAN)
        return if (firstWord in germanArticles) {
            firstWord to trimmed.substring(firstSpace + 1).trim()
        } else {
            null to trimmed
        }
    }

    private enum class MatchQuality(val rank: Int) { NONE(0), ALMOST(1), EXACT(2) }

    private fun maxMatch(a: MatchQuality, b: MatchQuality): MatchQuality =
        if (a.rank >= b.rank) a else b

    private fun matchAnyCandidate(
        input: String,
        targets: Set<String>,
        strictDiacritics: Boolean
    ): MatchQuality {
        var best = MatchQuality.NONE
        val inputStrict = TextNormalizer.normalizeGermanStrict(input)
        val inputAsciiNoExpand = TextNormalizer.normalizeGermanLooseAscii(input, expandDigraphs = false)
        val inputAsciiExpand = TextNormalizer.normalizeGermanLooseAscii(input, expandDigraphs = true)

        for (target in targets) {
            val targetStrict = TextNormalizer.normalizeGermanStrict(target)
            if (inputStrict == targetStrict) return MatchQuality.EXACT

            if (!strictDiacritics) {
                val targetAsciiNoExpand = TextNormalizer.normalizeGermanLooseAscii(target, expandDigraphs = false)
                val targetAsciiExpand = TextNormalizer.normalizeGermanLooseAscii(target, expandDigraphs = true)
                if (inputAsciiNoExpand == targetAsciiNoExpand ||
                    inputAsciiExpand == targetAsciiExpand ||
                    inputAsciiNoExpand == targetAsciiExpand ||
                    inputAsciiExpand == targetAsciiNoExpand
                ) {
                    best = maxMatch(best, MatchQuality.ALMOST)
                    continue
                }

                // Allow single-character typo on longer words (>= 5 chars)
                if (targetStrict.length >= 5 &&
                    TextNormalizer.levenshtein(inputStrict, targetStrict) == 1
                ) {
                    best = maxMatch(best, MatchQuality.ALMOST)
                }
            }
        }
        return best
    }
}
