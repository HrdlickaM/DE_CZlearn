package com.example.de_czlearn

import com.example.de_czlearn.course.CourseExercisePayload
import com.example.de_czlearn.course.TextbookTestEngine
import com.example.de_czlearn.course.TextbookTestPreset
import com.example.de_czlearn.course.TestQuestionKind
import com.example.de_czlearn.course.UserTestAnswer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TextbookTestEngineTest {

    @Test
    fun all5PresetsGenerateValidDiverseQuestionsAndGradeCorrectly() {
        val catalog = CourseCatalogParserTest.loadCatalogFromDisk()

        TextbookTestPreset.entries.forEach { preset ->
            val questions = TextbookTestEngine.generateTest(preset, catalog, Random(123))
            assertTrue("Preset ${preset.id} should generate full count (${questions.size})", questions.size >= preset.questionCount - 2)
            assertTrue("Questions should span multiple exercises", questions.map { it.sourceExerciseId }.distinct().size >= 4)

            if (preset.lessonFilter != null) {
                questions.forEach { q ->
                    val src = catalog.exerciseById.getValue(q.sourceExerciseId)
                    assertEquals(preset.lessonFilter, src.lesson)
                }
            }

            // Submit all perfect answers -> must score 100% and grade 1
            val perfectAnswers = questions.associate { q ->
                val ans: UserTestAnswer = when (val k = q.kind) {
                    is TestQuestionKind.SingleChoice -> UserTestAnswer.ChoiceAnswer(setOf(k.correctKey))
                    is TestQuestionKind.MultiChoice -> UserTestAnswer.ChoiceAnswer(k.correctKeys)
                    is TestQuestionKind.MatchPick -> UserTestAnswer.ChoiceAnswer(setOf(k.correctKey))
                    is TestQuestionKind.FillTyping -> UserTestAnswer.TextAnswer(k.acceptedAnswers.first())
                    is TestQuestionKind.ImageLabel -> UserTestAnswer.TextAnswer(k.acceptedAnswers.first())
                }
                q.uid to ans
            }
            val perfectReport = TextbookTestEngine.gradeTest(questions, perfectAnswers, strictDiacritics = false)
            assertEquals(100, perfectReport.percent)
            assertEquals(1, perfectReport.grade)

            // Submit empty answers -> must score 0% and grade 5
            val emptyReport = TextbookTestEngine.gradeTest(questions, emptyMap(), strictDiacritics = false)
            assertEquals(0, emptyReport.totalPoints)
            assertEquals(5, emptyReport.grade)

            // Every choice / matching question must carry non-empty valid choices, and Categorization must retain item prompt
            questions.forEach { q ->
                when (val k = q.kind) {
                    is TestQuestionKind.SingleChoice -> {
                        assertTrue("SingleChoice ${q.uid} options empty", k.options.isNotEmpty())
                        assertTrue("SingleChoice ${q.uid} missing correctKey", k.options.any { it.key == k.correctKey })
                        val src = catalog.exerciseById.getValue(q.sourceExerciseId)
                        if (src.payload is CourseExercisePayload.CategorizationPayload) {
                            val catPayload = src.payload as CourseExercisePayload.CategorizationPayload
                            assertTrue(
                                "Categorization question ${q.uid} must include item prompt",
                                catPayload.items.any { !it.exampleGiven && q.instruction.contains(it.prompt) }
                            )
                        }
                    }
                    is TestQuestionKind.MultiChoice -> {
                        assertTrue("MultiChoice ${q.uid} options empty", k.options.isNotEmpty())
                        assertTrue("MultiChoice ${q.uid} correctKeys empty", k.correctKeys.isNotEmpty())
                        val optKeys = k.options.map { it.key }.toSet()
                        assertTrue("MultiChoice ${q.uid} missing key", optKeys.containsAll(k.correctKeys))
                    }
                    is TestQuestionKind.MatchPick -> {
                        assertTrue("MatchPick ${q.uid} choices empty", k.choices.isNotEmpty())
                        assertTrue("MatchPick ${q.uid} missing correctKey", k.choices.any { it.key == k.correctKey })
                    }
                    else -> {}
                }
            }
        }
    }

    @Test
    fun mapsPerItemAudioTracksForKb12D1a() {
        val catalog = CourseCatalogParserTest.loadCatalogFromDisk()
        val seenTracks = mutableSetOf<Int>()
        for (seed in 1..25) {
            val qs = TextbookTestEngine.generateTest(TextbookTestPreset.LISTENING_READING, catalog, Random(seed))
            qs.filter { it.sourceExerciseId == "kb_12D_1a" }.forEach { q ->
                q.audioTrack?.let { seenTracks.add(it) }
            }
        }
        assertTrue(
            "kb_12D_1a questions should include audio tracks beyond 17, got $seenTracks",
            seenTracks.any { it > 17 }
        )
    }
}
