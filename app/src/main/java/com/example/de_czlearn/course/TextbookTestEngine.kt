package com.example.de_czlearn.course

import com.example.de_czlearn.domain.LearningEngine
import kotlin.random.Random

enum class TextbookTestPreset(
    val id: String,
    val titleCz: String,
    val subtitleCz: String,
    val questionCount: Int,
    val lessonFilter: Int?
) {
    LEKTION_11(
        id = "test_l11",
        titleCz = "Test – Lekce 11",
        subtitleCz = "Oslavy, dárky, Dativ + Akk., slovosled",
        questionCount = 18,
        lessonFilter = 11
    ),
    LEKTION_12(
        id = "test_l12",
        titleCz = "Test – Lekce 12",
        subtitleCz = "Bydlení, adjektiva, předložky, Perfektum",
        questionCount = 18,
        lessonFilter = 12
    ),
    COMBINED_FULL(
        id = "test_full",
        titleCz = "Velký souhrnný test (L11 + L12)",
        subtitleCz = "Kompletní prověrka z obou lekcí",
        questionCount = 25,
        lessonFilter = null
    ),
    LISTENING_READING(
        id = "test_listen_read",
        titleCz = "Poslechový & čtecí test",
        subtitleCz = "Reálné MP3 nahrávky a texty z učebnice",
        questionCount = 14,
        lessonFilter = null
    ),
    QUICK_MIX(
        id = "test_quick",
        titleCz = "Rychlý mix test",
        subtitleCz = "10 pestrých úloh napříč cvičeními",
        questionCount = 10,
        lessonFilter = null
    )
}

sealed class TestQuestionKind {
    data class SingleChoice(
        val options: List<McOption>,
        val correctKey: String
    ) : TestQuestionKind()

    data class MultiChoice(
        val options: List<McOption>,
        val correctKeys: Set<String>
    ) : TestQuestionKind()

    data class FillTyping(
        val promptBefore: String,
        val promptAfter: String,
        val acceptedAnswers: List<String>,
        val wordBankHints: List<String> = emptyList()
    ) : TestQuestionKind()

    data class MatchPick(
        val prompt: String,
        val choices: List<MatchChoice>,
        val correctKey: String
    ) : TestQuestionKind()

    data class ImageLabel(
        val prompt: String,
        val acceptedAnswers: List<String>,
        val chipBank: List<String> = emptyList()
    ) : TestQuestionKind()
}

data class TestQuestion(
    val uid: String,
    val sourceExerciseId: String,
    val sourceLabel: String,
    val skillCategory: String,
    val points: Int,
    val instruction: String,
    val contextText: String? = null,
    val imagePath: String? = null,
    val audioTrack: Int? = null,
    val kind: TestQuestionKind
)

sealed class UserTestAnswer {
    data class ChoiceAnswer(val selectedKeys: Set<String>) : UserTestAnswer()
    data class TextAnswer(val text: String) : UserTestAnswer()
}

data class GradedQuestionResult(
    val question: TestQuestion,
    val userAnswerDisplay: String,
    val expectedDisplay: String,
    val earnedPoints: Int,
    val maxPoints: Int,
    val status: ItemCheckStatus
)

data class SkillBreakdown(
    val skill: String,
    val earnedPoints: Int,
    val maxPoints: Int
) {
    val percent: Int
        get() = if (maxPoints == 0) 0 else ((earnedPoints * 100f) / maxPoints).toInt()
}

data class GradedTestReport(
    val totalPoints: Int,
    val maxPoints: Int,
    val percent: Int,
    val grade: Int,
    val skillBreakdown: List<SkillBreakdown>,
    val questionResults: List<GradedQuestionResult>
)

object TextbookTestEngine {

    private val nonStandaloneTestExerciseIds = setOf(
        "kb_11A_1c", "kb_11A_3b", "kb_11B_3b",
        "kb_12A_1c", "kb_12A_1d", "kb_12A_1e",
        "kb_12B_2b", "kb_12C_1b",
        "ub_11C_2a", "ub_11C_3b", "ub_11D_1a"
    )

    fun generateTest(
        preset: TextbookTestPreset,
        catalog: CourseCatalog,
        random: Random = Random.Default
    ): List<TestQuestion> {
        val scopedExercises = catalog.exercises.filter { ex ->
            (preset.lessonFilter == null || ex.lesson == preset.lessonFilter) &&
                ex.isAutoCheckable &&
                !ex.isTtsAudioFallback &&
                ex.id !in nonStandaloneTestExerciseIds
        }

        val candidates = mutableListOf<TestQuestion>()
        for (ex in scopedExercises) {
            if (preset == TextbookTestPreset.LISTENING_READING &&
                ex.audioTrackNumbers.isEmpty() &&
                ex.stimuli.none { it.type in setOf("email", "chat", "apartment_ad", "internet_listing", "cloze_passage", "advertisement") }
            ) {
                continue
            }
            candidates += extractQuestionsFromExercise(ex)
        }

        if (candidates.isEmpty()) return emptyList()

        // Balance across skill categories and avoid picking too many items from the exact same exercise
        val bySkill = candidates.groupBy { it.skillCategory }.toMutableMap()
        val selected = mutableListOf<TestQuestion>()
        val countPerExercise = mutableMapOf<String, Int>()
        val usedUids = HashSet<String>()

        val skillOrder = listOf("Gramatika", "Slovní zásoba", "Poslech", "Čtení", "Pravopis")
            .filter { bySkill.containsKey(it) }
            .ifEmpty { bySkill.keys.toList() }

        val shuffledBySkill = bySkill.mapValues { (_, list) -> list.shuffled(random) }
        val indices = skillOrder.associateWith { 0 }.toMutableMap()

        var progressMade = true
        while (selected.size < preset.questionCount && progressMade) {
            progressMade = false
            for (skill in skillOrder) {
                if (selected.size >= preset.questionCount) break
                val pool = shuffledBySkill[skill].orEmpty()
                var idx = indices[skill] ?: 0
                while (idx < pool.size) {
                    val q = pool[idx]
                    idx++
                    val exCount = countPerExercise[q.sourceExerciseId] ?: 0
                    if (q.uid !in usedUids && exCount < 2) {
                        selected += q
                        usedUids += q.uid
                        countPerExercise[q.sourceExerciseId] = exCount + 1
                        progressMade = true
                        break
                    }
                }
                indices[skill] = idx
            }
        }

        // Backfill if still short (relaxing per-exercise cap)
        if (selected.size < preset.questionCount) {
            for (q in candidates.shuffled(random)) {
                if (selected.size >= preset.questionCount) break
                if (q.uid !in usedUids) {
                    selected += q
                    usedUids += q.uid
                }
            }
        }
        return selected
    }

    private fun extractQuestionsFromExercise(ex: CourseExercise): List<TestQuestion> {
        val out = mutableListOf<TestQuestion>()
        val label = "L${ex.lesson} • ${ex.book.shortLabel} ${ex.section}${ex.exerciseNumber}"
        val audioTrack = ex.audioTrackNumbers.firstOrNull()
        val skill = classifySkill(ex)
        val contextText = buildContextText(ex)
        val defaultImage = ex.media.firstOrNull { it.necessity == "required" }?.assetPath

        when (val p = ex.payload) {
            is CourseExercisePayload.MultipleChoicePayload -> {
                val nonExampleItems = p.items.filter { !it.exampleGiven && it.correctAnswers.isNotEmpty() }
                val hasPerItemTracks = ex.audioTrackNumbers.size == p.items.size && ex.audioTrackNumbers.size > 1
                p.items.forEachIndexed { idx, item ->
                    if (!item.exampleGiven &&
                        item.correctAnswers.isNotEmpty() &&
                        item.options.isNotEmpty() &&
                        item.correctAnswers.all { ck -> item.options.any { it.key.equals(ck, ignoreCase = true) } }
                    ) {
                        val kind = if (p.isMultiSelect || item.correctAnswers.size > 1) {
                            TestQuestionKind.MultiChoice(item.options, item.correctAnswers)
                        } else {
                            TestQuestionKind.SingleChoice(item.options, item.correctAnswers.first())
                        }
                        val itemAudioTrack = if (hasPerItemTracks) ex.audioTrackNumbers[idx] else audioTrack
                        out += TestQuestion(
                            uid = "${ex.id}_mc_${item.key}",
                            sourceExerciseId = ex.id,
                            sourceLabel = label,
                            skillCategory = skill,
                            points = if (kind is TestQuestionKind.MultiChoice) 2 else 1,
                            instruction = "${ex.instruction}\n${item.prompt}".trim(),
                            contextText = contextText,
                            imagePath = item.imagePath ?: defaultImage,
                            audioTrack = itemAudioTrack,
                            kind = kind
                        )
                    }
                }
            }

            is CourseExercisePayload.FillBlankPayload -> {
                p.items.filter { !it.exampleGiven }.forEach { item ->
                    if (item.acceptedAnswers.isNotEmpty()) {
                        val prompt = listOfNotNull(item.label, item.promptBefore.takeIf { it.isNotBlank() }).joinToString("\n")
                        out += TestQuestion(
                            uid = "${ex.id}_fill_${item.key}",
                            sourceExerciseId = ex.id,
                            sourceLabel = label,
                            skillCategory = skill,
                            points = 1,
                            instruction = ex.instruction,
                            contextText = p.clozeText ?: contextText,
                            imagePath = item.imagePath ?: defaultImage,
                            audioTrack = audioTrack,
                            kind = TestQuestionKind.FillTyping(
                                promptBefore = prompt,
                                promptAfter = item.promptAfter,
                                acceptedAnswers = item.acceptedAnswers,
                                wordBankHints = p.wordBank
                            )
                        )
                    } else if (item.subBlanks.size == 1 && item.subBlanks.first().acceptedAnswers.isNotEmpty()) {
                        out += TestQuestion(
                            uid = "${ex.id}_fill_${item.key}",
                            sourceExerciseId = ex.id,
                            sourceLabel = label,
                            skillCategory = skill,
                            points = 1,
                            instruction = ex.instruction,
                            contextText = contextText,
                            imagePath = item.imagePath ?: defaultImage,
                            audioTrack = audioTrack,
                            kind = TestQuestionKind.FillTyping(
                                promptBefore = item.promptBefore,
                                promptAfter = "",
                                acceptedAnswers = item.subBlanks.first().acceptedAnswers,
                                wordBankHints = p.wordBank
                            )
                        )
                    }
                }
            }

            is CourseExercisePayload.MatchingPayload -> {
                if (!p.isOrdering) {
                    p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.forEach { item ->
                        if (p.choices.isNotEmpty() && p.choices.none { it.key.equals(item.acceptedAnswers.first(), ignoreCase = true) }) {
                            return@forEach
                        }
                        val kind = if (p.choices.isNotEmpty()) {
                            TestQuestionKind.MatchPick(
                                prompt = item.prompt,
                                choices = p.choices,
                                correctKey = item.acceptedAnswers.first()
                            )
                        } else {
                            TestQuestionKind.FillTyping(
                                promptBefore = item.prompt,
                                promptAfter = "",
                                acceptedAnswers = item.acceptedAnswers
                            )
                        }
                        out += TestQuestion(
                            uid = "${ex.id}_m_${item.key}",
                            sourceExerciseId = ex.id,
                            sourceLabel = label,
                            skillCategory = skill,
                            points = 1,
                            instruction = ex.instruction,
                            contextText = contextText,
                            imagePath = item.imagePath ?: defaultImage,
                            audioTrack = audioTrack,
                            kind = kind
                        )
                    }
                }
            }

            is CourseExercisePayload.ImageLabelingPayload -> {
                if (!p.dualFields) {
                    p.items.filter { !it.exampleGiven && it.acceptedPrimary.isNotEmpty() }.forEach { item ->
                        out += TestQuestion(
                            uid = "${ex.id}_img_${item.key}",
                            sourceExerciseId = ex.id,
                            sourceLabel = label,
                            skillCategory = skill,
                            points = 1,
                            instruction = ex.instruction,
                            contextText = contextText,
                            imagePath = item.imagePath ?: p.sharedImage?.assetPath ?: defaultImage,
                            audioTrack = audioTrack,
                            kind = TestQuestionKind.ImageLabel(
                                prompt = item.prompt,
                                acceptedAnswers = item.acceptedPrimary,
                                chipBank = p.wordBank
                            )
                        )
                    }
                }
            }

            is CourseExercisePayload.SentenceBuilderPayload -> {
                p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.forEach { item ->
                    val prefix = item.answerPrefix?.let { "$it " } ?: ""
                    out += TestQuestion(
                        uid = "${ex.id}_sb_${item.key}",
                        sourceExerciseId = ex.id,
                        sourceLabel = label,
                        skillCategory = skill,
                        points = 2,
                        instruction = ex.instruction,
                        contextText = contextText,
                        imagePath = item.imagePath ?: defaultImage,
                        audioTrack = audioTrack,
                        kind = TestQuestionKind.FillTyping(
                            promptBefore = "${item.prompt}\n$prefix".trim(),
                            promptAfter = "",
                            acceptedAnswers = item.acceptedAnswers,
                            wordBankHints = p.wordBank
                        )
                    )
                }
            }

            is CourseExercisePayload.ErrorCorrectionPayload -> {
                p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.forEach { item ->
                    val errPrompt = if (item.canBeCorrect) {
                        "Oprav chybu (pokud je věta bez chyby, napiš „richtig“): „${item.text}“"
                    } else {
                        "Oprav chybu: „${item.text}“"
                    }
                    out += TestQuestion(
                        uid = "${ex.id}_err_${item.key}",
                        sourceExerciseId = ex.id,
                        sourceLabel = label,
                        skillCategory = skill,
                        points = 1,
                        instruction = ex.instruction,
                        contextText = contextText,
                        imagePath = item.imagePath ?: defaultImage,
                        audioTrack = audioTrack,
                        kind = TestQuestionKind.FillTyping(
                            promptBefore = errPrompt,
                            promptAfter = "",
                            acceptedAnswers = item.acceptedAnswers
                        )
                    )
                }
            }

            is CourseExercisePayload.CategorizationPayload -> {
                if (p.mode == CatMode.BINARY_CHOICE || p.mode == CatMode.PICK_HEADER) {
                    p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.forEach { item ->
                        if (item.options.isEmpty() || item.acceptedAnswers.first() !in item.options) return@forEach
                        val opts = item.options.map { McOption(it, it) }
                        out += TestQuestion(
                            uid = "${ex.id}_cat_${item.key}",
                            sourceExerciseId = ex.id,
                            sourceLabel = label,
                            skillCategory = skill,
                            points = 1,
                            instruction = "${ex.instruction}\n${item.prompt}".trim(),
                            contextText = contextText,
                            audioTrack = audioTrack,
                            kind = TestQuestionKind.SingleChoice(opts, item.acceptedAnswers.first())
                        )
                    }
                }
            }

            is CourseExercisePayload.StudyPromptPayload -> {
                if (p.kind == StudyKind.READING_COMPREHENSION) {
                    p.items.filter { !it.exampleGiven && it.acceptedAnswers.isNotEmpty() }.forEach { item ->
                        out += TestQuestion(
                            uid = "${ex.id}_read_${item.key}",
                            sourceExerciseId = ex.id,
                            sourceLabel = label,
                            skillCategory = "Čtení",
                            points = 1,
                            instruction = ex.instruction,
                            contextText = contextText,
                            imagePath = item.imagePath ?: defaultImage,
                            kind = TestQuestionKind.FillTyping(
                                promptBefore = item.prompt,
                                promptAfter = "",
                                acceptedAnswers = item.acceptedAnswers
                            )
                        )
                    }
                }
            }

            is CourseExercisePayload.CrosswordPayload -> Unit
        }
        return out
    }

    private fun classifySkill(ex: CourseExercise): String {
        val text = "${ex.section} ${ex.exerciseType} ${ex.title}".lowercase()
        return when {
            ex.audioTrackNumbers.isNotEmpty() && ex.section != "Aussprache" -> "Poslech"
            "rechtschreibung" in text || "aussprache" in text -> "Pravopis"
            "reading" in text || ex.stimuli.any { it.type in setOf("email", "apartment_ad", "internet_listing") } -> "Čtení"
            "grammar" in text || "dativ" in text || "akkusativ" in text || "adjektiv" in text ||
                "präposition" in text || "perfekt" in text || "kurzform" in text ||
                ex.uiComponent == "sentence_builder" -> "Gramatika"
            else -> "Slovní zásoba"
        }
    }

    private fun buildContextText(ex: CourseExercise): String? {
        val parts = ex.stimuli.mapNotNull { st ->
            when (st.type) {
                "email", "apartment_ad", "internet_listing", "advertisement", "cloze_passage", "chat" -> {
                    listOfNotNull(
                        st.heading,
                        st.subject?.let { "Předmět: $it" },
                        st.body,
                        st.extraLines.takeIf { it.isNotEmpty() }?.joinToString("\n• ", prefix = "• ")
                    ).joinToString("\n")
                }
                else -> null
            }
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString("\n\n")
    }

    fun gradeTest(
        questions: List<TestQuestion>,
        answers: Map<String, UserTestAnswer>,
        strictDiacritics: Boolean
    ): GradedTestReport {
        val results = mutableListOf<GradedQuestionResult>()
        val skillEarned = LinkedHashMap<String, Int>()
        val skillMax = LinkedHashMap<String, Int>()

        var totalEarned = 0
        var totalMax = 0

        for (q in questions) {
            val ans = answers[q.uid]
            val maxPts = q.points
            totalMax += maxPts
            skillMax[q.skillCategory] = (skillMax[q.skillCategory] ?: 0) + maxPts

            val graded = when (val kind = q.kind) {
                is TestQuestionKind.SingleChoice -> {
                    val chosen = (ans as? UserTestAnswer.ChoiceAnswer)?.selectedKeys?.firstOrNull().orEmpty()
                    val ok = chosen.equals(kind.correctKey, ignoreCase = true)
                    val status = when {
                        chosen.isEmpty() -> ItemCheckStatus.UNANSWERED
                        ok -> ItemCheckStatus.CORRECT
                        else -> ItemCheckStatus.INCORRECT
                    }
                    val chosenLabel = kind.options.firstOrNull { it.key == chosen }?.let {
                        if (it.text == it.key) it.key else "${it.key}: ${it.text}"
                    } ?: "—"
                    val expectedLabel = kind.options.firstOrNull { it.key == kind.correctKey }?.let {
                        if (it.text == it.key) it.key else "${it.key}: ${it.text}"
                    } ?: kind.correctKey
                    GradedQuestionResult(q, chosenLabel, expectedLabel, if (ok) maxPts else 0, maxPts, status)
                }

                is TestQuestionKind.MultiChoice -> {
                    val chosen = (ans as? UserTestAnswer.ChoiceAnswer)?.selectedKeys ?: emptySet()
                    val exact = chosen == kind.correctKeys
                    val partial = !exact && chosen.isNotEmpty() &&
                        chosen.all { it in kind.correctKeys } &&
                        chosen.size >= (kind.correctKeys.size + 1) / 2
                    val pts = when {
                        exact -> maxPts
                        partial && maxPts >= 2 -> 1
                        else -> 0
                    }
                    val status = when {
                        chosen.isEmpty() -> ItemCheckStatus.UNANSWERED
                        exact -> ItemCheckStatus.CORRECT
                        partial -> ItemCheckStatus.ALMOST
                        else -> ItemCheckStatus.INCORRECT
                    }
                    val chosenStr = if (chosen.isEmpty()) "—" else chosen.sorted().joinToString(", ")
                    val expectedStr = kind.correctKeys.sorted().joinToString(", ")
                    GradedQuestionResult(q, chosenStr, expectedStr, pts, maxPts, status)
                }

                is TestQuestionKind.MatchPick -> {
                    val chosen = (ans as? UserTestAnswer.ChoiceAnswer)?.selectedKeys?.firstOrNull()
                        ?: (ans as? UserTestAnswer.TextAnswer)?.text.orEmpty()
                    val ok = chosen.equals(kind.correctKey, ignoreCase = true)
                    val status = when {
                        chosen.isBlank() -> ItemCheckStatus.UNANSWERED
                        ok -> ItemCheckStatus.CORRECT
                        else -> ItemCheckStatus.INCORRECT
                    }
                    val chosenText = kind.choices.firstOrNull { it.key == chosen }?.let {
                        if (it.text == it.key) it.key else "${it.key}: ${it.text}"
                    } ?: chosen.ifBlank { "—" }
                    val expectedText = kind.choices.firstOrNull { it.key == kind.correctKey }?.let {
                        if (it.text == it.key) it.key else "${it.key}: ${it.text}"
                    } ?: kind.correctKey
                    GradedQuestionResult(q, chosenText, expectedText, if (ok) maxPts else 0, maxPts, status)
                }

                is TestQuestionKind.FillTyping -> {
                    val text = (ans as? UserTestAnswer.TextAnswer)?.text.orEmpty()
                    val status = CourseAnswerChecker.checkTextAnswer(text, kind.acceptedAnswers, strictDiacritics)
                    val pts = if (status == ItemCheckStatus.CORRECT || status == ItemCheckStatus.ALMOST) maxPts else 0
                    GradedQuestionResult(
                        q,
                        text.ifBlank { "—" },
                        kind.acceptedAnswers.joinToString(" / "),
                        pts,
                        maxPts,
                        status
                    )
                }

                is TestQuestionKind.ImageLabel -> {
                    val text = (ans as? UserTestAnswer.TextAnswer)?.text.orEmpty()
                    val status = CourseAnswerChecker.checkTextAnswer(text, kind.acceptedAnswers, strictDiacritics)
                    val pts = if (status == ItemCheckStatus.CORRECT || status == ItemCheckStatus.ALMOST) maxPts else 0
                    GradedQuestionResult(
                        q,
                        text.ifBlank { "—" },
                        kind.acceptedAnswers.joinToString(" / "),
                        pts,
                        maxPts,
                        status
                    )
                }
            }

            totalEarned += graded.earnedPoints
            skillEarned[q.skillCategory] = (skillEarned[q.skillCategory] ?: 0) + graded.earnedPoints
            results += graded
        }

        val pct = if (totalMax == 0) 0 else ((totalEarned * 100f) / totalMax).toInt()
        val grade = LearningEngine.computeCzechGrade(totalEarned, totalMax)
        val breakdown = skillMax.keys.map { sk ->
            SkillBreakdown(
                skill = sk,
                earnedPoints = skillEarned[sk] ?: 0,
                maxPoints = skillMax[sk] ?: 0
            )
        }
        return GradedTestReport(
            totalPoints = totalEarned,
            maxPoints = totalMax,
            percent = pct,
            grade = grade,
            skillBreakdown = breakdown,
            questionResults = results
        )
    }
}
