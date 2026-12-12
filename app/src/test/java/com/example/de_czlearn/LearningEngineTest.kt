package com.example.de_czlearn

import com.example.de_czlearn.data.VocabularyCatalog
import com.example.de_czlearn.domain.AnswerGrade
import com.example.de_czlearn.domain.ExerciseType
import com.example.de_czlearn.domain.LearningEngine
import com.example.de_czlearn.domain.SessionMode
import com.example.de_czlearn.model.AppSettings
import com.example.de_czlearn.model.WordProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LearningEngineTest {

    @Test
    fun progressesFromStage0ToStage5AndDemotesOnLapse() {
        val now = 1_700_000_000_000L
        var p = WordProgress("l1_haus")

        // Stage 0 -> 1 via intro card
        p = LearningEngine.recordReview(p, AnswerGrade.EXACT, ExerciseType.INTRO_CARD, nowMs = now)
        assertEquals(1, p.stage)

        // Stage 1 -> 2 requires 2 exact
        p = LearningEngine.recordReview(p, AnswerGrade.EXACT, ExerciseType.MC_DE_TO_CZ, nowMs = now + 10_000)
        assertEquals(1, p.stage)
        p = LearningEngine.recordReview(p, AnswerGrade.EXACT, ExerciseType.MC_DE_TO_CZ, nowMs = now + 20_000)
        assertEquals(2, p.stage)

        // Stage 2 -> 3 requires 2 exact
        p = LearningEngine.recordReview(p, AnswerGrade.EXACT, ExerciseType.MC_CZ_TO_DE, nowMs = now + 30_000)
        assertEquals(2, p.stage)
        p = LearningEngine.recordReview(p, AnswerGrade.EXACT, ExerciseType.MC_CZ_TO_DE, nowMs = now + 40_000)
        assertEquals(3, p.stage)

        // Stage 3 -> 4 (difficulty <= 7.0 -> 1 exact)
        p = LearningEngine.recordReview(p, AnswerGrade.EXACT, ExerciseType.ARTICLE_CHOICE, nowMs = now + 50_000)
        assertEquals(4, p.stage)

        // Stage 4 -> 5
        p = LearningEngine.recordReview(p, AnswerGrade.EXACT, ExerciseType.TYPING_SCAFFOLDED, nowMs = now + 60_000)
        assertEquals(5, p.stage)
        assertTrue(p.stabilityHours >= 24.0)

        // Wrong answer at stage 5 demotes back to 4 and resets streak
        p = LearningEngine.recordReview(p, AnswerGrade.WRONG, ExerciseType.TYPING_FULL, nowMs = now + 70_000)
        assertEquals(4, p.stage)
        assertEquals(0, p.currentStreak)
        assertEquals(1, p.wrongCount)
    }

    @Test
    fun examDateCapsLongInterval() {
        val nowMs = 1_700_000_000_000L
        val todayEpoch = nowMs / 86_400_000L
        val examEpoch = todayEpoch + 2L // 2 days away

        val p = WordProgress(wordId = "l1_haus", stage = 5, difficulty = 2.0, stabilityHours = 200.0)
        val updated = LearningEngine.recordReview(
            current = p,
            grade = AnswerGrade.EXACT,
            exerciseType = ExerciseType.TYPING_FULL,
            examDateEpochDay = examEpoch,
            nowMs = nowMs
        )
        val intervalHours = (updated.nextReviewAt - nowMs) / 3_600_000.0
        assertTrue("Interval ($intervalHours h) should be capped before exam", intervalHours <= 48.0)
    }

    @Test
    fun weakWordsHaveHigherPriorityThanMasteredWords() {
        val now = 1_700_000_000_000L
        val weak = WordProgress("l1_bau", stage = 2, difficulty = 8.0, stabilityHours = 1.0, correctCount = 1, wrongCount = 4, lastReviewedAt = now - 3_600_000L, nextReviewAt = now - 1_000L)
        val strong = WordProgress("l1_haus", stage = 5, difficulty = 2.0, stabilityHours = 120.0, correctCount = 10, wrongCount = 0, lastReviewedAt = now - 3_600_000L, nextReviewAt = now + 500_000_000L)

        assertTrue(LearningEngine.priorityScore(weak, now) > LearningEngine.priorityScore(strong, now))
    }

    @Test
    fun smartDistractorsNeverContainDuplicatesOrTarget() {
        val target = VocabularyCatalog.wordById.getValue("l1_altbau")
        val distractors = LearningEngine.pickDistractors(target, VocabularyCatalog.words, 2, Random(42))
        assertEquals(2, distractors.size)
        assertFalse(distractors.any { it.id == target.id })
        // Antonym Neubau should be prioritized
        assertTrue(distractors.any { it.id == "l1_neubau" })
    }

    @Test
    fun smartDistractorsNeverContainSynonymousCzechMeanings() {
        val synonymPairs = listOf(
            "l1_couch" to "l1_sofa",
            "l1_boden" to "l1_fussboden",
            "l1_geschoss" to "l1_stock",
            "l1_bad" to "l1_badezimmer",
            "l2_feier" to "l2_fest",
            "l1_im_zentrum" to "l1_zentral"
        )
        for ((aId, bId) in synonymPairs) {
            val wordA = VocabularyCatalog.wordById.getValue(aId)
            val wordB = VocabularyCatalog.wordById.getValue(bId)
            for (seed in 1..40) {
                val distA = LearningEngine.pickDistractors(wordA, VocabularyCatalog.words, 2, Random(seed))
                val distB = LearningEngine.pickDistractors(wordB, VocabularyCatalog.words, 2, Random(seed))
                assertFalse("$bId must not appear as distractor for $aId", distA.any { it.id == bId })
                assertFalse("$aId must not appear as distractor for $bId", distB.any { it.id == aId })
            }
        }
    }

    @Test
    fun articleChoiceAcceptsBothArticlesForDualGenderNouns() {
        val couch = VocabularyCatalog.wordById.getValue("l1_couch") // die / der
        val couchItem = LearningEngine.createItem(couch, ExerciseType.ARTICLE_CHOICE, VocabularyCatalog.words, Random(1))
        assertEquals(setOf(0, 1), couchItem.acceptedOptionIndices) // der=0, die=1

        val baguette = VocabularyCatalog.wordById.getValue("l2_baguette") // das / die
        val baguetteItem = LearningEngine.createItem(baguette, ExerciseType.ARTICLE_CHOICE, VocabularyCatalog.words, Random(1))
        assertEquals(setOf(1, 2), baguetteItem.acceptedOptionIndices) // die=1, das=2

        val paprika = VocabularyCatalog.wordById.getValue("l2_paprika") // die / der
        val paprikaItem = LearningEngine.createItem(paprika, ExerciseType.ARTICLE_CHOICE, VocabularyCatalog.words, Random(1))
        assertEquals(setOf(0, 1), paprikaItem.acceptedOptionIndices)
    }

    @Test
    fun mockTestBuilds20ItemsWithoutIntroCards() {
        val items = LearningEngine.buildSession(
            mode = SessionMode.MOCK_TEST,
            allWords = VocabularyCatalog.words,
            progressMap = emptyMap(),
            settings = AppSettings(),
            random = Random(7)
        )
        assertEquals(20, items.size)
        assertTrue(items.none { it.exerciseType == ExerciseType.INTRO_CARD })
    }

    @Test
    fun weakWordsNeverShowIntroCardAndAlmostCorrectAndExpiredExamBehaveProperly() {
        val weakItems = LearningEngine.buildSession(
            mode = SessionMode.WEAK_WORDS,
            allWords = VocabularyCatalog.words,
            progressMap = emptyMap(),
            settings = AppSettings(),
            random = Random(9)
        )
        assertTrue(weakItems.isNotEmpty())
        assertTrue(weakItems.none { it.exerciseType == ExerciseType.INTRO_CARD })

        val nowMs = 1_700_000_000_000L
        val stage1 = WordProgress(wordId = "l1_haus", stage = 1, stabilityHours = 1.0)
        val afterAlmost = LearningEngine.recordReview(
            current = stage1,
            grade = AnswerGrade.ALMOST_CORRECT,
            exerciseType = ExerciseType.TYPING_FULL,
            nowMs = nowMs
        )
        assertTrue("Expected stabilityHours <= 1.0, got ${afterAlmost.stabilityHours}", afterAlmost.stabilityHours <= 1.0)

        val pastExamEpoch = (nowMs / 86_400_000L) - 5L
        val mastered = WordProgress(wordId = "l1_haus", stage = 5, difficulty = 2.0, stabilityHours = 120.0)
        val updatedPast = LearningEngine.recordReview(
            current = mastered,
            grade = AnswerGrade.EXACT,
            exerciseType = ExerciseType.TYPING_FULL,
            examDateEpochDay = pastExamEpoch,
            nowMs = nowMs
        )
        val intervalHours = (updatedPast.nextReviewAt - nowMs) / 3_600_000.0
        assertTrue("Expired exam date must not cap interval to <= 6h, got $intervalHours", intervalHours > 6.0)
    }
}
