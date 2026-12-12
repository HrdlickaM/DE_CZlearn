package com.example.de_czlearn

import com.example.de_czlearn.data.GrammarCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrammarCatalogTest {

    @Test
    fun all8GrammarTopicsAndQuestionsAreValid() {
        assertEquals(8, GrammarCatalog.topics.size)
        val seenQIds = HashSet<String>()

        GrammarCatalog.topics.forEach { topic ->
            assertTrue("Topic ${topic.id} must have sections", topic.sections.isNotEmpty())
            val qs = GrammarCatalog.questionsByTopic[topic.id].orEmpty()
            assertTrue("Topic ${topic.id} should have >= 10 questions, got ${qs.size}", qs.size >= 10)
        }

        GrammarCatalog.questions.forEach { q ->
            assertTrue("Duplicate grammar question id: ${q.id}", seenQIds.add(q.id))
            assertTrue("Question ${q.id} unknown topicId ${q.topicId}", q.topicId in GrammarCatalog.topicById)
            assertTrue("Question ${q.id} options size >= 3", q.options.size >= 3)
            assertTrue("Question ${q.id} valid correctIndex", q.correctIndex in q.options.indices)
            assertTrue("Question ${q.id} non-empty explanation", q.explanationCz.isNotBlank())
            val blankCount = q.prompt.split("___").size - 1
            assertTrue("Question ${q.id} should have at most 1 ___ blank, got $blankCount", blankCount <= 1)
        }
    }
}
