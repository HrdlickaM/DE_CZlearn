package com.example.de_czlearn.data

import com.example.de_czlearn.model.VocabCategory
import com.example.de_czlearn.model.VocabWord

object VocabularyCatalog {
    val categories: List<VocabCategory> =
        (Lesson1Vocabulary.categories + Lesson2Vocabulary.categories).sortedBy { it.order }

    val words: List<VocabWord> = Lesson1Vocabulary.words + Lesson2Vocabulary.words

    val wordById: Map<String, VocabWord> = words.associateBy { it.id }

    val categoryById: Map<String, VocabCategory> = categories.associateBy { it.id }

    val wordsByCategory: Map<String, List<VocabWord>> = words.groupBy { it.categoryId }

    val wordsByLesson: Map<Int, List<VocabWord>> = words.groupBy { it.lessonId }

    fun lessonTitle(lessonId: Int): String = when (lessonId) {
        1 -> "Lekce 1: Bydlení a volný čas"
        2 -> "Lekce 2: Pozvání, dárky a oslavy"
        else -> "Všechny lekce"
    }
}
