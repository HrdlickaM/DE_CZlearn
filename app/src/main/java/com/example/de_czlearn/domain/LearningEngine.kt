package com.example.de_czlearn.domain

import com.example.de_czlearn.data.VocabularyCatalog
import com.example.de_czlearn.model.AppSettings
import com.example.de_czlearn.model.VocabWord
import com.example.de_czlearn.model.WordProgress
import com.example.de_czlearn.model.WordType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.random.Random

enum class ExerciseType(val labelCz: String) {
    INTRO_CARD("Nové slovíčko"),
    MC_DE_TO_CZ("Výběr překladu (DE → CZ)"),
    MC_CZ_TO_DE("Výběr slova (CZ → DE)"),
    ARTICLE_CHOICE("Urči člen (der / die / das)"),
    PHRASE_BUILD("Poskládej frázi"),
    TYPING_SCAFFOLDED("Psaní s nápovědou"),
    TYPING_FULL("Ostré psaní")
}

enum class SessionMode(val titleCz: String) {
    SMART_LESSON("Chytrá lekce"),
    CATEGORY_DRILL("Tématický dril"),
    WEAK_WORDS("Slabá místa"),
    MOCK_TEST("Test nanečisto"),
    SINGLE_WORD("Rychlé procvičení")
}

data class SessionItem(
    val uid: String,
    val word: VocabWord,
    val exerciseType: ExerciseType,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val acceptedOptionIndices: Set<Int> = setOf(correctOptionIndex),
    val phraseExpectedTokens: List<String> = emptyList(),
    val phraseBankTokens: List<String> = emptyList(),
    val isRetry: Boolean = false
)

object LearningEngine {

    private const val HOUR_MS = 3_600_000.0
    private const val TEN_MINUTES_MS = 600_000L

    /**
     * FSRS-Lite + Progressive Stage scheduler.
     */
    fun recordReview(
        current: WordProgress,
        grade: AnswerGrade,
        exerciseType: ExerciseType,
        examDateEpochDay: Long? = null,
        nowMs: Long = System.currentTimeMillis()
    ): WordProgress {
        if (exerciseType == ExerciseType.INTRO_CARD) {
            return current.copy(
                stage = max(current.stage, 1),
                lastReviewedAt = nowMs,
                nextReviewAt = nowMs
            )
        }

        return when (grade) {
            AnswerGrade.EXACT -> {
                val newStreak = current.currentStreak + 1
                val newStageStreak = current.stageCorrectStreak + 1
                val requiredForAdvance = when (current.stage) {
                    0 -> 1
                    1 -> 2
                    2 -> 2
                    3 -> if (current.difficulty > 7.0) 2 else 1
                    4 -> 1
                    else -> 999
                }
                val advance = current.stage < 5 && newStageStreak >= requiredForAdvance
                val newStage = if (advance) current.stage + 1 else max(current.stage, 1)
                val resetStageStreak = if (advance) 0 else newStageStreak
                val newDifficulty = (current.difficulty - 0.35).coerceIn(1.0, 10.0)

                val rawStabilityHours = if (newStage < 5) {
                    when (newStage) {
                        1 -> 1.0
                        2 -> 4.0
                        3 -> 12.0
                        else -> 24.0
                    }
                } else {
                    val base = max(24.0, current.stabilityHours)
                    val factor = (2.6 - 0.14 * newDifficulty).coerceAtLeast(1.3)
                    (base * factor).coerceAtMost(24.0 * 30.0)
                }

                val cappedHours = capIntervalForExam(rawStabilityHours, examDateEpochDay, nowMs)
                current.copy(
                    stage = newStage,
                    stageCorrectStreak = resetStageStreak,
                    difficulty = newDifficulty,
                    stabilityHours = rawStabilityHours,
                    correctCount = current.correctCount + 1,
                    currentStreak = newStreak,
                    lastReviewedAt = nowMs,
                    nextReviewAt = nowMs + (cappedHours * HOUR_MS).toLong()
                )
            }

            AnswerGrade.ALMOST_CORRECT -> {
                // Diacritic/minor typo: counts toward streak/accuracy, keeps stage, schedules earlier check
                val newStability = max(1.0, current.stabilityHours * 0.6)
                val cappedHours = capIntervalForExam(newStability, examDateEpochDay, nowMs)
                current.copy(
                    stage = max(current.stage, 1),
                    difficulty = current.difficulty.coerceIn(1.0, 10.0),
                    stabilityHours = newStability,
                    correctCount = current.correctCount + 1,
                    currentStreak = current.currentStreak + 1,
                    lastReviewedAt = nowMs,
                    nextReviewAt = nowMs + (cappedHours * HOUR_MS).toLong()
                )
            }

            AnswerGrade.WRONG_ARTICLE, AnswerGrade.WRONG -> {
                val shouldDemote = current.stage >= 4 || (current.stage >= 2 && grade == AnswerGrade.WRONG && current.lapseCount >= 1)
                val newStage = if (shouldDemote) (current.stage - 1).coerceAtLeast(1) else max(current.stage, 1)
                val newDifficulty = (current.difficulty + 0.85).coerceIn(1.0, 10.0)
                val newStability = max(0.5, current.stabilityHours * 0.35)
                current.copy(
                    stage = newStage,
                    stageCorrectStreak = 0,
                    difficulty = newDifficulty,
                    stabilityHours = newStability,
                    wrongCount = current.wrongCount + 1,
                    articleWrongCount = current.articleWrongCount + if (grade == AnswerGrade.WRONG_ARTICLE) 1 else 0,
                    lapseCount = current.lapseCount + 1,
                    currentStreak = 0,
                    lastReviewedAt = nowMs,
                    nextReviewAt = nowMs + TEN_MINUTES_MS
                )
            }
        }
    }

    private fun capIntervalForExam(
        hours: Double,
        examDateEpochDay: Long?,
        nowMs: Long
    ): Double {
        if (examDateEpochDay == null) return hours
        val zone = ZoneId.systemDefault()
        val currentDay = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().toEpochDay()
        if (examDateEpochDay < currentDay) return hours
        val examMs = LocalDate.ofEpochDay(examDateEpochDay + 1L).atStartOfDay(zone).toInstant().toEpochMilli()
        val remainingHours = (examMs - nowMs) / HOUR_MS
        if (remainingHours <= 12.0) return hours.coerceAtMost(6.0)
        val examCap = max(12.0, remainingHours * 0.45)
        return hours.coerceAtMost(examCap)
    }

    fun priorityScore(
        progress: WordProgress?,
        nowMs: Long = System.currentTimeMillis()
    ): Double {
        if (progress == null || progress.totalReviews == 0) return 15.0
        val r = progress.retrievability(nowMs)
        val dueBoost = if (progress.isDue(nowMs)) 25.0 else 0.0
        return dueBoost + (1.0 - r) * 50.0 + progress.errorRate * 40.0 + progress.difficulty * 3.0
    }

    fun buildSession(
        mode: SessionMode,
        allWords: List<VocabWord>,
        progressMap: Map<String, WordProgress>,
        settings: AppSettings,
        categoryId: String? = null,
        lessonFilter: Int? = null,
        singleWordId: String? = null,
        nowMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default
    ): List<SessionItem> {
        if (mode == SessionMode.SINGLE_WORD && singleWordId != null) {
            val word = allWords.firstOrNull { it.id == singleWordId } ?: return emptyList()
            val p = progressMap[word.id]
            val items = mutableListOf<SessionItem>()
            if (p == null || p.stage == 0) {
                items += createItem(word, ExerciseType.INTRO_CARD, allWords, random)
                items += createItem(word, ExerciseType.MC_DE_TO_CZ, allWords, random)
                items += createItem(word, ExerciseType.MC_CZ_TO_DE, allWords, random)
            } else {
                items += createItem(word, exerciseTypeForWord(word, p.stage, settings), allWords, random)
                val harderStage = (p.stage + 1).coerceAtMost(5)
                items += createItem(word, exerciseTypeForWord(word, harderStage, settings), allWords, random)
            }
            return items
        }

        val scopedWords = when {
            categoryId != null -> allWords.filter { it.categoryId == categoryId }
            lessonFilter != null -> allWords.filter { it.lessonId == lessonFilter }
            else -> allWords
        }
        if (scopedWords.isEmpty()) return emptyList()

        if (mode == SessionMode.MOCK_TEST) {
            val selected = scopedWords.shuffled(random).take(20)
            return selected.mapIndexed { idx, word ->
                val type = when {
                    word.wordType == WordType.PHRASE -> ExerciseType.PHRASE_BUILD
                    idx % 4 == 0 && word.hasSingularArticle && settings.requireArticlesInTyping -> ExerciseType.ARTICLE_CHOICE
                    idx % 2 == 0 -> ExerciseType.TYPING_FULL
                    else -> ExerciseType.MC_CZ_TO_DE
                }
                createItem(word, type, allWords, random)
            }
        }

        if (mode == SessionMode.WEAK_WORDS) {
            val weakPool = scopedWords
                .filter { (progressMap[it.id]?.wrongCount ?: 0) > 0 }
                .sortedByDescending { priorityScore(progressMap[it.id], nowMs) }
                .ifEmpty {
                    scopedWords.sortedByDescending { priorityScore(progressMap[it.id], nowMs) }
                }
                .take(12)
            return buildMixedItemsForWords(weakPool, progressMap, settings, allWords, random, allowIntro = false)
        }

        // SMART_LESSON or CATEGORY_DRILL (10 words)
        val targetWordCount = 10
        val dueOrWeak = scopedWords
            .filter {
                val p = progressMap[it.id]
                p != null && p.totalReviews > 0 && (p.isDue(nowMs) || p.isWeak)
            }
            .sortedByDescending { priorityScore(progressMap[it.id], nowMs) }

        val inProgress = scopedWords
            .filter {
                val p = progressMap[it.id]
                p != null && p.stage in 1..4 && !p.isDue(nowMs) && !p.isWeak
            }
            .sortedByDescending { priorityScore(progressMap[it.id], nowMs) }

        val unseen = scopedWords
            .filter {
                val p = progressMap[it.id]
                p == null || (p.stage == 0 && p.totalReviews == 0)
            }

        val chosen = LinkedHashMap<String, VocabWord>()
        dueOrWeak.take(5).forEach { chosen[it.id] = it }
        inProgress.take(4).forEach { if (chosen.size < targetWordCount) chosen[it.id] = it }
        unseen.take(3).forEach { if (chosen.size < targetWordCount) chosen[it.id] = it }

        // Backfill remaining slots with highest priority words from scope
        if (chosen.size < targetWordCount) {
            scopedWords
                .sortedByDescending { priorityScore(progressMap[it.id], nowMs) }
                .forEach { if (chosen.size < targetWordCount && !chosen.containsKey(it.id)) chosen[it.id] = it }
        }

        return buildMixedItemsForWords(
            chosen.values.toList(),
            progressMap,
            settings,
            allWords,
            random,
            allowIntro = true
        )
    }

    private fun buildMixedItemsForWords(
        words: List<VocabWord>,
        progressMap: Map<String, WordProgress>,
        settings: AppSettings,
        allWords: List<VocabWord>,
        random: Random,
        allowIntro: Boolean
    ): List<SessionItem> {
        val result = mutableListOf<SessionItem>()
        val followUps = mutableListOf<SessionItem>()

        words.forEachIndexed { index, word ->
            val progress = progressMap[word.id]
            val stage = progress?.stage ?: 0
            if (allowIntro && stage == 0 && (progress == null || progress.totalReviews == 0)) {
                result += createItem(word, ExerciseType.INTRO_CARD, allWords, random)
                // Also test the newly introduced word with a recognition question in the same session!
                followUps += createItem(word, ExerciseType.MC_DE_TO_CZ, allWords, random)
            } else {
                val effectiveStage = if (!allowIntro && stage == 0) 1 else stage
                val baseType = exerciseTypeForWord(word, effectiveStage, settings)
                // Interleave variety when all words sit at the same stage
                val finalType = if (index % 4 == 3 && effectiveStage >= 3 && word.wordType != WordType.PHRASE) {
                    ExerciseType.MC_CZ_TO_DE
                } else {
                    baseType
                }
                result += createItem(word, finalType, allWords, random)
            }
        }

        // Insert follow-up checks interleaved near the second half of the session
        followUps.forEachIndexed { idx, followUp ->
            val insertPos = (result.size - idx).coerceAtLeast(result.size / 2)
            result.add(insertPos.coerceAtMost(result.size), followUp)
        }
        return result
    }

    fun exerciseTypeForWord(word: VocabWord, stage: Int, settings: AppSettings): ExerciseType {
        if (word.wordType == WordType.PHRASE) {
            return when {
                stage <= 0 -> ExerciseType.INTRO_CARD
                stage == 1 -> ExerciseType.MC_DE_TO_CZ
                stage == 2 -> ExerciseType.MC_CZ_TO_DE
                else -> ExerciseType.PHRASE_BUILD
            }
        }
        return when (stage) {
            0 -> ExerciseType.INTRO_CARD
            1 -> ExerciseType.MC_DE_TO_CZ
            2 -> ExerciseType.MC_CZ_TO_DE
            3 -> if (word.hasSingularArticle && settings.requireArticlesInTyping) {
                ExerciseType.ARTICLE_CHOICE
            } else {
                ExerciseType.TYPING_SCAFFOLDED
            }
            4 -> ExerciseType.TYPING_SCAFFOLDED
            else -> ExerciseType.TYPING_FULL
        }
    }

    fun createItem(
        word: VocabWord,
        type: ExerciseType,
        allWords: List<VocabWord>,
        random: Random = Random.Default,
        isRetry: Boolean = false
    ): SessionItem {
        val uid = "${word.id}_${type.name}_${random.nextInt(100_000)}"
        return when (type) {
            ExerciseType.MC_DE_TO_CZ -> {
                val distractors = pickDistractors(word, allWords, 2, random)
                val optionWords = (listOf(word) + distractors).shuffled(random)
                SessionItem(
                    uid = uid,
                    word = word,
                    exerciseType = type,
                    options = optionWords.map { it.czech },
                    correctOptionIndex = optionWords.indexOfFirst { it.id == word.id },
                    isRetry = isRetry
                )
            }

            ExerciseType.MC_CZ_TO_DE -> {
                val distractors = pickDistractors(word, allWords, 2, random)
                val optionWords = (listOf(word) + distractors).shuffled(random)
                SessionItem(
                    uid = uid,
                    word = word,
                    exerciseType = type,
                    options = optionWords.map { it.displayGerman },
                    correctOptionIndex = optionWords.indexOfFirst { it.id == word.id },
                    isRetry = isRetry
                )
            }

            ExerciseType.ARTICLE_CHOICE -> {
                val articles = listOf("der", "die", "das")
                val validArticles = (listOfNotNull(word.article) + word.altArticles)
                    .map { it.lowercase() }
                    .toSet()
                val acceptedIndices = articles.mapIndexedNotNull { idx, art ->
                    if (art in validArticles) idx else null
                }.toSet().ifEmpty { setOf(0) }
                val correctIdx = articles.indexOf(word.article ?: "der").coerceAtLeast(0)
                SessionItem(
                    uid = uid,
                    word = word,
                    exerciseType = type,
                    options = articles,
                    correctOptionIndex = correctIdx,
                    acceptedOptionIndices = acceptedIndices,
                    isRetry = isRetry
                )
            }

            ExerciseType.PHRASE_BUILD -> {
                val tokens = AnswerEvaluator.tokenizePhrase(word.german)
                val shuffled = tokens.shuffled(random).let { list ->
                    if (list == tokens && tokens.size > 1) tokens.reversed() else list
                }
                SessionItem(
                    uid = uid,
                    word = word,
                    exerciseType = type,
                    phraseExpectedTokens = tokens,
                    phraseBankTokens = shuffled,
                    isRetry = isRetry
                )
            }

            else -> SessionItem(
                uid = uid,
                word = word,
                exerciseType = type,
                isRetry = isRetry
            )
        }
    }

    private val parentheticalRegex = Regex("\\([^)]*\\)")
    private val meaningSplitRegex = Regex("[,/;]+")

    fun meaningSenses(text: String): Set<String> {
        val withoutParens = parentheticalRegex.replace(text, " ")
        val parts = meaningSplitRegex.split(withoutParens)
            .map { TextNormalizer.normalizeForSearch(it) }
            .filter { it.isNotBlank() }
            .toSet()
        return if (parts.isNotEmpty()) parts else setOf(TextNormalizer.normalizeForSearch(text))
    }

    fun pickDistractors(
        target: VocabWord,
        allWords: List<VocabWord>,
        count: Int,
        random: Random = Random.Default
    ): List<VocabWord> {
        val chosen = mutableListOf<VocabWord>()
        val usedDe = mutableSetOf(TextNormalizer.normalizeForSearch(target.german))
        val usedCzSenses = meaningSenses(target.czech).toMutableSet()

        fun tryAdd(candidate: VocabWord?) {
            if (candidate == null || chosen.size >= count || candidate.id == target.id) return
            val deKey = TextNormalizer.normalizeForSearch(candidate.german)
            if (deKey in usedDe) return
            val czSenses = meaningSenses(candidate.czech)
            if (czSenses.any { it in usedCzSenses }) return
            usedDe += deKey
            usedCzSenses += czSenses
            chosen += candidate
        }

        // 1. Prioritize antonym as clever distractor
        target.antonymId?.let { antId ->
            tryAdd(allWords.firstOrNull { w -> w.id == antId } ?: VocabularyCatalog.wordById[antId])
        }

        // 2. Same category & same word type
        allWords.filter { it.categoryId == target.categoryId && it.wordType == target.wordType }
            .shuffled(random)
            .forEach(::tryAdd)

        // 3. Same lesson & same word type
        if (chosen.size < count) {
            allWords.filter { it.lessonId == target.lessonId && it.wordType == target.wordType }
                .shuffled(random)
                .forEach(::tryAdd)
        }

        // 4. Fallback anywhere in catalog
        if (chosen.size < count) {
            allWords.shuffled(random).forEach(::tryAdd)
        }

        return chosen
    }

    fun computeCzechGrade(correct: Int, total: Int): Int {
        if (total <= 0) return 1
        val pct = (correct * 100f) / total
        return when {
            pct >= 88f -> 1
            pct >= 75f -> 2
            pct >= 60f -> 3
            pct >= 45f -> 4
            else -> 5
        }
    }
}
