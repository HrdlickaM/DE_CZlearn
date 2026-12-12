package com.example.de_czlearn

import com.example.de_czlearn.course.CourseAnswerChecker
import com.example.de_czlearn.course.ItemCheckStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseAnswerCheckerTest {

    @Test
    fun handlesParentheticalOptionalPluralAndSlashVariants() {
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("an der Decke", listOf("(in der Mitte) an der Decke"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("in der Mitte an der Decke", listOf("(in der Mitte) an der Decke"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("der Teppich", listOf("der Teppich, -e"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("mit keinem Chef", listOf("mit einem / keinem Chef"), strictDiacritics = false)
        )
    }

    @Test
    fun handlesDiacriticsToleranceVsStrictAndGentleHints() {
        assertEquals(
            ItemCheckStatus.ALMOST,
            CourseAnswerChecker.checkTextAnswer("die Kuche", listOf("die Küche, -n"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.INCORRECT,
            CourseAnswerChecker.checkTextAnswer("die Kuche", listOf("die Küche, -n"), strictDiacritics = true)
        )

        val h1 = CourseAnswerChecker.buildGentleHint("auf der Fensterbank", 1)
        val h2 = CourseAnswerChecker.buildGentleHint("auf der Fensterbank", 2)
        assertTrue(h1.startsWith("a__ d__ F"))
        assertTrue(h2.contains("Fenst"))
    }

    @Test
    fun handlesContractionsZeroArticleAbbreviationsAndEllipses() {
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("vor das Bett", listOf("vor das / vors Bett"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("vors Bett", listOf("vor das / vors Bett"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("mit Kollegen", listOf("mit Ø / keinen Kollegen"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("mit keinen Kollegen", listOf("mit Ø / keinen Kollegen"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("hab", listOf("hab = ich habe / n = ein"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("ich habe", listOf("hab = ich habe / n = ein"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("ein", listOf("hab = ich habe / n = ein"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.CORRECT,
            CourseAnswerChecker.checkTextAnswer("ich kann ihn nicht", listOf("... ich kann ihn nicht ..."), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.ALMOST,
            CourseAnswerChecker.checkTextAnswer("das Cafe", listOf("das Café"), strictDiacritics = false)
        )
        assertEquals(
            ItemCheckStatus.INCORRECT,
            CourseAnswerChecker.checkTextAnswer("das Cafe", listOf("das Café"), strictDiacritics = true)
        )
    }
}
