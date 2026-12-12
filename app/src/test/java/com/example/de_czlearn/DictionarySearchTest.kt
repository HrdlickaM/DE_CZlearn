package com.example.de_czlearn

import com.example.de_czlearn.data.VocabularyCatalog
import com.example.de_czlearn.domain.TextNormalizer
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionarySearchTest {

    @Test
    fun findsGermanWordsWithoutUmlautsOrEszett() {
        val resKuche = TextNormalizer.searchWords(VocabularyCatalog.words, "kuche")
        assertTrue(resKuche.any { it.id == "l1_kueche" })

        val resStrassenbahn = TextNormalizer.searchWords(VocabularyCatalog.words, "strassenbahn")
        assertTrue(resStrassenbahn.any { it.id == "l1_strassenbahn" })
    }

    @Test
    fun findsCzechWordsWithoutDiacritics() {
        val resVytah = TextNormalizer.searchWords(VocabularyCatalog.words, "vytah")
        assertTrue(resVytah.any { it.id == "l1_aufzug" })

        val resNajemne = TextNormalizer.searchWords(VocabularyCatalog.words, "najemne")
        assertTrue(resNajemne.any { it.id == "l1_miete" })
    }

    @Test
    fun insertAtSelectionAdvancesCursorAfterInsertedUmlaut() {
        // User types "T" (cursor at 1), taps "ü", then types "r" -> must produce "Tür"
        val (afterUmlaut, cursorAfterUmlaut) = TextNormalizer.insertAtSelection("T", 1, 1, "ü")
        assertTrue(afterUmlaut == "Tü" && cursorAfterUmlaut == 2)

        val (afterR, cursorAfterR) = TextNormalizer.insertAtSelection(afterUmlaut, cursorAfterUmlaut, cursorAfterUmlaut, "r")
        assertTrue(afterR == "Tür" && cursorAfterR == 3)

        // Mid-word insertion & selection replacement
        val (midInsert, midCursor) = TextNormalizer.insertAtSelection("Tr", 1, 1, "ü")
        assertTrue(midInsert == "Tür" && midCursor == 2)

        val (replaced, repCursor) = TextNormalizer.insertAtSelection("Tur", 1, 2, "ü")
        assertTrue(replaced == "Tür" && repCursor == 2)
    }
}
