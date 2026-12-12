package com.example.de_czlearn

import com.example.de_czlearn.data.VocabularyCatalog
import com.example.de_czlearn.domain.AnswerEvaluator
import com.example.de_czlearn.domain.AnswerGrade
import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerEvaluatorTest {

    private val stuhl = VocabularyCatalog.wordById.getValue("l1_stuhl")
    private val kueche = VocabularyCatalog.wordById.getValue("l1_kueche")
    private val baguette = VocabularyCatalog.wordById.getValue("l2_baguette")
    private val strassenbahn = VocabularyCatalog.wordById.getValue("l1_strassenbahn")
    private val einladen = VocabularyCatalog.wordById.getValue("l2_einladen")

    @Test
    fun acceptsPillSelectionPlusNoun() {
        val res = AnswerEvaluator.evaluateTyping(
            word = stuhl,
            typedInput = "Stuhl",
            selectedArticlePill = "der",
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, res.grade)
    }

    @Test
    fun acceptsTypedArticleWithoutPill() {
        val res = AnswerEvaluator.evaluateTyping(
            word = stuhl,
            typedInput = "der Stuhl",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, res.grade)
    }

    @Test
    fun acceptsCapitalizedArticlesAndKeyboardWhitespace() {
        val capDer = AnswerEvaluator.evaluateTyping(
            word = stuhl,
            typedInput = "Der Stuhl",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, capDer.grade)

        val nbspDer = AnswerEvaluator.evaluateTyping(
            word = stuhl,
            typedInput = "\u200BDer\u00A0Stuhl",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, nbspDer.grade)

        val capDie = AnswerEvaluator.evaluateTyping(
            word = kueche,
            typedInput = "Die Küche",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, capDie.grade)

        val mieter = VocabularyCatalog.wordById.getValue("l1_mieter")
        val femAlt = AnswerEvaluator.evaluateTyping(
            word = mieter,
            typedInput = "Die Mieterin",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, femAlt.grade)
    }

    @Test
    fun acceptsPillAndTypedArticleTogether() {
        val res = AnswerEvaluator.evaluateTyping(
            word = stuhl,
            typedInput = "der Stuhl",
            selectedArticlePill = "der",
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, res.grade)
    }

    @Test
    fun detectsWrongOrMissingArticleWhenRequired() {
        val wrongArt = AnswerEvaluator.evaluateTyping(
            word = stuhl,
            typedInput = "die Stuhl",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.WRONG_ARTICLE, wrongArt.grade)

        val missingArt = AnswerEvaluator.evaluateTyping(
            word = stuhl,
            typedInput = "Stuhl",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.WRONG_ARTICLE, missingArt.grade)
    }

    @Test
    fun disablesArticleRequirementWhenSettingIsOff() {
        val res = AnswerEvaluator.evaluateTyping(
            word = stuhl,
            typedInput = "Stuhl",
            selectedArticlePill = null,
            requireArticles = false,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, res.grade)
    }

    @Test
    fun supportsDualGenderNouns() {
        val dasRes = AnswerEvaluator.evaluateTyping(
            word = baguette,
            typedInput = "Baguette",
            selectedArticlePill = "das",
            requireArticles = true,
            strictDiacritics = false
        )
        val dieRes = AnswerEvaluator.evaluateTyping(
            word = baguette,
            typedInput = "die Baguette",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, dasRes.grade)
        assertEquals(AnswerGrade.EXACT, dieRes.grade)
    }

    @Test
    fun handlesUmlautAndEszettToleranceVsStrict() {
        val looseUmlaut = AnswerEvaluator.evaluateTyping(
            word = kueche,
            typedInput = "Kuche",
            selectedArticlePill = "die",
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.ALMOST_CORRECT, looseUmlaut.grade)

        val strictUmlaut = AnswerEvaluator.evaluateTyping(
            word = kueche,
            typedInput = "Kuche",
            selectedArticlePill = "die",
            requireArticles = true,
            strictDiacritics = true
        )
        assertEquals(AnswerGrade.WRONG, strictUmlaut.grade)

        val looseSs = AnswerEvaluator.evaluateTyping(
            word = strassenbahn,
            typedInput = "die Strassenbahn",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.ALMOST_CORRECT, looseSs.grade)
    }

    @Test
    fun evaluatesVerbsAndPhraseTokens() {
        val verbOk = AnswerEvaluator.evaluateTyping(
            word = einladen,
            typedInput = "einladen",
            selectedArticlePill = null,
            requireArticles = true,
            strictDiacritics = false
        )
        assertEquals(AnswerGrade.EXACT, verbOk.grade)

        val phraseWord = VocabularyCatalog.wordById.getValue("l2_rm_recht")
        val tokens = AnswerEvaluator.tokenizePhrase(phraseWord.german)
        val okPhrase = AnswerEvaluator.evaluatePhraseTokens(phraseWord, tokens, listOf("Sie", "haben", "recht."))
        val badPhrase = AnswerEvaluator.evaluatePhraseTokens(phraseWord, tokens, listOf("haben", "Sie", "recht."))
        assertEquals(AnswerGrade.EXACT, okPhrase.grade)
        assertEquals(AnswerGrade.WRONG, badPhrase.grade)
    }

    @Test
    fun enforcesStrictArticleAndAltWordRulesForCafeMieterKostenMoebelBad() {
        val cafe = VocabularyCatalog.wordById.getValue("l1_cafe")
        val cafeLoose = AnswerEvaluator.evaluateTyping(cafe, "das Cafe", null, requireArticles = true, strictDiacritics = false)
        assertEquals(AnswerGrade.ALMOST_CORRECT, cafeLoose.grade)

        val mieter = VocabularyCatalog.wordById.getValue("l1_mieter")
        val wrongFemArt = AnswerEvaluator.evaluateTyping(mieter, "der Mieterin", null, requireArticles = true, strictDiacritics = false)
        assertEquals(AnswerGrade.WRONG_ARTICLE, wrongFemArt.grade)

        val kosten = VocabularyCatalog.wordById.getValue("l1_kosten")
        assertEquals(
            AnswerGrade.WRONG_ARTICLE,
            AnswerEvaluator.evaluateTyping(kosten, "der Kosten", null, requireArticles = true, strictDiacritics = false).grade
        )
        assertEquals(
            AnswerGrade.EXACT,
            AnswerEvaluator.evaluateTyping(kosten, "die Kosten", null, requireArticles = true, strictDiacritics = false).grade
        )

        val moebel = VocabularyCatalog.wordById.getValue("l1_moebel")
        assertEquals(
            AnswerGrade.EXACT,
            AnswerEvaluator.evaluateTyping(moebel, "die Möbel", null, requireArticles = true, strictDiacritics = false).grade
        )

        val badezimmer = VocabularyCatalog.wordById.getValue("l1_badezimmer")
        assertEquals(
            AnswerGrade.EXACT,
            AnswerEvaluator.evaluateTyping(badezimmer, "das Bad", null, requireArticles = true, strictDiacritics = false).grade
        )
    }
}
