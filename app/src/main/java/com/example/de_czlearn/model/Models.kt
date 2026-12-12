package com.example.de_czlearn.model

import kotlin.math.exp

enum class WordType(val czechLabel: String) {
    NOUN("Podstatné jméno"),
    VERB("Sloveso"),
    ADJECTIVE("Přídavné jméno"),
    ADVERB("Příslovce / údaj"),
    PREPOSITION("Předložka"),
    PHRASE("Fráze / vazba")
}

enum class Gender(val article: String?) {
    DER("der"),
    DIE("die"),
    DAS("das"),
    PLURAL("die"),
    NONE(null)
}

data class VocabCategory(
    val id: String,
    val lessonId: Int,
    val germanTitle: String,
    val czechTitle: String,
    val order: Int
)

data class VocabWord(
    val id: String,
    val lessonId: Int,
    val categoryId: String,
    val german: String,
    val article: String?,
    val gender: Gender,
    val plural: String?,
    val czech: String,
    val wordType: WordType,
    val note: String? = null,
    val antonymId: String? = null,
    val altArticles: List<String> = emptyList(),
    val altGermanAnswers: List<String> = emptyList(),
    val ttsOverride: String? = null
) {
    val hasSingularArticle: Boolean
        get() = wordType == WordType.NOUN &&
            (gender == Gender.DER || gender == Gender.DIE || gender == Gender.DAS)

    val displayArticlePrefix: String?
        get() = when {
            article == null -> null
            altArticles.isNotEmpty() -> (listOf(article) + altArticles).distinct().joinToString(" / ")
            else -> article
        }

    val displayGerman: String
        get() = if (displayArticlePrefix != null) "$displayArticlePrefix $german" else german

    val displayGermanWithPlural: String
        get() = if (!plural.isNullOrBlank()) "$displayGerman, $plural" else displayGerman

    val ttsGerman: String
        get() = ttsOverride ?: buildString {
            if (article != null) {
                append(article)
                append(' ')
            }
            append(
                german
                    .replace("…", "")
                    .replace("...", "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
            )
        }.trim()
}

enum class MasteryBucket(val labelCz: String) {
    NEW("Nové"),
    WEAK("Problémové"),
    LEARNING("Učím se"),
    PRACTICING("Procvičuji"),
    MASTERED("Zvládnuto")
}

data class WordProgress(
    val wordId: String,
    val stage: Int = 0,
    val stageCorrectStreak: Int = 0,
    val difficulty: Double = 5.0,
    val stabilityHours: Double = 0.0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val articleWrongCount: Int = 0,
    val lapseCount: Int = 0,
    val currentStreak: Int = 0,
    val lastReviewedAt: Long = 0L,
    val nextReviewAt: Long = 0L
) {
    val totalReviews: Int
        get() = correctCount + wrongCount

    val accuracy: Float
        get() = if (totalReviews == 0) 0f else correctCount.toFloat() / totalReviews.toFloat()

    val errorRate: Float
        get() = if (totalReviews == 0) 0f else wrongCount.toFloat() / totalReviews.toFloat()

    fun retrievability(nowMs: Long): Double {
        if (lastReviewedAt <= 0L || stabilityHours <= 0.0) return 0.0
        val elapsedHours = ((nowMs - lastReviewedAt).coerceAtLeast(0L)) / 3_600_000.0
        // Exponential half-life / FSRS-inspired decay
        return exp(-0.083 * elapsedHours / stabilityHours).coerceIn(0.0, 1.0)
    }

    fun isDue(nowMs: Long): Boolean = totalReviews > 0 && nextReviewAt <= nowMs

    val isWeak: Boolean
        get() = wrongCount >= 2 && (errorRate >= 0.34f || (lapseCount >= 1 && currentStreak < 2))

    fun masteryPercent(nowMs: Long): Int {
        if (stage == 0 && totalReviews == 0) return 0
        val base = when (stage) {
            0 -> 5
            1 -> 22
            2 -> 42
            3 -> 62
            4 -> 80
            else -> 95
        }
        val rBonus = if (stage >= 5) (retrievability(nowMs) * 5.0).toInt() else 0
        val errorPenalty = (errorRate * 18f).toInt()
        return (base + rBonus - errorPenalty).coerceIn(if (totalReviews > 0) 8 else 0, 100)
    }

    val masteryBucket: MasteryBucket
        get() = when {
            stage == 0 && totalReviews == 0 -> MasteryBucket.NEW
            isWeak -> MasteryBucket.WEAK
            stage <= 2 -> MasteryBucket.LEARNING
            stage <= 4 -> MasteryBucket.PRACTICING
            else -> MasteryBucket.MASTERED
        }
}

data class DailyStat(
    val epochDay: Long,
    val reviewedCount: Int,
    val correctCount: Int,
    val newLearnedCount: Int
) {
    val accuracyPercent: Int
        get() = if (reviewedCount == 0) 0 else ((correctCount * 100f) / reviewedCount).toInt()
}

data class GrammarTopicStat(
    val topicId: String,
    val attempts: Int = 0,
    val correct: Int = 0,
    val lastPracticedAt: Long = 0L
) {
    val accuracyPercent: Int
        get() = if (attempts == 0) 0 else ((correct * 100f) / attempts).toInt()
}

enum class ThemeMode(val labelCz: String) {
    SYSTEM("Podle systému"),
    DARK("Tmavý (noční)"),
    LIGHT("Světlý")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val requireArticlesInTyping: Boolean = true,
    val strictDiacritics: Boolean = false,
    val autoPlayTts: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val dailyGoal: Int = 20,
    val examDateEpochDay: Long? = null
)
