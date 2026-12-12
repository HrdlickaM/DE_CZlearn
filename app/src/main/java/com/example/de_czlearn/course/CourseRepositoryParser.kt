package com.example.de_czlearn.course

import android.content.Context
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.InputStreamReader

object CourseRepositoryParser {

    fun loadFromAndroidAssets(context: Context): CourseCatalog {
        val courseJson = context.assets.open("course/course_lektion_11_12.json")
            .use { InputStreamReader(it, Charsets.UTF_8).readText() }
        val transcriptsJson = context.assets.open("course/audio_transcripts.json")
            .use { InputStreamReader(it, Charsets.UTF_8).readText() }
        val kbAnswersJson = context.assets.open("course/kursbuch_answers.json")
            .use { InputStreamReader(it, Charsets.UTF_8).readText() }
        return parse(courseJson, transcriptsJson, kbAnswersJson)
    }

    fun parse(
        courseJson: String,
        transcriptsJson: String,
        kursbuchAnswersJson: String
    ): CourseCatalog {
        val root = JsonParser.parseString(courseJson).asJsonObject
        val transcriptsObj = JsonParser.parseString(transcriptsJson).asJsonObject
        val kbAnswersObj = JsonParser.parseString(kursbuchAnswersJson).asJsonObject

        val transcriptsMap = LinkedHashMap<Int, AudioTranscript>()
        for ((k, v) in transcriptsObj.entrySet()) {
            val num = k.toIntOrNull() ?: continue
            val obj = v.asJsonObject
            val title = obj.str("title") ?: "Hörtext $num"
            val lines = obj.arr("lines")?.mapNotNull { it.asStringOrNull() } ?: emptyList()
            transcriptsMap[num] = AudioTranscript(num, title, lines)
        }

        // First pass: collect all media & raw exercises by id for cross-exercise & shared media references
        val mediaById = LinkedHashMap<String, CourseMedia>()
        val rawExercisesById = LinkedHashMap<String, JsonObject>()
        val lessonsArr = root.arr("lessons") ?: JsonArray()
        for (lesEl in lessonsArr) {
            val lesObj = lesEl.asJsonObject
            for (bookKey in listOf("kursbuch", "uebungsbuch")) {
                val bookObj = lesObj.obj(bookKey) ?: continue
                for (secEl in bookObj.arr("sections") ?: JsonArray()) {
                    val secObj = secEl.asJsonObject
                    for (exEl in secObj.arr("exercises") ?: JsonArray()) {
                        val exObj = exEl.asJsonObject
                        exObj.str("id")?.let { rawExercisesById[it] = exObj }
                        for (mEl in exObj.arr("media_needed") ?: JsonArray()) {
                            val m = parseMedia(mEl.asJsonObject)
                            mediaById[m.imageId] = m
                        }
                    }
                }
            }
        }

        val allSections = mutableListOf<CourseSection>()
        val allExercises = mutableListOf<CourseExercise>()

        for (lesEl in lessonsArr) {
            val lesObj = lesEl.asJsonObject
            val lessonNum = lesObj.int("lesson") ?: 11
            for (bookType in listOf(BookType.KURSBUCH, BookType.UEBUNGSBUCH)) {
                val bookObj = lesObj.obj(bookType.key) ?: continue
                for (secEl in bookObj.arr("sections") ?: JsonArray()) {
                    val secObj = secEl.asJsonObject
                    val secCode = secObj.str("section") ?: ""
                    val secTitle = secObj.str("title") ?: secCode
                    val goals = secObj.str("learning_goals")
                    val secExercises = mutableListOf<CourseExercise>()

                    for (exEl in secObj.arr("exercises") ?: JsonArray()) {
                        val exObj = exEl.asJsonObject
                        val parsedEx = parseExercise(
                            exObj = exObj,
                            lessonNum = lessonNum,
                            bookType = bookType,
                            secCode = secCode,
                            secTitle = secTitle,
                            mediaById = mediaById,
                            rawExercisesById = rawExercisesById,
                            kbAnswersObj = kbAnswersObj
                        )
                        secExercises += parsedEx
                        allExercises += parsedEx
                    }

                    allSections += CourseSection(
                        id = "L${lessonNum}_${bookType.key}_$secCode",
                        lesson = lessonNum,
                        book = bookType,
                        code = secCode,
                        title = secTitle,
                        learningGoals = goals,
                        exercises = secExercises
                    )
                }
            }
        }

        return CourseCatalog(
            sections = allSections,
            exercises = allExercises,
            exerciseById = allExercises.associateBy { it.id },
            mediaById = mediaById,
            transcriptsByTrack = transcriptsMap
        )
    }

    private fun parseMedia(obj: JsonObject): CourseMedia {
        val rawFile = obj.str("file").orEmpty()
        val normalizedPath = rawFile.removePrefix("assets/")
        return CourseMedia(
            imageId = obj.str("image_id").orEmpty(),
            assetPath = normalizedPath,
            description = obj.str("description").orEmpty(),
            necessity = obj.str("necessity") ?: "contextual"
        )
    }

    private fun parseExercise(
        exObj: JsonObject,
        lessonNum: Int,
        bookType: BookType,
        secCode: String,
        secTitle: String,
        mediaById: Map<String, CourseMedia>,
        rawExercisesById: Map<String, JsonObject>,
        kbAnswersObj: JsonObject
    ): CourseExercise {
        val id = exObj.str("id").orEmpty()
        val audioRaw = exObj.str("audio_track")
        val (tracks, isTtsFallback) = parseAudioTracks(audioRaw)

        val mediaList = mutableListOf<CourseMedia>()
        for (mEl in exObj.arr("media_needed") ?: JsonArray()) {
            mediaList += parseMedia(mEl.asJsonObject)
        }
        for (sharedIdEl in exObj.arr("shared_media_ids") ?: JsonArray()) {
            val sharedId = sharedIdEl.asStringOrNull() ?: continue
            mediaById[sharedId]?.let { if (mediaList.none { m -> m.imageId == it.imageId }) mediaList += it }
        }

        val wordBank = parseWordBank(exObj.get("word_bank"))
        val struck = exObj.arr("word_bank_struck_through")
            ?.mapNotNull { it.asStringOrNull() }?.toSet() ?: emptySet()

        val stimuli = parseStimuli(exObj.arr("stimuli"))
        val grammarBoxText = parseGrammarBoxText(exObj.get("grammar_box"))
        val redemittelLines = parseRedemittelBox(exObj.get("redemittel_box"))

        // Merge official_answers with curated kursbuch_answers if official_answers is absent
        val answersEl: JsonElement? = exObj.get("official_answers")?.takeIf { !it.isJsonNull }
            ?: kbAnswersObj.get(id)?.takeIf { !it.isJsonNull }

        val uiComp = exObj.str("ui_component") ?: "study"
        val exType = exObj.str("exercise_type") ?: uiComp

        val payload = buildPayload(
            id = id,
            uiComp = uiComp,
            exType = exType,
            exObj = exObj,
            wordBank = wordBank,
            mediaList = mediaList,
            mediaById = mediaById,
            rawExercisesById = rawExercisesById,
            stimuli = stimuli,
            grammarBoxText = grammarBoxText,
            answersEl = answersEl
        )

        return CourseExercise(
            id = id,
            lesson = lessonNum,
            book = bookType,
            section = secCode,
            sectionTitle = secTitle,
            pageBook = exObj.int("page_book") ?: 0,
            exerciseNumber = exObj.str("exercise_number").orEmpty(),
            title = exObj.str("title").orEmpty(),
            instruction = exObj.str("instruction").orEmpty(),
            crossRef = exObj.str("cross_ref"),
            audioTrackRaw = audioRaw,
            audioTrackNumbers = tracks,
            isTtsAudioFallback = isTtsFallback,
            uiComponent = uiComp,
            exerciseType = exType,
            stimuli = stimuli,
            wordBank = wordBank,
            struckWordBank = struck,
            media = mediaList,
            grammarBoxText = grammarBoxText,
            redemittelBoxLines = redemittelLines,
            hasOfficialKey = answersEl != null || id == "kb_12A_1e",
            payload = payload
        )
    }

    fun parseAudioTracks(raw: String?): Pair<List<Int>, Boolean> {
        if (raw.isNullOrBlank()) return emptyList<Int>() to false
        val parts = raw.split("|")
        val cd = parts.getOrNull(0)?.trim()?.toIntOrNull()
        val trackSpec = parts.getOrNull(1)?.trim() ?: return emptyList<Int>() to false
        if (cd == 4) {
            // CD 4 tracks (4|43, 4|44, 4|45) are Übungsbuch tracks not in poslech CD1; use German TTS fallback
            return emptyList<Int>() to true
        }
        val rangeParts = trackSpec.split("–", "-")
        return if (rangeParts.size == 2) {
            val start = rangeParts[0].trim().toIntOrNull()
            val end = rangeParts[1].trim().toIntOrNull()
            if (start != null && end != null && start in 1..23 && end in 1..23 && end >= start) {
                (start..end).toList() to false
            } else {
                emptyList<Int>() to false
            }
        } else {
            val single = trackSpec.toIntOrNull()
            if (single != null && single in 1..23) listOf(single) to false else emptyList<Int>() to false
        }
    }

    private fun parseWordBank(el: JsonElement?): List<String> {
        if (el == null || !el.isJsonArray) return emptyList()
        return el.asJsonArray.mapNotNull { entry ->
            when {
                entry.isJsonPrimitive -> entry.asString
                entry.isJsonObject -> entry.asJsonObject.str("word") ?: entry.asJsonObject.str("text")
                else -> null
            }
        }
    }

    private fun parseStimuli(arr: JsonArray?): List<CourseStimulus> {
        if (arr == null) return emptyList()
        val out = mutableListOf<CourseStimulus>()
        for (el in arr) {
            if (!el.isJsonObject) continue
            val obj = el.asJsonObject
            val type = obj.str("type") ?: "info"
            val extra = mutableListOf<String>()

            obj.arr("bullet_points")?.forEach { it.asStringOrNull()?.let(extra::add) }
            obj.arr("labels")?.forEach { it.asStringOrNull()?.let(extra::add) }
            obj.arr("points")?.forEach { it.asStringOrNull()?.let(extra::add) }
            obj.arr("items")?.forEach { it.asStringOrNull()?.let(extra::add) }
            obj.arr("prepositions")?.forEach { it.asStringOrNull()?.let(extra::add) }
            obj.arr("rules")?.forEach { it.asStringOrNull()?.let(extra::add) }

            obj.arr("messages")?.forEach { msgEl ->
                if (msgEl.isJsonObject) {
                    val m = msgEl.asJsonObject
                    val sp = m.str("speaker").orEmpty()
                    val txt = m.str("text").orEmpty()
                    val line = if (sp.isNotBlank()) "$sp: $txt" else txt
                    if (line.isNotBlank()) extra += line
                }
            }

            obj.arr("columns")?.forEach { col ->
                when {
                    col.isJsonPrimitive -> extra += col.asString
                    col.isJsonObject -> {
                        val cObj = col.asJsonObject
                        val h = cObj.str("heading").orEmpty()
                        val parts = mutableListOf<String>()
                        cObj.str("rule")?.let(parts::add)
                        cObj.str("prepositions")?.let(parts::add)
                        cObj.str("contractions")?.let(parts::add)
                        cObj.arr("rows")?.forEach { it.asStringOrNull()?.let(parts::add) }
                        cObj.arr("examples")?.forEach { it.asStringOrNull()?.let(parts::add) }
                        if (h.isNotBlank() && parts.isNotEmpty()) {
                            extra += "$h:\n  " + parts.joinToString("\n  ")
                        } else if (h.isNotBlank()) {
                            extra += h
                        } else if (parts.isNotEmpty()) {
                            extra += parts.joinToString("\n")
                        }
                    }
                }
            }

            obj.arr("rows")?.forEach { rowEl ->
                if (rowEl.isJsonObject) {
                    val rObj = rowEl.asJsonObject
                    val cells = rObj.entrySet().mapNotNull { (k, v) ->
                        v.asStringOrNull()?.replace("\n", " ")?.let { "$k: $it" }
                    }
                    if (cells.isNotEmpty()) extra += cells.joinToString(" | ")
                }
            }

            obj.arr("data")?.forEach { dEl ->
                if (dEl.isJsonObject) {
                    val d = dEl.asJsonObject
                    val lbl = d.str("label").orEmpty()
                    val pct = d.int("percent")
                    if (lbl.isNotBlank()) {
                        extra += if (pct != null) "$lbl: $pct%" else lbl
                    }
                }
            }

            val phonemeExample = obj.str("phoneme")?.let { ph ->
                val exW = obj.str("example").orEmpty()
                if (exW.isNotBlank()) "$ph – např. „$exW“" else ph
            }
            val body = obj.str("body")
                ?: obj.str("text")
                ?: obj.str("note")
                ?: phonemeExample
                ?: obj.str("closing_signature")?.let { "Podpis: $it" }

            out += CourseStimulus(
                type = type,
                title = obj.str("title"),
                heading = obj.str("heading") ?: obj.str("role"),
                from = obj.str("from"),
                to = obj.str("to"),
                subject = obj.str("subject"),
                body = body,
                contact = obj.str("contact") ?: obj.str("source"),
                extraLines = extra
            )
        }
        return out
    }

    private fun parseGrammarBoxText(el: JsonElement?): String? {
        if (el == null || el.isJsonNull || !el.isJsonObject) return null
        val obj = el.asJsonObject
        val sb = StringBuilder()
        obj.str("title")?.let { sb.appendLine(it) }
        obj.str("text")?.let { sb.appendLine(it) }
        obj.arr("rules")?.forEach { r ->
            r.asStringOrNull()?.let { sb.appendLine("• $it") }
        }
        obj.obj("table")?.let { tbl ->
            tbl.arr("columns")?.let { cols ->
                val colNames = cols.mapNotNull { it.asStringOrNull() }
                if (colNames.isNotEmpty()) sb.appendLine(colNames.joinToString(" | "))
            }
            tbl.arr("rows")?.forEach { rowEl ->
                if (!rowEl.isJsonObject) return@forEach
                val rObj = rowEl.asJsonObject
                val rowLabel = rObj.str("case") ?: rObj.str("label") ?: ""
                val vals = rObj.arr("values")?.mapNotNull { it.asStringOrNull() }
                val cells = rObj.arr("cells")?.mapNotNull { cEl ->
                    cEl.asJsonObjectOrNull()?.str("text")
                }
                val content = (vals ?: cells).orEmpty().joinToString(" / ")
                if (rowLabel.isNotBlank() || content.isNotBlank()) {
                    sb.appendLine(if (rowLabel.isNotBlank()) "$rowLabel: $content" else content)
                }
            }
        }
        return sb.toString().trim().takeIf { it.isNotEmpty() }
    }

    private fun parseRedemittelBox(el: JsonElement?): List<String> {
        if (el == null || el.isJsonNull) return emptyList()
        val lines = mutableListOf<String>()
        when {
            el.isJsonArray -> el.asJsonArray.forEach { it.asStringOrNull()?.let { s -> lines += s } }
            el.isJsonObject -> {
                val obj = el.asJsonObject
                obj.str("title")?.let { lines += it }
                obj.arr("phrases")?.forEach { it.asStringOrNull()?.let { s -> lines += s } }
                obj.arr("items")?.forEach { item ->
                    if (item.isJsonPrimitive) lines += item.asString
                    else if (item.isJsonObject) {
                        val text = item.asJsonObject.str("text") ?: item.asJsonObject.str("phrase")
                        if (!text.isNullOrBlank()) lines += text
                    }
                }
                obj.arr("groups")?.forEach { grpEl ->
                    val grp = grpEl.asJsonObjectOrNull() ?: return@forEach
                    grp.str("label")?.let { lines += "$it:" }
                    grp.arr("phrases")?.forEach { it.asStringOrNull()?.let { s -> lines += "  • $s" } }
                }
                obj.arr("dialogue_guide")?.forEach { stepEl ->
                    val step = stepEl.asJsonObjectOrNull() ?: return@forEach
                    val sp = step.str("speaker").orEmpty()
                    val txt = step.str("text").orEmpty()
                    val formatted = if (sp.isNotBlank()) "$sp: $txt" else txt
                    if (formatted.isNotBlank()) lines += formatted
                }
                for ((k, v) in obj.entrySet()) {
                    if (k !in setOf("title", "phrases", "items", "groups", "dialogue_guide") && v.isJsonArray) {
                        if (k != "lines") lines += "$k:"
                        v.asJsonArray.forEach { it.asStringOrNull()?.let { s -> lines += s } }
                    }
                }
            }
        }
        return lines
    }

    // =========================================================================
    // Payload Builders
    // =========================================================================

    private fun buildPayload(
        id: String,
        uiComp: String,
        exType: String,
        exObj: JsonObject,
        wordBank: List<String>,
        mediaList: List<CourseMedia>,
        mediaById: Map<String, CourseMedia>,
        rawExercisesById: Map<String, JsonObject>,
        stimuli: List<CourseStimulus>,
        grammarBoxText: String?,
        answersEl: JsonElement?
    ): CourseExercisePayload {
        // Special handling for kb_12A_1e (listening correction of 1d's apartment info)
        if (id == "kb_12A_1e") {
            return CourseExercisePayload.ErrorCorrectionPayload(
                items = listOf(
                    ErrorItem("1", "4. OG", highlightedError = "4. OG", acceptedAnswers = listOf("2. OG", "2. Obergeschoss", "im zweiten Obergeschoss")),
                    ErrorItem("2", "Wohnfläche: 64 m²", highlightedError = "64 m²", acceptedAnswers = listOf("59 m²", "59 Quadratmeter", "59")),
                    ErrorItem("3", "KM: 580,- €", highlightedError = "580", acceptedAnswers = listOf("539", "539 €", "539 Euro")),
                    ErrorItem("4", "195,- € NK", highlightedError = "195", acceptedAnswers = listOf("180", "180 €", "180 Euro")),
                    ErrorItem("5", "sonniger Süd-Balkon", highlightedError = "Süd-Balkon", acceptedAnswers = listOf("West-Balkon", "nach Westen", "Westen", "Balkon nach Westen"))
                )
            )
        }

        return when (uiComp) {
            "multiple_choice" -> buildMultipleChoice(exObj, mediaById, answersEl)
            "fill_in_blank" -> buildFillInBlank(exObj, wordBank, rawExercisesById, stimuli, answersEl)
            "matching" -> buildMatching(exObj, mediaById, answersEl)
            "image_labeling" -> buildImageLabeling(id, exObj, wordBank, mediaList, mediaById, answersEl)
            "categorization" -> buildCategorization(id, exObj, wordBank, answersEl)
            "sentence_builder" -> buildSentenceBuilder(id, exObj, wordBank, mediaById, rawExercisesById, answersEl)
            "error_correction" -> buildErrorCorrection(exObj, mediaById, answersEl)
            "crossword" -> buildCrossword(exObj, answersEl)
            else -> buildStudyPrompt(uiComp, exObj, mediaList, mediaById, grammarBoxText, answersEl)
        }
    }

    private fun buildMultipleChoice(
        exObj: JsonObject,
        mediaById: Map<String, CourseMedia>,
        answersEl: JsonElement?
    ): CourseExercisePayload.MultipleChoicePayload {
        val rawItems = exObj.arr("items") ?: JsonArray()
        val ansObj = answersEl?.asJsonObjectOrNull()
        val multiSelectedSet = ansObj?.arr("selected")?.mapNotNull { it.asStringOrNull() }?.toSet()
        val regelnArr = ansObj?.arr("regeln")?.mapNotNull { it.asStringOrNull() }

        // Handle checkbox_selection where each item IS an option (e.g. kb_11A_2a, kb_11B_1c, kb_11B_1d)
        val isSingleChecklist = rawItems.size() > 0 && rawItems.all { el ->
            val obj = el.asJsonObject
            !obj.has("options") && (obj.has("label") || obj.has("image_id") || obj.has("text"))
        }

        if (isSingleChecklist) {
            val options = mutableListOf<McOption>()
            val exampleSet = mutableSetOf<String>()
            for ((idx, el) in rawItems.withIndex()) {
                val obj = el.asJsonObject
                val key = obj.str("position") ?: obj.str("number") ?: obj.str("label") ?: "${idx + 1}"
                val text = obj.str("text") ?: obj.str("label") ?: "Foto $key"
                val imgPath = obj.str("image_id")?.let { mediaById[it]?.assetPath }
                options += McOption(key, text, imgPath)
                if (obj.bool("example_given") == true || obj.bool("example_checked") == true) {
                    exampleSet += key
                }
            }
            val correct = (multiSelectedSet ?: emptySet()) + exampleSet
            return CourseExercisePayload.MultipleChoicePayload(
                items = listOf(
                    McItem(
                        key = "selected",
                        prompt = "Vyber všechny správné možnosti:",
                        options = options,
                        exampleGiven = false,
                        exampleAnswers = exampleSet,
                        correctAnswers = correct
                    )
                ),
                isMultiSelect = true
            )
        }

        val isMulti = exObj.str("exercise_type") == "multi_select"
        val items = mutableListOf<McItem>()
        for ((idx, el) in rawItems.withIndex()) {
            val obj = el.asJsonObject
            val key = obj.str("number") ?: "${idx + 1}"
            val prompt = listOfNotNull(
                obj.str("verb")?.let { "Sloveso: $it" },
                obj.str("speaker"),
                obj.str("prompt"),
                obj.str("sentence"),
                obj.str("text"),
                obj.str("word"),
                obj.str("sentence_before")?.let { "$it ___ ${obj.str("sentence_after").orEmpty()}".trim() },
                obj.str("question")
            ).firstOrNull { it.isNotBlank() } ?: "Otázka $key"

            val opts = mutableListOf<McOption>()
            val exAnswers = mutableSetOf<String>()
            for (optEl in obj.arr("options") ?: JsonArray()) {
                if (optEl.isJsonPrimitive) {
                    val v = optEl.asString
                    opts += McOption(v, v)
                } else if (optEl.isJsonObject) {
                    val o = optEl.asJsonObject
                    val ok = o.str("label") ?: o.str("letter") ?: o.str("key") ?: o.str("text") ?: ""
                    val ot = o.str("text") ?: if (o.has("image_id")) "Obrázek $ok" else ok
                    val img = o.str("image_id")?.let { mediaById[it]?.assetPath }
                    opts += McOption(ok, ot, img)
                    if (o.bool("checked_example") == true) exAnswers += ok
                }
            }
            if (opts.isEmpty()) {
                val adStimuli = (exObj.arr("stimuli") ?: JsonArray())
                    .mapNotNull { it.asJsonObjectOrNull() }
                    .filter { it.str("type") == "advertisement" }
                adStimuli.forEachIndexed { adIdx, ad ->
                    val adKey = "${adIdx + 1}"
                    val adTitle = ad.str("heading") ?: "Inzerát $adKey"
                    val adImg = ad.str("image_id")?.let { mediaById[it]?.assetPath }
                    opts += McOption(adKey, adTitle, adImg)
                }
            }
            obj.str("example_answer")?.let { exAnswers += it }
            obj.str("checked_example")?.let { exAnswers += it }
            obj.arr("example_answer")?.forEach { it.asStringOrNull()?.let { s -> exAnswers += s } }

            val correct = mutableSetOf<String>()
            val ansVal = ansObj?.get(key)
            when {
                ansVal != null && ansVal.isJsonArray -> ansVal.asJsonArray.forEach { it.asStringOrNull()?.let { s -> correct += s } }
                ansVal != null && ansVal.isJsonPrimitive -> correct += ansVal.asString
                regelnArr != null -> {
                    val match = regelnArr.firstOrNull { it.startsWith(key) }
                    if (match != null) correct += match.removePrefix(key)
                }
            }
            if (obj.bool("example_given") == true && exAnswers.isNotEmpty() && correct.isEmpty()) {
                correct += exAnswers
            }

            items += McItem(
                key = key,
                prompt = prompt,
                imagePath = obj.str("image_id")?.let { mediaById[it]?.assetPath },
                options = opts,
                exampleGiven = obj.bool("example_given") == true,
                exampleAnswers = exAnswers,
                correctAnswers = correct
            )
        }
        return CourseExercisePayload.MultipleChoicePayload(items, isMulti)
    }

    private fun buildFillInBlank(
        exObj: JsonObject,
        wordBank: List<String>,
        rawExercisesById: Map<String, JsonObject>,
        stimuli: List<CourseStimulus>,
        answersEl: JsonElement?
    ): CourseExercisePayload.FillBlankPayload {
        val ansObj = answersEl?.asJsonObjectOrNull()
        val rawItems = exObj.arr("items") ?: JsonArray()
        val items = mutableListOf<FillItem>()
        val clozeText = stimuli.firstOrNull { it.type == "cloze_passage" }?.body

        // Special grammar_table_completion with no items array (e.g. kb_11B_2, kb_11B_4a)
        if (rawItems.size() == 0 && exObj.has("grammar_box")) {
            val gBox = exObj.obj("grammar_box")
            val tbl = gBox?.obj("table")
            if (tbl != null && ansObj != null) {
                val tblRows = tbl.arr("rows") ?: JsonArray()
                val tblCols = tbl.arr("columns")?.mapNotNull { it.asStringOrNull() } ?: emptyList()

                if (tblCols.isEmpty() && tblRows.any { it.asJsonObjectOrNull()?.has("case") == true }) {
                    // kb_11B_2: Personalpronomen im Dativ (match blank cells with Nom/Akk columns)
                    val nomVals = tblRows.firstOrNull { it.asJsonObjectOrNull()?.str("case") == "Nominativ" }
                        ?.asJsonObject?.arr("values")?.mapNotNull { it.asStringOrNull() }.orEmpty()
                    val akkVals = tblRows.firstOrNull { it.asJsonObjectOrNull()?.str("case") == "Akkusativ" }
                        ?.asJsonObject?.arr("values")?.mapNotNull { it.asStringOrNull() }.orEmpty()
                    val datCells = tblRows.firstOrNull { it.asJsonObjectOrNull()?.str("case") == "Dativ" }
                        ?.asJsonObject?.arr("cells") ?: JsonArray()

                    var blankIdx = 1
                    for ((cIdx, cellEl) in datCells.withIndex()) {
                        val cellObj = cellEl.asJsonObjectOrNull() ?: continue
                        val isGiven = cellObj.bool("given") == true
                        if (!isGiven) {
                            val key = "$blankIdx"
                            val ansStr = ansObj.str(key)
                            blankIdx++
                            if (ansStr != null) {
                                val nom = nomVals.getOrNull(cIdx).orEmpty()
                                val akk = akkVals.getOrNull(cIdx).orEmpty()
                                items += FillItem(
                                    key = key,
                                    label = "Osobní zájmeno ($key)",
                                    promptBefore = "Nominativ: $nom • Akkusativ: $akk → Dativ: ___",
                                    acceptedAnswers = listOf(ansStr)
                                )
                            }
                        }
                    }
                    if (items.isNotEmpty()) {
                        return CourseExercisePayload.FillBlankPayload(items, wordBank, clozeText)
                    }
                } else if (tblCols.isNotEmpty()) {
                    // kb_11B_4a: Nomen im Dativ table
                    var blankIdx = 1
                    for (rowEl in tblRows) {
                        val rObj = rowEl.asJsonObjectOrNull() ?: continue
                        val rLabel = rObj.str("label").orEmpty()
                        val cells = rObj.arr("cells") ?: continue
                        for ((cIdx, cellEl) in cells.withIndex()) {
                            val cellObj = cellEl.asJsonObjectOrNull() ?: continue
                            if (cellObj.bool("given") == true) continue
                            val cellText = cellObj.str("text").orEmpty()
                            val blankCountInCell = Regex("___").findAll(cellText).count().coerceAtLeast(1)
                            val colName = tblCols.getOrNull(cIdx).orEmpty()
                            if (blankCountInCell == 1) {
                                val key = "$blankIdx"
                                val ansStr = ansObj.str(key)
                                blankIdx++
                                if (ansStr != null) {
                                    items += FillItem(
                                        key = key,
                                        label = "$rLabel • $colName",
                                        promptBefore = cellText,
                                        acceptedAnswers = listOf(ansStr)
                                    )
                                }
                            } else {
                                val sub = (0 until blankCountInCell).mapNotNull { subIdx ->
                                    val key = "$blankIdx"
                                    val ansStr = ansObj.str(key)
                                    blankIdx++
                                    ansStr?.let { SubBlank(label = "Mezera ${subIdx + 1}", acceptedAnswers = listOf(it)) }
                                }
                                if (sub.isNotEmpty()) {
                                    items += FillItem(
                                        key = "${rLabel}_$colName",
                                        label = "$rLabel • $colName",
                                        promptBefore = cellText,
                                        subBlanks = sub
                                    )
                                }
                            }
                        }
                    }
                    if (items.isNotEmpty()) {
                        return CourseExercisePayload.FillBlankPayload(items, wordBank, clozeText)
                    }
                }

                for ((k, v) in ansObj.entrySet()) {
                    val ansStr = v.asStringOrNull() ?: continue
                    items += FillItem(
                        key = k,
                        label = "Pole $k",
                        promptBefore = "Doplň do tabulky ($k):",
                        acceptedAnswers = listOf(ansStr)
                    )
                }
                return CourseExercisePayload.FillBlankPayload(items, wordBank, clozeText)
            }
        }

        // ub_11B_4b: table rows with nested cells map
        if (rawItems.size() > 0 && rawItems[0].asJsonObject.has("cells")) {
            val cols = stimuli.firstOrNull { it.type == "table_columns" || it.type == "table_headers" }?.extraLines ?: emptyList()
            for ((idx, el) in rawItems.withIndex()) {
                val obj = el.asJsonObject
                val rowLabel = obj.str("row_label") ?: "${idx + 1}"
                val cellsObj = obj.obj("cells") ?: continue
                val ansRow = findTableAnswerRow(ansObj, rowLabel)
                if (obj.bool("example_given") == true) {
                    val summary = cellsObj.entrySet().joinToString(" | ") { "${it.key}: ${it.value.asStringOrNull() ?: ""}" }
                    items += FillItem(key = "${idx + 1}", label = rowLabel, promptBefore = summary, exampleGiven = true, exampleAnswer = summary)
                    continue
                }
                val rowAnsArr = ansObj?.arr("${idx + 1}")?.mapNotNull { it.asStringOrNull() }
                var colIdx = 0
                for ((colName, cellEl) in cellsObj.entrySet()) {
                    val cellText = if (cellEl.isJsonObject) cellEl.asJsonObject.str("text").orEmpty() else cellEl.asStringOrNull().orEmpty()
                    val isGiven = cellEl.isJsonObject && cellEl.asJsonObject.bool("is_given") == true
                    if (isGiven || cellText == "–") continue
                    val exGiven = cellEl.isJsonObject && cellEl.asJsonObject.bool("example_given") == true
                    val exAns = if (cellEl.isJsonObject) {
                        val ea = cellEl.asJsonObject.get("example_answer")
                        when {
                            ea == null -> null
                            ea.isJsonArray -> ea.asJsonArray.mapNotNull { it.asStringOrNull() }.joinToString(" / ")
                            else -> ea.asStringOrNull()
                        }
                    } else null
                    val expected = findTableAnswerCell(ansRow, colName)
                        ?: rowAnsArr?.getOrNull(colIdx)
                        ?: exAns
                    colIdx++
                    if (expected == null && !exGiven) continue

                    val accepted = buildTableCellAcceptedVariants(cellText, expected)
                    items += FillItem(
                        key = "${rowLabel}_$colName",
                        label = "$rowLabel • $colName",
                        promptBefore = cellText,
                        exampleGiven = exGiven,
                        exampleAnswer = exAns ?: expected,
                        acceptedAnswers = accepted
                    )
                }
            }
            return CourseExercisePayload.FillBlankPayload(items, wordBank, clozeText, cols)
        }

        // ub_11C_4b: sentence_table_fill (nominativ / verb / dativ)
        if (rawItems.size() > 0 && rawItems[0].asJsonObject.has("columns")) {
            for ((idx, el) in rawItems.withIndex()) {
                val obj = el.asJsonObject
                val key = obj.str("number") ?: "${idx + 1}"
                val prompt = obj.str("prompt").orEmpty()
                val starter = obj.obj("starter_printed")?.str("nominativ").orEmpty()
                val exGiven = obj.bool("example_given") == true
                val exAnsObj = obj.obj("example_answer")
                val exStr = exAnsObj?.let { "${it.str("nominativ").orEmpty()} ${it.str("verb").orEmpty()} ${it.str("dativ").orEmpty()}".trim() }
                val ansStr = ansObj?.str(key) ?: exStr
                val accepted = buildList {
                    if (ansStr != null) {
                        add(ansStr)
                        if (starter.isNotBlank() && ansStr.startsWith(starter, ignoreCase = true)) {
                            val tail = ansStr.removePrefix(starter).trim()
                            if (tail.isNotEmpty()) add(tail)
                        }
                    }
                }
                items += FillItem(
                    key = key,
                    label = prompt,
                    promptBefore = starter,
                    exampleGiven = exGiven,
                    exampleAnswer = exStr,
                    acceptedAnswers = accepted
                )
            }
            return CourseExercisePayload.FillBlankPayload(items, wordBank, clozeText)
        }

        // ub_12C_3c: question_formation_table (wohin_akkusativ + wo_dativ)
        if (rawItems.size() > 0 && rawItems[0].asJsonObject.has("wohin_akkusativ")) {
            val sourceSentences3b = buildFilledSentencesMap(rawExercisesById["ub_12C_3b"])
            val wohinAns = ansObj?.obj("Wohin")
            val woAns = ansObj?.obj("Wo")
            val wohinEntries = wohinAns?.entrySet()?.sortedBy { it.key.toIntOrNull() ?: 99 } ?: emptyList()
            val woEntries = woAns?.entrySet()?.sortedBy { it.key.toIntOrNull() ?: 99 } ?: emptyList()
            var qIdx = 0
            for ((idx, el) in rawItems.withIndex()) {
                val obj = el.asJsonObject
                val rowNum = obj.str("row") ?: "${idx + 1}"
                val wohinObj = obj.obj("wohin_akkusativ")
                val woObj = obj.obj("wo_dativ")
                val isEx = wohinObj?.bool("example_given") == true
                if (isEx) {
                    val wohinEx = wohinObj?.str("example_answer").orEmpty()
                    val woEx = woObj?.str("example_answer").orEmpty()
                    val combinedEx = listOf(wohinEx, woEx).filter { it.isNotBlank() }.joinToString("\n")
                    items += FillItem(
                        key = "${rowNum}_ex",
                        label = "Řádek $rowNum (vzor)",
                        promptBefore = combinedEx,
                        exampleGiven = true,
                        exampleAnswer = combinedEx
                    )
                } else {
                    val w1Entry = wohinEntries.getOrNull(qIdx)
                    val w2Entry = woEntries.getOrNull(qIdx)
                    qIdx++
                    if (w1Entry != null) {
                        val sKey = w1Entry.key
                        val srcSentence = sourceSentences3b[sKey]
                        items += FillItem(
                            key = "${rowNum}_wohin",
                            label = "Wohin? + Akk. (věta $sKey z 3b)",
                            promptBefore = srcSentence ?: "Otázka (Wohin?):",
                            acceptedAnswers = listOf(w1Entry.value.asString)
                        )
                    }
                    if (w2Entry != null) {
                        val sKey = w2Entry.key
                        val srcSentence = sourceSentences3b[sKey]
                        items += FillItem(
                            key = "${rowNum}_wo",
                            label = "Wo? + Dat. (věta $sKey z 3b)",
                            promptBefore = srcSentence ?: "Otázka (Wo?):",
                            acceptedAnswers = listOf(w2Entry.value.asString)
                        )
                    }
                }
            }
            return CourseExercisePayload.FillBlankPayload(items, wordBank, clozeText)
        }

        // Standard fill-in items (prompts, dialogue turns, cloze blanks, grammar table items)
        for ((idx, el) in rawItems.withIndex()) {
            val obj = el.asJsonObject
            val blankNum = obj.str("blank_number")
            val num = obj.str("number")
            val key = blankNum ?: num ?: "${idx + 1}"
            val speaker = obj.str("speaker")
            val text = obj.str("context") ?: obj.str("prompt") ?: obj.str("text") ?: ""
            val turnHasNoBlank = obj.has("blank_number") && obj.get("blank_number").isJsonNull

            if (turnHasNoBlank) {
                items += FillItem(key = "turn_${idx + 1}", speaker = speaker, promptBefore = text, exampleGiven = true)
                continue
            }

            var exGiven = obj.bool("example_given") == true
            val exArr = obj.arr("example_answer")
            val exAns = obj.str("example_answer") ?: obj.str("filled_example")
                ?: exArr?.mapNotNull { it.asStringOrNull() }?.joinToString(" ")
                ?: obj.arr("filled_examples")?.mapNotNull { it.asStringOrNull() }?.joinToString(" ")

            val ansVal = ansObj?.get(key)
            val label = listOfNotNull(obj.str("case"), obj.str("gender"), obj.str("group")).takeIf { it.isNotEmpty() }?.joinToString(" • ")

            val blankCount = Regex("___").findAll(text).count()
            if (ansVal != null && ansVal.isJsonArray) {
                val ansList = ansVal.asJsonArray.mapNotNull { it.asStringOrNull() }
                if (exGiven && exArr != null && exArr.size() == blankCount) {
                    // Partial example rows (e.g. ub_12A_3d items 1 & 2 where one blank is given and remaining are in ansList)
                    var remainingIdx = 0
                    val sub = (0 until blankCount).mapNotNull { bIdx ->
                        val givenPart = exArr[bIdx]?.asStringOrNull()
                        if (givenPart != null) {
                            SubBlank(
                                label = "Mezera ${bIdx + 1} (vzor)",
                                acceptedAnswers = listOf(givenPart),
                                exampleGiven = true,
                                exampleAnswer = givenPart
                            )
                        } else {
                            val ansWord = ansList.getOrNull(remainingIdx++) ?: return@mapNotNull null
                            val expanded = expandBlankAcceptedAnswers(text, ansWord, bIdx, wordBank)
                            SubBlank(label = "Mezera ${bIdx + 1}", acceptedAnswers = expanded)
                        }
                    }
                    exGiven = false
                    items += FillItem(
                        key = key,
                        label = label,
                        speaker = speaker,
                        promptBefore = text,
                        exampleGiven = false,
                        exampleAnswer = exAns,
                        subBlanks = sub
                    )
                } else {
                    val sub = ansList.mapIndexed { bIdx, a ->
                        val blankIndex = if (blankCount == ansList.size) bIdx else (blankCount - ansList.size + bIdx).coerceAtLeast(0)
                        val expanded = expandBlankAcceptedAnswers(text, a, blankIndex, wordBank)
                        SubBlank(label = "Mezera ${bIdx + 1}", acceptedAnswers = expanded)
                    }
                    items += FillItem(
                        key = key,
                        label = label,
                        speaker = speaker,
                        promptBefore = text,
                        exampleGiven = exGiven,
                        exampleAnswer = exAns,
                        subBlanks = sub
                    )
                }
            } else {
                val ansStr = ansVal?.asStringOrNull() ?: exAns
                if (exGiven && exArr != null && exArr.any { it.isJsonNull } && ansStr != null) {
                    // e.g. ub_12_rechtschreibung_1a item 1: "___erkehr im No___ember" -> ans "Verkehr im November", example_answer ["V", null]
                    exGiven = false
                }
                val accepted = buildList {
                    if (ansStr != null) {
                        if (exArr != null && exArr.any { it.isJsonNull } && blankCount == 2) {
                            // Prefer the second non-example word + chunk, while also accepting full phrase
                            add(ansStr)
                            val words = ansStr.split(" ").filter { it.isNotBlank() }
                            words.lastOrNull()?.let { add(it) }
                            extractBlankChunkForIndex(text, ansStr, 1)?.let { add(it) }
                        } else {
                            addAll(expandBlankAcceptedAnswers(text, ansStr, 0, wordBank, singleAnswerMultiBlank = blankCount > 1))
                        }
                    }
                }.distinct()
                items += FillItem(
                    key = key,
                    label = label,
                    speaker = speaker,
                    promptBefore = text,
                    exampleGiven = exGiven,
                    exampleAnswer = exAns,
                    acceptedAnswers = accepted
                )
            }
        }
        return CourseExercisePayload.FillBlankPayload(items, wordBank, clozeText)
    }

    private fun buildFilledSentencesMap(exObj: JsonObject?): Map<String, String> {
        if (exObj == null) return emptyMap()
        val rawItems = exObj.arr("items") ?: return emptyMap()
        val ansObj = exObj.obj("official_answers")
        val result = LinkedHashMap<String, String>()
        for (el in rawItems) {
            val obj = el.asJsonObjectOrNull() ?: continue
            val key = obj.str("number") ?: continue
            val prompt = obj.str("prompt") ?: continue
            val fill = ansObj?.str(key) ?: obj.str("example_answer") ?: continue
            val cleanPrompt = prompt.replace(Regex("\\s*\\([^)]*\\)\\s*$"), "").trim()
            result[key] = cleanPrompt.replace("___", fill)
        }
        return result
    }

    private fun findTableAnswerRow(ansObj: JsonObject?, rowLabel: String): JsonObject? {
        if (ansObj == null) return null
        ansObj.obj(rowLabel)?.let { return it }
        val normLabel = rowLabel.lowercase()
        for ((k, v) in ansObj.entrySet()) {
            val obj = v.asJsonObjectOrNull() ?: continue
            val normK = k.lowercase()
            if (normLabel.contains("bestimmt") && normK.contains("best")) return obj
            if (normLabel.contains("unbestimmt") && normK.contains("unbest")) return obj
            if (normLabel.contains("possessiv") && normK.contains("possessiv")) return obj
        }
        return null
    }

    private fun findTableAnswerCell(ansRow: JsonObject?, colName: String): String? {
        if (ansRow == null) return null
        ansRow.str(colName)?.let { return it }
        val parenCode = Regex("\\(([^)]+)\\)").find(colName)?.groupValues?.getOrNull(1)?.trim()
        if (parenCode != null) {
            ansRow.str(parenCode)?.let { return it }
        }
        if (colName.startsWith("Plural", ignoreCase = true)) {
            for ((k, v) in ansRow.entrySet()) {
                if (k.startsWith("Pl", ignoreCase = true)) return v.asStringOrNull()
            }
        }
        return null
    }

    private fun buildTableCellAcceptedVariants(cellText: String, expected: String?): List<String> {
        if (expected == null) return emptyList()
        val out = LinkedHashSet<String>()
        out += expected
        // Handle cells like "mit ein___ / kein___ Team" -> "mit einem / keinem Team"
        if ("___" in cellText && " / " in cellText && " / " in expected) {
            val leftPart = expected.substringAfter("ein", "").substringBefore(" ").trim()
            val rightPart = expected.substringAfter("kein", "").substringBefore(" ").trim()
            if (leftPart.isNotEmpty() && rightPart.isNotEmpty()) {
                out += "$leftPart / $rightPart"
                if (leftPart == rightPart) out += leftPart
            }
        } else if ("___" in cellText) {
            val chunk = extractBlankChunkForIndex(cellText, expected, 0)
            if (!chunk.isNullOrBlank()) out += chunk
        }
        return out.toList()
    }

    private fun expandBlankAcceptedAnswers(
        promptWithBlanks: String,
        fullAnswer: String,
        blankIndex: Int,
        wordBank: List<String>,
        singleAnswerMultiBlank: Boolean = false
    ): List<String> {
        val out = LinkedHashSet<String>()
        out += fullAnswer

        // Word-bank participles without auxiliary (e.g. ub_12C_4a: "hat gelegt" vs "gelegt")
        if (fullAnswer.startsWith("hat ", ignoreCase = true)) {
            val participle = fullAnswer.substring(4).trim()
            if (wordBank.any { it.equals(participle, ignoreCase = true) }) {
                out += participle
            }
        }

        if (singleAnswerMultiBlank) {
            // Multiple blanks answered in one field e.g. "ri___ti___" -> "richtig", "___iele ___örter" -> "viele Wörter"
            val matches = Regex("___").findAll(promptWithBlanks).toList()
            val chunks = matches.indices.mapNotNull { idx -> extractBlankChunkForIndex(promptWithBlanks, fullAnswer, idx) }
            if (chunks.size == matches.size && chunks.isNotEmpty()) {
                out += chunks.joinToString(" ")
                if (chunks.size == 2 && !promptWithBlanks.contains(' ')) {
                    out += chunks.joinToString("")
                }
            }
        } else {
            extractBlankChunkForIndex(promptWithBlanks, fullAnswer, blankIndex)?.let { out += it }
        }

        return out.toList()
    }

    private fun extractBlankChunkForIndex(
        promptWithBlanks: String,
        fullAnswer: String,
        blankIndex: Int
    ): String? {
        val matches = Regex("___").findAll(promptWithBlanks).toList()
        val match = matches.getOrNull(blankIndex) ?: return null

        // Find the token boundaries around this ___ occurrence (whitespace delimited)
        var tokStart = match.range.first
        while (tokStart > 0 && !promptWithBlanks[tokStart - 1].isWhitespace()) tokStart--
        var tokEnd = match.range.last + 1
        while (tokEnd < promptWithBlanks.length && !promptWithBlanks[tokEnd].isWhitespace()) tokEnd++

        val rawToken = promptWithBlanks.substring(tokStart, tokEnd).trimEnd('.', ',', '!', '?', ':', ';')
        val relStart = (match.range.first - tokStart).coerceIn(0, rawToken.length)
        val relEnd = (match.range.last + 1 - tokStart).coerceIn(relStart, rawToken.length)

        // Only treat as partial-word ending/letters when attached to non-underscore characters
        val localPrefix = rawToken.substring(0, relStart)
        val localSuffix = rawToken.substring(relEnd)
        if (localPrefix.isEmpty() && localSuffix.isEmpty()) return null
        if ("___" in localPrefix || "___" in localSuffix) {
            // Multiple blanks inside the exact same word token (e.g. "ri___ti___" or "___e___liste")
            val parts = rawToken.split("___")
            val regexStr = "^" + parts.joinToString("(.+?)") { Regex.escape(it) } + "$"
            val subIdx = Regex("___").findAll(rawToken.substring(0, relStart)).count()
            val targetCore = stripArticleIfSingleWord(fullAnswer)
            val m = Regex(regexStr, RegexOption.IGNORE_CASE).find(targetCore)
            return m?.groupValues?.getOrNull(subIdx + 1)?.takeIf { it.isNotBlank() }
        }

        val regexStr = "^" + Regex.escape(localPrefix) + "(.+?)" + Regex.escape(localSuffix) + "$"
        val wordPattern = Regex(regexStr, RegexOption.IGNORE_CASE)
        val candidates = buildList {
            add(fullAnswer)
            add(stripArticleIfSingleWord(fullAnswer))
            addAll(fullAnswer.split(" ").map { it.trimEnd('.', ',', '!', '?') })
        }
        for (cand in candidates) {
            val found = wordPattern.find(cand.trim())
            if (found != null) {
                return found.groupValues[1].takeIf { it.isNotBlank() }
            }
        }
        return null
    }

    private fun stripArticleIfSingleWord(text: String): String {
        val t = text.trim()
        for (art in listOf("der ", "die ", "das ", "ein ", "eine ")) {
            if (t.startsWith(art, ignoreCase = true)) return t.substring(art.length).trim()
        }
        return t
    }

    private fun buildMatching(
        exObj: JsonObject,
        mediaById: Map<String, CourseMedia>,
        answersEl: JsonElement?
    ): CourseExercisePayload.MatchingPayload {
        val ansObj = answersEl?.asJsonObjectOrNull()
        val exType = exObj.str("exercise_type") ?: ""
        val isOrdering = exType == "ordering"
        val itemsEl = exObj.get("items")

        val choices = mutableListOf<MatchChoice>()
        val items = mutableListOf<MatchItem>()

        // Case A: items is a JsonObject with left/right or prompts/responses (kb_11A_2b, kb_11D_1a)
        if (itemsEl != null && itemsEl.isJsonObject) {
            val obj = itemsEl.asJsonObject
            val leftArr = obj.arr("left") ?: obj.arr("prompts") ?: JsonArray()
            val rightArr = obj.arr("right") ?: obj.arr("responses") ?: JsonArray()
            for (rEl in rightArr) {
                val r = rEl.asJsonObject
                val letter = r.str("letter") ?: ""
                choices += MatchChoice(letter, r.str("text") ?: letter)
            }
            for ((idx, lEl) in leftArr.withIndex()) {
                val l = lEl.asJsonObject
                val key = l.str("number") ?: "${idx + 1}"
                val exGiven = l.bool("example_given") == true
                val exAns = l.str("example_answer")
                val expected = ansObj?.str(key) ?: exAns
                items += MatchItem(
                    key = key,
                    prompt = l.str("text").orEmpty(),
                    exampleGiven = exGiven,
                    exampleAnswer = exAns,
                    acceptedAnswers = listOfNotNull(expected)
                )
            }
            return CourseExercisePayload.MatchingPayload(items, choices, isOrdering = false, isFreeTyping = false)
        }

        // Case B: items is a JsonArray
        val rawItems = itemsEl?.asJsonArrayOrNull() ?: JsonArray()

        // Word bank choices (e.g. ub_11A_2a, kb_11B_1a, kb_11C_1b, kb_12A_1b)
        val rawWb = exObj.arr("word_bank")
        if (rawWb != null && rawWb.size() > 0) {
            for (wbEl in rawWb) {
                when {
                    wbEl.isJsonPrimitive -> {
                        val s = wbEl.asString
                        choices += MatchChoice(s, s)
                    }
                    wbEl.isJsonObject -> {
                        val o = wbEl.asJsonObject
                        val key = o.str("label") ?: o.str("word") ?: o.str("text") ?: ""
                        val text = o.str("text") ?: o.str("word") ?: key
                        choices += MatchChoice(key, text)
                    }
                }
            }
        }

        // Top-level match_options (ub_12D_1b)
        exObj.arr("match_options")?.forEach { optEl ->
            val o = optEl.asJsonObject
            val key = o.str("letter") ?: o.str("label") ?: ""
            choices += MatchChoice(key, o.str("text") ?: key)
        }

        // Media choices when matching to labeled photos A-F / A-L (ub_11D_1a, ub_12C_5a)
        if (choices.isEmpty() && (exType == "image_matching")) {
            val letters = if (exObj.str("id") == "ub_12C_5a") {
                ('A'..'L').map { it.toString() }
            } else {
                ('A'..'F').map { it.toString() }
            }
            letters.forEach { l -> choices += MatchChoice(l, l) }
        }

        // Ordering choices (kb_11B_3a)
        if (isOrdering) {
            for (n in 1..rawItems.size()) {
                choices += MatchChoice("$n", "$n.")
            }
        }

        // Grammar rule matching (ub_11C_3b)
        val regelnObj = ansObj?.obj("regeln")

        for ((idx, el) in rawItems.withIndex()) {
            val obj = el.asJsonObject
            val key = obj.str("number") ?: obj.str("position") ?: obj.str("letter") ?: "${idx + 1}"
            val parts = listOfNotNull(
                obj.str("group_prefix"),
                obj.str("pattern"),
                obj.str("rule"),
                obj.str("label"),
                obj.str("prompt"),
                obj.str("text")
            ).filter { it.isNotBlank() }
            val messages = obj.arr("messages")?.mapNotNull { m ->
                val mo = m.asJsonObjectOrNull() ?: return@mapNotNull null
                "${mo.str("speaker")}: ${mo.str("text")}"
            }.orEmpty()
            val prompt = (parts.joinToString(" ") + if (messages.isNotEmpty()) "\n" + messages.joinToString("\n") else "").trim()

            val exGiven = obj.bool("example_given") == true
            val exAns = obj.str("example_answer") ?: obj.str("filled_example") ?: if (exGiven) obj.str("text") else null
            val expected: String? = when {
                regelnObj != null -> {
                    val found = regelnObj.entrySet().firstOrNull { it.key.startsWith(key) }
                    found?.value?.asJsonArray?.mapNotNull { it.asStringOrNull() }?.joinToString(", ") ?: exAns
                }
                else -> ansObj?.str(key) ?: exAns
            }

            items += MatchItem(
                key = key,
                prompt = prompt,
                imagePath = obj.str("image_id")?.let { mediaById[it]?.assetPath },
                exampleGiven = exGiven,
                exampleAnswer = exAns,
                acceptedAnswers = listOfNotNull(expected)
            )
        }

        val isFreeTyping = choices.isEmpty() && !isOrdering
        return CourseExercisePayload.MatchingPayload(items, choices, isOrdering = isOrdering, isFreeTyping = isFreeTyping)
    }

    private fun buildImageLabeling(
        id: String,
        exObj: JsonObject,
        wordBank: List<String>,
        mediaList: List<CourseMedia>,
        mediaById: Map<String, CourseMedia>,
        answersEl: JsonElement?
    ): CourseExercisePayload.ImageLabelingPayload {
        val rawItems = exObj.arr("items") ?: JsonArray()
        val dualFields = exObj.str("exercise_type") == "picture_sentence_writing"
        val sharedImg = if (mediaList.size == 1) mediaList.first() else null

        val effectiveBank = when {
            id == "ub_12B_2a" && wordBank.isEmpty() ->
                listOf("an", "auf", "in", "hinter", "vor", "über", "unter", "neben", "zwischen")
            id == "kb_12B_1" ->
                wordBank.filterNot { it.equals("Kühlschrank", ignoreCase = true) }
            else -> wordBank
        }

        val ansObj = answersEl?.asJsonObjectOrNull()
        val ansArr = if (answersEl != null && answersEl.isJsonArray) answersEl.asJsonArray else null

        // kb_12B_2a has 0 items but shows the 9 preposition pictograms visually
        if (rawItems.size() == 0 && mediaList.isNotEmpty()) {
            val prepItems = listOf("an", "auf", "in", "hinter", "vor", "über", "unter", "neben", "zwischen").mapIndexed { i, p ->
                ImageLabelItem(key = "${i + 1}", prompt = p, exampleGiven = true, examplePrimary = p, acceptedPrimary = listOf(p))
            }
            return CourseExercisePayload.ImageLabelingPayload(
                sharedImage = sharedImg,
                items = prepItems,
                wordBank = effectiveBank
            )
        }

        var arrayAnsIdx = 0
        val items = mutableListOf<ImageLabelItem>()
        for ((idx, el) in rawItems.withIndex()) {
            val obj = el.asJsonObject
            val rawLabel = obj.str("label")?.trimEnd('.')
            val key = rawLabel ?: obj.str("number") ?: "${idx + 1}"
            val prompt = obj.str("prompt") ?: obj.str("position_hint") ?: "Obrázek $key"
            val imgPath = obj.str("image_id")?.let { mediaById[it]?.assetPath }
            val exGiven = obj.bool("example_given") == true

            if (dualFields) {
                val exObjAns = obj.obj("example_answer")
                val exWohin = exObjAns?.str("wohin")
                val exWo = exObjAns?.str("wo")
                val pairArr = ansObj?.arr(key)?.mapNotNull { it.asStringOrNull() }
                items += ImageLabelItem(
                    key = key,
                    prompt = prompt,
                    imagePath = imgPath,
                    exampleGiven = exGiven,
                    examplePrimary = exWohin,
                    exampleSecondary = exWo,
                    acceptedPrimary = listOfNotNull(pairArr?.getOrNull(0) ?: exWohin),
                    acceptedSecondary = listOfNotNull(pairArr?.getOrNull(1) ?: exWo)
                )
            } else {
                val exAns = obj.str("example_answer") ?: if (exGiven) prompt else null
                val ansVal: String? = when {
                    exGiven -> exAns
                    ansObj != null -> ansObj.str(key) ?: ansObj.str("${idx + 1}")
                    ansArr != null -> {
                        val pos = arrayAnsIdx++
                        if (pos in 0 until ansArr.size()) ansArr[pos]?.asStringOrNull() else null
                    }
                    else -> null
                }
                items += ImageLabelItem(
                    key = key,
                    prompt = prompt,
                    imagePath = imgPath,
                    exampleGiven = exGiven,
                    examplePrimary = exAns,
                    acceptedPrimary = listOfNotNull(ansVal)
                )
            }
        }
        return CourseExercisePayload.ImageLabelingPayload(
            sharedImage = sharedImg,
            items = items,
            wordBank = effectiveBank,
            dualFields = dualFields
        )
    }

    private fun buildCategorization(
        id: String,
        exObj: JsonObject,
        wordBank: List<String>,
        answersEl: JsonElement?
    ): CourseExercisePayload.CategorizationPayload {
        val rawItems = exObj.arr("items") ?: JsonArray()
        val exType = exObj.str("exercise_type") ?: ""
        val ansObj = answersEl?.asJsonObjectOrNull()

        // 1. Highlight words in sentence (ub_11B_4a, kb_12C_2b)
        if (exType == "highlight_grammar" || exType == "grammar_marking") {
            val items = rawItems.mapIndexed { idx, el ->
                val obj = el.asJsonObject
                val key = obj.str("number") ?: "${idx + 1}"
                val exGiven = obj.bool("example_given") == true
                val exAns = obj.str("example_answer") ?: obj.arr("highlighted_example")?.mapNotNull { it.asStringOrNull() }?.joinToString(" ")
                val expected = ansObj?.str(key) ?: obj.str("column") ?: exAns
                CatItem(
                    key = key,
                    prompt = obj.str("text").orEmpty(),
                    exampleGiven = exGiven,
                    exampleAnswer = exAns,
                    acceptedAnswers = listOfNotNull(expected)
                )
            }
            val mode = if (exType == "grammar_marking") CatMode.BINARY_CHOICE else CatMode.HIGHLIGHT_WORDS
            val cats = if (mode == CatMode.BINARY_CHOICE) listOf("Wohin?", "Wo?") else emptyList()
            val mappedItems = if (mode == CatMode.BINARY_CHOICE) {
                items.map { it.copy(options = cats) }
            } else items
            return CourseExercisePayload.CategorizationPayload(mode, mappedItems, cats, emptyList())
        }

        // 2. Pronunciation binary classification (kb_12_aussprache_1c)
        if (exType == "pronunciation_classification") {
            val items = rawItems.mapIndexed { idx, el ->
                val obj = el.asJsonObject
                val key = obj.str("number") ?: "${idx + 1}"
                val opts = obj.arr("options")?.mapNotNull { it.asStringOrNull() } ?: listOf("f", "w")
                val exAns = obj.str("checked_example")
                val expected = ansObj?.str(key) ?: exAns
                CatItem(
                    key = key,
                    prompt = obj.str("word").orEmpty(),
                    options = opts,
                    exampleGiven = obj.bool("example_given") == true,
                    exampleAnswer = exAns,
                    acceptedAnswers = listOfNotNull(expected)
                )
            }
            return CourseExercisePayload.CategorizationPayload(CatMode.BINARY_CHOICE, items, listOf("f", "w"), emptyList())
        }

        // 3. Pick category header (ub_11C_1: Oberbegriffe)
        if (id == "ub_11C_1") {
            val items = rawItems.mapIndexed { idx, el ->
                val obj = el.asJsonObject
                val key = obj.str("number") ?: "${idx + 1}"
                val exAns = obj.str("example_answer")
                val expected = ansObj?.str(key) ?: exAns
                CatItem(
                    key = key,
                    prompt = obj.str("prompt").orEmpty(),
                    options = wordBank,
                    exampleGiven = obj.bool("example_given") == true,
                    exampleAnswer = exAns,
                    acceptedAnswers = listOfNotNull(expected)
                )
            }
            return CourseExercisePayload.CategorizationPayload(CatMode.PICK_HEADER, items, wordBank, wordBank)
        }

        // 4. Assign word bank words into category buckets (ub_11C_5, ub_12D_2)
        val categories = rawItems.map { el ->
            el.asJsonObject.str("category")?.trimEnd(':').orEmpty()
        }.filter { it.isNotEmpty() }

        val exampleWordToCategory = LinkedHashMap<String, String>()
        for (el in rawItems) {
            val obj = el.asJsonObject
            if (obj.bool("example_given") == true) {
                val cat = obj.str("category")?.trimEnd(':').orEmpty()
                val exWordStr = obj.str("example_answer").orEmpty()
                val core = exWordStr.substringBefore(",")
                    .trim()
                    .lowercase()
                    .removePrefix("der ")
                    .removePrefix("die ")
                    .removePrefix("das ")
                    .trim()
                if (cat.isNotEmpty() && core.isNotEmpty()) {
                    exampleWordToCategory[core] = cat
                }
            }
        }

        val items = wordBank.mapIndexed { idx, word ->
            val exampleCat = exampleWordToCategory[word.lowercase()]
            if (exampleCat != null) {
                CatItem(
                    key = "${idx + 1}",
                    prompt = word,
                    options = categories,
                    exampleGiven = true,
                    exampleAnswer = exampleCat,
                    acceptedAnswers = listOf(exampleCat)
                )
            } else {
                val matchedCat = findBucketForWord(word, categories, ansObj)
                CatItem(
                    key = "${idx + 1}",
                    prompt = word,
                    options = categories,
                    exampleGiven = false,
                    acceptedAnswers = listOfNotNull(matchedCat)
                )
            }
        }
        return CourseExercisePayload.CategorizationPayload(CatMode.ASSIGN_BUCKET, items, categories, wordBank)
    }

    private fun findBucketForWord(word: String, categories: List<String>, ansObj: JsonObject?): String? {
        if (ansObj == null) return null
        val normWord = word.lowercase()
        for ((k, v) in ansObj.entrySet()) {
            if (!v.isJsonArray) continue
            val entries = v.asJsonArray.mapNotNull { it.asStringOrNull() }
            val hit = entries.any { entry ->
                val clean = entry.substringBefore(",").trim().lowercase()
                val core = clean.removePrefix("der ").removePrefix("die ").removePrefix("das ").trim()
                core == normWord || clean == normWord
            }
            if (hit) {
                val numPrefix = k.substringBefore(".").trim().toIntOrNull()
                if (numPrefix != null && numPrefix in 1..categories.size) {
                    return categories[numPrefix - 1]
                }
                val byName = categories.firstOrNull { k.contains(it, ignoreCase = true) }
                return byName ?: k
            }
        }
        return null
    }

    private fun buildSentenceBuilder(
        id: String,
        exObj: JsonObject,
        wordBank: List<String>,
        mediaById: Map<String, CourseMedia>,
        rawExercisesById: Map<String, JsonObject>,
        answersEl: JsonElement?
    ): CourseExercisePayload.SentenceBuilderPayload {
        val rawItems = exObj.arr("items") ?: JsonArray()
        val ansObj = answersEl?.asJsonObjectOrNull()

        // Lookup source sentences from ub_11C_4b when building ub_11C_4c
        val sourceSentences4b = if (id == "ub_11C_4c") {
            val ex4b = rawExercisesById["ub_11C_4b"]
            val ans4b = ex4b?.obj("official_answers")
            val out = LinkedHashMap<String, String>()
            ex4b?.arr("items")?.forEach { el ->
                val o = el.asJsonObjectOrNull() ?: return@forEach
                val num = o.str("number") ?: return@forEach
                val exA = o.obj("example_answer")?.let {
                    "${it.str("nominativ").orEmpty()} ${it.str("verb").orEmpty()} ${it.str("dativ").orEmpty()}".trim()
                }
                val s = ans4b?.str(num) ?: exA
                if (!s.isNullOrBlank()) out[num] = s
            }
            out
        } else emptyMap()

        val items = mutableListOf<SentenceItem>()
        for ((idx, el) in rawItems.withIndex()) {
            val obj = el.asJsonObject
            val key = obj.str("number") ?: "${idx + 1}"
            val rawPrompt = obj.str("prompt") ?: obj.str("question")
            val exGiven = obj.bool("example_given") == true
            val answerPrefix = obj.str("answer_prefix")
            val rawExAns = obj.str("example_answer")
            val displayExAns = if (rawExAns != null && answerPrefix != null && !rawExAns.startsWith(answerPrefix, ignoreCase = true)) {
                "$answerPrefix $rawExAns"
            } else {
                rawExAns
            }
            val imgPath = obj.str("image_id")?.let { mediaById[it]?.assetPath }
            val ansVal = ansObj?.get(key)

            if (id == "ub_11B_3" && ansVal != null && ansVal.isJsonArray) {
                val arr = ansVal.asJsonArray.mapNotNull { it.asStringOrNull() }
                arr.forEachIndexed { subIdx, entry ->
                    val shortTok = entry.substringBefore("=").trim()
                    val longForm = entry.substringAfter("=", "").trim()
                    val accepted = listOf(entry, longForm).filter { it.isNotBlank() }
                    items += SentenceItem(
                        key = "${key}_$subIdx",
                        prompt = "Zkrácenina z chatu $key: „$shortTok“ =",
                        answerPrefix = answerPrefix,
                        imagePath = imgPath,
                        exampleGiven = exGiven,
                        exampleAnswer = displayExAns,
                        acceptedAnswers = accepted
                    )
                }
            } else {
                val prompt = rawPrompt
                    ?: sourceSentences4b[key]?.let { "Převeď větu (začni 3. pádem): „$it“" }
                    ?: "Úkol $key"

                val accepted = when {
                    ansVal != null && ansVal.isJsonArray -> {
                        ansVal.asJsonArray.mapNotNull { it.asStringOrNull() }
                    }
                    ansVal != null && ansVal.isJsonPrimitive -> {
                        val s = ansVal.asString
                        buildList {
                            add(s)
                            if (answerPrefix != null && s.startsWith(answerPrefix, ignoreCase = true)) {
                                val tail = s.removePrefix(answerPrefix).trim()
                                if (tail.isNotEmpty()) add(tail)
                            }
                        }
                    }
                    displayExAns != null -> listOf(displayExAns)
                    else -> emptyList()
                }
                items += SentenceItem(
                    key = key,
                    prompt = prompt,
                    answerPrefix = answerPrefix,
                    imagePath = imgPath,
                    exampleGiven = exGiven,
                    exampleAnswer = displayExAns,
                    acceptedAnswers = accepted
                )
            }
        }
        return CourseExercisePayload.SentenceBuilderPayload(items, wordBank)
    }

    private fun buildErrorCorrection(
        exObj: JsonObject,
        mediaById: Map<String, CourseMedia>,
        answersEl: JsonElement?
    ): CourseExercisePayload.ErrorCorrectionPayload {
        val rawItems = exObj.arr("items") ?: JsonArray()
        val ansObj = answersEl?.asJsonObjectOrNull()
        val items = rawItems.mapIndexed { idx, el ->
            val obj = el.asJsonObject
            val key = obj.str("line_number") ?: obj.str("number") ?: "${idx + 1}"
            val text = obj.str("text") ?: obj.str("wrong_caption") ?: ""
            val exGiven = obj.bool("example_given") == true
            val exAns = obj.str("example_answer")
            val ansStr = ansObj?.str(key) ?: exAns
            val canBeCorrect = obj.has("line_number")
            val accepted = buildList {
                if (ansStr != null) {
                    add(ansStr)
                    if (ansStr == "richtig" || ansStr == "✓") {
                        add("richtig")
                        add("✓")
                    }
                }
            }
            ErrorItem(
                key = key,
                text = text,
                highlightedError = obj.str("highlighted_error"),
                imagePath = obj.str("image_id")?.let { mediaById[it]?.assetPath },
                canBeCorrect = canBeCorrect,
                exampleGiven = exGiven,
                exampleAnswer = exAns,
                acceptedAnswers = accepted
            )
        }
        return CourseExercisePayload.ErrorCorrectionPayload(items)
    }

    private fun buildCrossword(
        exObj: JsonObject,
        answersEl: JsonElement?
    ): CourseExercisePayload.CrosswordPayload {
        val ansObj = answersEl?.asJsonObjectOrNull()
        val rawItems = exObj.arr("items") ?: JsonArray()
        val solWord = ansObj?.str("loesungswort") ?: "Geschenk"
        val solCol = exObj.arr("stimuli")?.firstOrNull()?.asJsonObject?.int("solution_column_index") ?: 7

        val rows = rawItems.mapIndexed { idx, el ->
            val obj = el.asJsonObject
            val num = obj.int("number") ?: (idx + 1)
            val preObj = obj.obj("prefilled")
            val preMap = mutableMapOf<Int, String>()
            preObj?.entrySet()?.forEach { (k, v) ->
                val cIdx = k.toIntOrNull()
                val ch = v.asStringOrNull()
                if (cIdx != null && ch != null) preMap[cIdx] = ch
            }
            val exAns = obj.str("example_answer")
            val ans = ansObj?.str("$num") ?: exAns.orEmpty()
            CrosswordRow(
                number = num,
                clue = obj.str("clue").orEmpty(),
                startCol = obj.int("start_col") ?: 0,
                length = obj.int("length") ?: ans.length,
                solutionCharIndex = obj.int("solution_char_index") ?: 0,
                prefilled = preMap,
                exampleGiven = obj.bool("example_given") == true,
                answer = ans
            )
        }
        return CourseExercisePayload.CrosswordPayload(solCol, solWord, rows)
    }

    private fun buildStudyPrompt(
        uiComp: String,
        exObj: JsonObject,
        mediaList: List<CourseMedia>,
        mediaById: Map<String, CourseMedia>,
        grammarBoxText: String?,
        answersEl: JsonElement?
    ): CourseExercisePayload.StudyPromptPayload {
        val kind = when (uiComp) {
            "reading_comprehension" -> StudyKind.READING_COMPREHENSION
            "listening_pronunciation" -> StudyKind.LISTENING_PRONUNCIATION
            "writing_prompt" -> StudyKind.WRITING_PROMPT
            "grammar_reference" -> StudyKind.GRAMMAR_REFERENCE
            else -> StudyKind.SPEAKING_ROLEPLAY
        }

        val ansObj = answersEl?.asJsonObjectOrNull()
        val modelAnswer = if (answersEl != null && answersEl.isJsonPrimitive) answersEl.asString else null

        val rawItems = exObj.arr("items") ?: JsonArray()
        val items = mutableListOf<StudyPromptItem>()
        for ((idx, el) in rawItems.withIndex()) {
            val obj = el.asJsonObject
            val key = obj.str("number") ?: "${idx + 1}"

            // Handle structured grammar_reference items & special study items cleanly
            val grammarRefPair: Pair<String, String>? = when {
                obj.has("case") && obj.has("forms") -> {
                    val c = obj.str("case").orEmpty()
                    val f = obj.arr("forms")?.mapNotNull { it.asStringOrNull() }?.joinToString("  •  ").orEmpty()
                    c to f
                }
                obj.has("row_label") -> {
                    val rl = obj.str("row_label").orEmpty()
                    val cols = obj.entrySet()
                        .filter { it.key != "row_label" }
                        .mapNotNull { (k, v) -> v.asStringOrNull()?.let { "$k: $it" } }
                        .joinToString("\n")
                    rl to cols
                }
                obj.has("pattern") -> {
                    val pat = obj.str("pattern").orEmpty()
                    val rule = obj.str("rule").orEmpty()
                    val exs = obj.arr("examples")?.mapNotNull { eEl ->
                        eEl.asJsonObjectOrNull()?.str("sentence")?.let { "• $it" }
                    }?.joinToString("\n").orEmpty()
                    pat to listOf(rule, exs).filter { it.isNotBlank() }.joinToString("\n")
                }
                obj.has("verb") -> {
                    val v = obj.str("verb").orEmpty()
                    val sentence = listOfNotNull(
                        obj.str("nominativ"),
                        obj.str("verb_pos2"),
                        obj.str("dativ"),
                        obj.str("satzende")
                    ).filter { it.isNotBlank() }.joinToString(" ")
                    v to sentence
                }
                else -> null
            }

            val optionsPrompt = obj.arr("options")?.mapNotNull { optEl ->
                when {
                    optEl.isJsonPrimitive -> optEl.asString
                    optEl.isJsonObject -> {
                        val o = optEl.asJsonObject
                        val lbl = o.str("label") ?: o.str("letter") ?: ""
                        val txt = o.str("text").orEmpty()
                        val exMark = if (o.bool("checked_example") == true) " ✓" else ""
                        if (lbl.isNotBlank()) "$lbl) $txt$exMark" else "$txt$exMark"
                    }
                    else -> null
                }
            }?.takeIf { it.isNotEmpty() }?.joinToString("  /  ")

            val title = grammarRefPair?.first
                ?: obj.str("label")
                ?: obj.str("title")
                ?: "Úkol $key"
            val prompt = grammarRefPair?.second
                ?: obj.str("question")
                ?: obj.str("prompt")
                ?: obj.str("text")
                ?: obj.str("situation")
                ?: obj.str("target_label")
                ?: optionsPrompt
                ?: ""

            val img = obj.str("image_id")?.let { mediaById[it]?.assetPath }
            val exGiven = obj.bool("example_given") == true
            val exAns = obj.str("example_answer")
            val ansEl = ansObj?.get(key)
            val accepted = when {
                ansEl != null && ansEl.isJsonArray -> ansEl.asJsonArray.mapNotNull { it.asStringOrNull() }
                ansEl != null && ansEl.isJsonPrimitive -> listOf(ansEl.asString)
                exAns != null -> listOf(exAns)
                else -> emptyList()
            }
            items += StudyPromptItem(
                key = key,
                title = title,
                prompt = prompt,
                imagePath = img,
                exampleGiven = exGiven,
                exampleAnswer = exAns,
                acceptedAnswers = accepted
            )
        }

        if (items.isEmpty() && kind == StudyKind.GRAMMAR_REFERENCE && grammarBoxText != null) {
            items += StudyPromptItem(key = "ref", title = exObj.str("title") ?: "Gramatika", prompt = grammarBoxText)
        }
        if (items.isEmpty() && mediaList.isNotEmpty() && kind == StudyKind.SPEAKING_ROLEPLAY) {
            mediaList.forEachIndexed { idx, m ->
                items += StudyPromptItem(key = "${idx + 1}", title = "Situace ${idx + 1}", prompt = m.description, imagePath = m.assetPath)
            }
        }
        return CourseExercisePayload.StudyPromptPayload(kind, items, modelAnswer)
    }

    // =========================================================================
    // Gson helpers
    // =========================================================================
    private fun JsonObject.str(k: String): String? =
        get(k)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString

    private fun JsonObject.int(k: String): Int? =
        get(k)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asInt

    private fun JsonObject.bool(k: String): Boolean? =
        get(k)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asBoolean

    private fun JsonObject.arr(k: String): JsonArray? =
        get(k)?.takeIf { it.isJsonArray }?.asJsonArray

    private fun JsonObject.obj(k: String): JsonObject? =
        get(k)?.takeIf { it.isJsonObject }?.asJsonObject

    private fun JsonElement.asStringOrNull(): String? =
        if (!isJsonNull && isJsonPrimitive) asString else null

    private fun JsonElement.asJsonObjectOrNull(): JsonObject? =
        if (!isJsonNull && isJsonObject) asJsonObject else null

    private fun JsonElement.asJsonArrayOrNull(): JsonArray? =
        if (!isJsonNull && isJsonArray) asJsonArray else null
}
