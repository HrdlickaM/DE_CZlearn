package com.example.de_czlearn.course

enum class BookType(val key: String, val labelCz: String, val shortLabel: String) {
    KURSBUCH("kursbuch", "Učebnice (KB)", "KB"),
    UEBUNGSBUCH("uebungsbuch", "Pracovní sešit (ÜB)", "ÜB")
}

data class CourseMedia(
    val imageId: String,
    val assetPath: String,
    val description: String,
    val necessity: String
)

data class AudioTranscript(
    val trackNumber: Int,
    val title: String,
    val lines: List<String>
)

data class CourseStimulus(
    val type: String,
    val title: String? = null,
    val heading: String? = null,
    val from: String? = null,
    val to: String? = null,
    val subject: String? = null,
    val body: String? = null,
    val contact: String? = null,
    val extraLines: List<String> = emptyList()
)

// =========================================================================
// Normalized Interactive Payloads (covers all 135 exercises cleanly)
// =========================================================================

sealed class CourseExercisePayload {

    data class MultipleChoicePayload(
        val items: List<McItem>,
        val isMultiSelect: Boolean
    ) : CourseExercisePayload()

    data class FillBlankPayload(
        val items: List<FillItem>,
        val wordBank: List<String>,
        val clozeText: String? = null,
        val tableHeaders: List<String> = emptyList()
    ) : CourseExercisePayload()

    data class MatchingPayload(
        val items: List<MatchItem>,
        val choices: List<MatchChoice>,
        val isOrdering: Boolean = false,
        val isFreeTyping: Boolean = false
    ) : CourseExercisePayload()

    data class ImageLabelingPayload(
        val sharedImage: CourseMedia?,
        val items: List<ImageLabelItem>,
        val wordBank: List<String>,
        val dualFields: Boolean = false,
        val columnLabels: Pair<String, String> = "Wohin?" to "Wo?"
    ) : CourseExercisePayload()

    data class CategorizationPayload(
        val mode: CatMode,
        val items: List<CatItem>,
        val categories: List<String>,
        val wordPool: List<String>
    ) : CourseExercisePayload()

    data class SentenceBuilderPayload(
        val items: List<SentenceItem>,
        val wordBank: List<String>
    ) : CourseExercisePayload()

    data class ErrorCorrectionPayload(
        val items: List<ErrorItem>
    ) : CourseExercisePayload()

    data class CrosswordPayload(
        val solutionColumn: Int,
        val solutionWord: String,
        val rows: List<CrosswordRow>
    ) : CourseExercisePayload()

    data class StudyPromptPayload(
        val kind: StudyKind,
        val items: List<StudyPromptItem>,
        val modelAnswer: String? = null
    ) : CourseExercisePayload()
}

data class McOption(
    val key: String,
    val text: String,
    val imagePath: String? = null
)

data class McItem(
    val key: String,
    val prompt: String,
    val imagePath: String? = null,
    val options: List<McOption>,
    val exampleGiven: Boolean = false,
    val exampleAnswers: Set<String> = emptySet(),
    val correctAnswers: Set<String> = emptySet()
)

data class SubBlank(
    val label: String? = null,
    val acceptedAnswers: List<String>,
    val exampleGiven: Boolean = false,
    val exampleAnswer: String? = null
)

data class FillItem(
    val key: String,
    val label: String? = null,
    val speaker: String? = null,
    val promptBefore: String,
    val promptAfter: String = "",
    val imagePath: String? = null,
    val exampleGiven: Boolean = false,
    val exampleAnswer: String? = null,
    val acceptedAnswers: List<String> = emptyList(),
    val subBlanks: List<SubBlank> = emptyList()
)

data class MatchChoice(
    val key: String,
    val text: String,
    val imagePath: String? = null
)

data class MatchItem(
    val key: String,
    val prompt: String,
    val imagePath: String? = null,
    val exampleGiven: Boolean = false,
    val exampleAnswer: String? = null,
    val acceptedAnswers: List<String> = emptyList()
)

data class ImageLabelItem(
    val key: String,
    val prompt: String,
    val imagePath: String? = null,
    val exampleGiven: Boolean = false,
    val examplePrimary: String? = null,
    val exampleSecondary: String? = null,
    val acceptedPrimary: List<String> = emptyList(),
    val acceptedSecondary: List<String> = emptyList()
)

enum class CatMode {
    HIGHLIGHT_WORDS,
    ASSIGN_BUCKET,
    PICK_HEADER,
    BINARY_CHOICE
}

data class CatItem(
    val key: String,
    val prompt: String,
    val options: List<String> = emptyList(),
    val exampleGiven: Boolean = false,
    val exampleAnswer: String? = null,
    val acceptedAnswers: List<String> = emptyList()
)

data class SentenceItem(
    val key: String,
    val prompt: String,
    val answerPrefix: String? = null,
    val imagePath: String? = null,
    val exampleGiven: Boolean = false,
    val exampleAnswer: String? = null,
    val acceptedAnswers: List<String> = emptyList()
)

data class ErrorItem(
    val key: String,
    val text: String,
    val highlightedError: String? = null,
    val imagePath: String? = null,
    val canBeCorrect: Boolean = false,
    val exampleGiven: Boolean = false,
    val exampleAnswer: String? = null,
    val acceptedAnswers: List<String> = emptyList()
)

data class CrosswordRow(
    val number: Int,
    val clue: String,
    val startCol: Int,
    val length: Int,
    val solutionCharIndex: Int,
    val prefilled: Map<Int, String>,
    val exampleGiven: Boolean,
    val answer: String
)

enum class StudyKind {
    READING_COMPREHENSION,
    LISTENING_PRONUNCIATION,
    WRITING_PROMPT,
    SPEAKING_ROLEPLAY,
    GRAMMAR_REFERENCE
}

data class StudyPromptItem(
    val key: String,
    val title: String,
    val prompt: String,
    val imagePath: String? = null,
    val exampleGiven: Boolean = false,
    val exampleAnswer: String? = null,
    val acceptedAnswers: List<String> = emptyList()
)

// =========================================================================
// Exercise, Section & Catalog containers + DB Persistence models
// =========================================================================

data class CourseExercise(
    val id: String,
    val lesson: Int,
    val book: BookType,
    val section: String,
    val sectionTitle: String,
    val pageBook: Int,
    val exerciseNumber: String,
    val title: String,
    val instruction: String,
    val crossRef: String?,
    val audioTrackRaw: String?,
    val audioTrackNumbers: List<Int>,
    val isTtsAudioFallback: Boolean,
    val uiComponent: String,
    val exerciseType: String,
    val stimuli: List<CourseStimulus>,
    val wordBank: List<String>,
    val struckWordBank: Set<String>,
    val media: List<CourseMedia>,
    val grammarBoxText: String?,
    val redemittelBoxLines: List<String>,
    val hasOfficialKey: Boolean,
    val payload: CourseExercisePayload
) {
    val isAutoCheckable: Boolean
        get() = when (payload) {
            is CourseExercisePayload.MultipleChoicePayload -> payload.items.any { !it.exampleGiven && it.correctAnswers.isNotEmpty() }
            is CourseExercisePayload.FillBlankPayload -> payload.items.any { item ->
                (!item.exampleGiven && item.acceptedAnswers.isNotEmpty()) ||
                    item.subBlanks.any { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }
            }
            is CourseExercisePayload.MatchingPayload -> payload.items.any { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }
            is CourseExercisePayload.ImageLabelingPayload -> payload.items.any { !it.exampleGiven && it.acceptedPrimary.isNotEmpty() }
            is CourseExercisePayload.CategorizationPayload -> when (payload.mode) {
                CatMode.ASSIGN_BUCKET -> payload.items.any { it.acceptedAnswers.isNotEmpty() }
                else -> payload.items.any { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }
            }
            is CourseExercisePayload.SentenceBuilderPayload -> payload.items.any { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }
            is CourseExercisePayload.ErrorCorrectionPayload -> payload.items.any { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }
            is CourseExercisePayload.CrosswordPayload -> payload.rows.any { !it.exampleGiven && it.answer.isNotBlank() }
            is CourseExercisePayload.StudyPromptPayload -> payload.items.any { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }
        }
}

data class CourseSection(
    val id: String,
    val lesson: Int,
    val book: BookType,
    val code: String,
    val title: String,
    val learningGoals: String?,
    val exercises: List<CourseExercise>
)

data class CourseCatalog(
    val sections: List<CourseSection>,
    val exercises: List<CourseExercise>,
    val exerciseById: Map<String, CourseExercise>,
    val mediaById: Map<String, CourseMedia>,
    val transcriptsByTrack: Map<Int, AudioTranscript>
)

data class ExerciseProgress(
    val exerciseId: String,
    val completed: Boolean,
    val bestScore: Int,
    val maxScore: Int,
    val attempts: Int,
    val lastPracticedAt: Long
) {
    val percent: Int
        get() = if (maxScore <= 0) (if (completed) 100 else 0) else ((bestScore * 100f) / maxScore).toInt().coerceIn(0, 100)
}

data class TextbookTestResult(
    val id: Long = 0L,
    val testId: String,
    val title: String,
    val score: Int,
    val maxScore: Int,
    val grade: Int,
    val completedAt: Long
) {
    val percent: Int
        get() = if (maxScore <= 0) 0 else ((score * 100f) / maxScore).toInt().coerceIn(0, 100)
}
