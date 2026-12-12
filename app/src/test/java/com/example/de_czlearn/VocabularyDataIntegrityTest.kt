package com.example.de_czlearn

import com.example.de_czlearn.data.VocabularyCatalog
import com.example.de_czlearn.model.Gender
import com.example.de_czlearn.model.WordType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabularyDataIntegrityTest {

    @Test
    fun all21CategoriesPresentAndNonEmpty() {
        assertEquals(21, VocabularyCatalog.categories.size)
        VocabularyCatalog.categories.forEach { cat ->
            val wordsInCat = VocabularyCatalog.wordsByCategory[cat.id].orEmpty()
            assertTrue("Category ${cat.id} should not be empty", wordsInCat.isNotEmpty())
        }
    }

    @Test
    fun allWordIdsAreUniqueAndFieldsValid() {
        val seenIds = HashSet<String>()
        VocabularyCatalog.words.forEach { w ->
            assertTrue("Duplicate word id: ${w.id}", seenIds.add(w.id))
            assertTrue("Empty German on ${w.id}", w.german.isNotBlank())
            assertTrue("Empty Czech on ${w.id}", w.czech.isNotBlank())
            assertTrue("Empty TTS on ${w.id}", w.ttsGerman.isNotBlank())
            assertNotNull("Unknown category ${w.categoryId}", VocabularyCatalog.categoryById[w.categoryId])
            if (w.wordType == WordType.NOUN) {
                assertTrue("Noun ${w.id} must have Gender != NONE", w.gender != Gender.NONE)
                assertNotNull("Noun ${w.id} must have an article", w.article)
            }
            w.antonymId?.let { antId ->
                assertNotNull("Broken antonymId $antId on ${w.id}", VocabularyCatalog.wordById[antId])
            }
        }
    }

    @Test
    fun bothLessonsHaveFullCoverage() {
        val l1 = VocabularyCatalog.wordsByLesson[1].orEmpty()
        val l2 = VocabularyCatalog.wordsByLesson[2].orEmpty()
        assertTrue("Lesson 1 should have >= 170 items, got ${l1.size}", l1.size >= 170)
        assertTrue("Lesson 2 should have >= 165 items, got ${l2.size}", l2.size >= 165)
    }
}
