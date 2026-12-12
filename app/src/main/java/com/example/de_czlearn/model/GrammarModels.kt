package com.example.de_czlearn.model

sealed class GrammarSection {
    data class RuleCard(
        val title: String,
        val bodyCz: String,
        val highlight: String? = null
    ) : GrammarSection()

    data class TableSection(
        val title: String,
        val headers: List<String>,
        val rows: List<List<String>>,
        val footerNote: String? = null
    ) : GrammarSection()

    data class ExampleListSection(
        val title: String,
        val examples: List<GrammarExample>
    ) : GrammarSection()

    data class ComparisonSection(
        val leftTitle: String,
        val leftItems: List<String>,
        val rightTitle: String,
        val rightItems: List<String>,
        val footerNote: String? = null
    ) : GrammarSection()
}

data class GrammarExample(
    val german: String,
    val czech: String,
    val highlightTag: String? = null
)

data class GrammarTopic(
    val id: String,
    val lessonId: Int,
    val order: Int,
    val title: String,
    val czechSubtitle: String,
    val refCode: String,
    val summaryCz: String,
    val hasPrepositionDiagram: Boolean = false,
    val sections: List<GrammarSection>
)

data class GrammarQuestion(
    val id: String,
    val topicId: String,
    val prompt: String,
    val czechHint: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationCz: String
)
