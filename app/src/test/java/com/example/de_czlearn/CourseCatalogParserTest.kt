package com.example.de_czlearn

import com.example.de_czlearn.course.BookType
import com.example.de_czlearn.course.CourseAnswerChecker
import com.example.de_czlearn.course.CourseCatalog
import com.example.de_czlearn.course.CourseExercisePayload
import com.example.de_czlearn.course.CourseRepositoryParser
import com.example.de_czlearn.course.ItemCheckStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CourseCatalogParserTest {

    companion object {
        fun findAssetsDir(): File {
            val candidates = listOf(
                File("src/main/assets"),
                File("app/src/main/assets")
            )
            return candidates.first { it.exists() && it.isDirectory }
        }

        fun loadCatalogFromDisk(): CourseCatalog {
            val assetsDir = findAssetsDir()
            val courseJson = File(assetsDir, "course/course_lektion_11_12.json").readText(Charsets.UTF_8)
            val transcriptsJson = File(assetsDir, "course/audio_transcripts.json").readText(Charsets.UTF_8)
            val kbAnswersJson = File(assetsDir, "course/kursbuch_answers.json").readText(Charsets.UTF_8)
            return CourseRepositoryParser.parse(courseJson, transcriptsJson, kbAnswersJson)
        }
    }

    @Test
    fun parsesAll135ExercisesAndVerifiesAssetsOnDisk() {
        val assetsDir = findAssetsDir()
        val catalog = loadCatalogFromDisk()

        assertEquals(135, catalog.exercises.size)
        assertEquals(76, catalog.exercises.count { it.book == BookType.KURSBUCH })
        assertEquals(59, catalog.exercises.count { it.book == BookType.UEBUNGSBUCH })
        assertEquals(23, catalog.transcriptsByTrack.size)

        // All 23 transcripts must be non-empty
        for (track in 1..23) {
            val tr = catalog.transcriptsByTrack[track]
            assertTrue("Transcript $track must exist", tr != null && tr.lines.isNotEmpty())
            val mp3 = File(assetsDir, String.format("audio/track_%02d.mp3", track))
            assertTrue("MP3 file missing: ${mp3.path}", mp3.exists() && mp3.length() > 10_000)
        }

        // All referenced media files must exist on disk
        assertTrue("Expected at least 100 media items", catalog.mediaById.size >= 100)
        catalog.mediaById.values.forEach { m ->
            val imgFile = File(assetsDir, m.assetPath)
            assertTrue("Missing image asset ${imgFile.path} for ${m.imageId}", imgFile.exists() && imgFile.length() > 0)
        }

        // All 50 Übungsbuch key exercises + curated Kursbuch exercises must be auto-checkable
        val checkableCount = catalog.exercises.count { it.isAutoCheckable }
        assertTrue("Expected >= 80 auto-checkable exercises, got $checkableCount", checkableCount >= 80)
    }

    @Test
    fun verifiesPerExerciseInvariantsAndRegressionFixes() {
        val catalog = loadCatalogFromDisk()

        // 1. All audio track numbers must be within 1..23
        catalog.exercises.forEach { ex ->
            assertTrue(
                "Invalid audio track numbers on ${ex.id}: ${ex.audioTrackNumbers}",
                ex.audioTrackNumbers.all { it in 1..23 }
            )
        }

        // 2. Every MultipleChoice item must have non-empty options, and non-example items must have valid keys
        catalog.exercises.forEach { ex ->
            val p = ex.payload
            if (p is CourseExercisePayload.MultipleChoicePayload) {
                p.items.forEach { item ->
                    assertTrue("${ex.id}/${item.key} options must not be empty", item.options.isNotEmpty())
                    val optKeys = item.options.map { it.key }.toSet()
                    if (!item.exampleGiven && item.correctAnswers.isNotEmpty()) {
                        assertTrue(
                            "${ex.id}/${item.key} correctAnswers must be subset of options",
                            optKeys.containsAll(item.correctAnswers)
                        )
                    }
                }
            }
        }

        // 3. Previously broken MC / option exercises
        listOf("kb_11A_3b", "kb_11B_3b", "kb_11C_1a", "kb_11C_3a").forEach { id ->
            val ex = catalog.exerciseById.getValue(id)
            val mc = ex.payload as CourseExercisePayload.MultipleChoicePayload
            assertTrue("$id must have MC items", mc.items.isNotEmpty())
            assertTrue("$id items must have options", mc.items.all { it.options.isNotEmpty() })
        }

        // 4. ub_11B_4b has 5 checkable items
        val ub11B4b = catalog.exerciseById.getValue("ub_11B_4b").payload as CourseExercisePayload.FillBlankPayload
        assertEquals(5, ub11B4b.items.count { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() })

        // 5. ub_11C_5 and ub_12D_2 have acceptedAnswers on every categorization item
        listOf("ub_11C_5", "ub_12D_2").forEach { id ->
            val cat = catalog.exerciseById.getValue(id).payload as CourseExercisePayload.CategorizationPayload
            assertTrue("$id must have items", cat.items.isNotEmpty())
            assertTrue("$id items must all have acceptedAnswers", cat.items.all { it.acceptedAnswers.isNotEmpty() })
        }

        // 6. Grammar summary boxes in UB 11 & UB 12 are non-blank
        (1..4).forEach { n ->
            listOf("ub_11_grammatik_$n", "ub_12_grammatik_$n").forEach { id ->
                val ex = catalog.exerciseById[id]
                assertNotNull("$id should exist", ex)
                val sp = ex!!.payload as? CourseExercisePayload.StudyPromptPayload
                val hasContent = !ex.grammarBoxText.isNullOrBlank() ||
                    ex.stimuli.isNotEmpty() ||
                    (sp != null && sp.items.isNotEmpty() && sp.items.all { it.prompt.isNotBlank() })
                assertTrue("$id must have non-blank grammar reference content", hasContent)
            }
        }

        // 7. ub_11B_3 has chat stimulus & sentence builder items
        val ub11B3 = catalog.exerciseById.getValue("ub_11B_3")
        assertTrue("ub_11B_3 needs stimuli lines", ub11B3.stimuli.any { it.extraLines.isNotEmpty() || !it.body.isNullOrBlank() })
        val ub11B3Payload = ub11B3.payload as CourseExercisePayload.SentenceBuilderPayload
        assertTrue("ub_11B_3 needs items", ub11B3Payload.items.isNotEmpty())

        // 8. Contextual prompts on ub_12C_3c, kb_11B_2, kb_11B_4a, ub_11C_4c
        listOf("kb_11B_2", "kb_11B_4a", "ub_11C_4c").forEach { id ->
            val ex = catalog.exerciseById.getValue(id)
            assertTrue("$id needs non-blank instruction/items", ex.instruction.isNotBlank())
        }
        val ub12C3c = catalog.exerciseById.getValue("ub_12C_3c").payload as CourseExercisePayload.FillBlankPayload
        assertTrue(ub12C3c.items.any { "${it.promptBefore} ${it.promptAfter}".length > 15 })

        // 9. Adjective ending exercises accept both short endings and full inflected words
        val kb12A2a = catalog.exerciseById.getValue("kb_12A_2a").payload as CourseExercisePayload.FillBlankPayload
        val schickeItem = kb12A2a.items.first { it.promptBefore.contains("schick") }
        assertEquals(ItemCheckStatus.CORRECT, CourseAnswerChecker.checkTextAnswer("e", schickeItem.acceptedAnswers, false))
        assertEquals(ItemCheckStatus.CORRECT, CourseAnswerChecker.checkTextAnswer("schicke", schickeItem.acceptedAnswers, false))
        val gedaemmtenItem = kb12A2a.items.last()
        assertEquals(ItemCheckStatus.CORRECT, CourseAnswerChecker.checkTextAnswer("en", gedaemmtenItem.acceptedAnswers, false))
        assertEquals(ItemCheckStatus.CORRECT, CourseAnswerChecker.checkTextAnswer("gedämmten", gedaemmtenItem.acceptedAnswers, false))

        val ub12A3c = catalog.exerciseById.getValue("ub_12A_3c").payload as CourseExercisePayload.FillBlankPayload
        val dualAdj = ub12A3c.items.first { it.subBlanks.size >= 2 }
        assertEquals(ItemCheckStatus.CORRECT, CourseAnswerChecker.checkTextAnswer("en", dualAdj.subBlanks[0].acceptedAnswers, false))
        assertEquals(ItemCheckStatus.CORRECT, CourseAnswerChecker.checkTextAnswer("er", dualAdj.subBlanks[1].acceptedAnswers, false))

        val ub12A3d = catalog.exerciseById.getValue("ub_12A_3d").payload as CourseExercisePayload.FillBlankPayload
        assertTrue(ub12A3d.items.first().subBlanks.any { !it.exampleGiven })

        // 10. Variants on ub_12C_4c, ub_11C_4b, ub_12C_4a
        val ub12C4c = catalog.exerciseById.getValue("ub_12C_4c").payload as CourseExercisePayload.SentenceBuilderPayload
        assertTrue(ub12C4c.items.any { it.acceptedAnswers.isNotEmpty() })
        val ub11C4b = catalog.exerciseById.getValue("ub_11C_4b").payload as CourseExercisePayload.FillBlankPayload
        assertTrue(ub11C4b.items.isNotEmpty())
        val ub12C4a = catalog.exerciseById.getValue("ub_12C_4a").payload as CourseExercisePayload.FillBlankPayload
        assertTrue(ub12C4a.items.isNotEmpty())
    }
}
