package com.sotaytuvung.app.data.parser

import java.text.Normalizer
import java.util.Locale

object ColumnAutoMapper {

    fun autoMapVocabHeaders(headers: List<String>): Map<VocabField, Int?> {
        val normalized = headers.map { normalizeHeader(it) }
        val usedIndices = mutableSetOf<Int>()
        val result = LinkedHashMap<VocabField, Int?>()

        // First pass: exact alias match
        for (field in VocabField.entries) {
            val matchIdx = normalized.indexOfFirst { h ->
                h.isNotEmpty() && field.aliases.any { alias -> normalizeHeader(alias) == h }
            }
            if (matchIdx >= 0 && usedIndices.add(matchIdx)) {
                result[field] = matchIdx
            } else {
                result[field] = null
            }
        }

        // Second pass: relaxed contains match for still-unmapped fields
        for (field in VocabField.entries) {
            if (result[field] != null) continue
            val matchIdx = normalized.withIndex().firstOrNull { (idx, h) ->
                idx !in usedIndices && h.isNotEmpty() && field.aliases.any { alias ->
                    val na = normalizeHeader(alias)
                    na.length >= 3 && (h.contains(na) || na.contains(h))
                }
            }?.index
            if (matchIdx != null && usedIndices.add(matchIdx)) {
                result[field] = matchIdx
            }
        }

        // Fallback for 2-column headerless-style spreadsheets
        if (result[VocabField.WORD] == null && headers.isNotEmpty() && 0 !in usedIndices) {
            result[VocabField.WORD] = 0
        }
        if (result[VocabField.MEANING] == null && headers.size >= 2 && 1 !in usedIndices) {
            result[VocabField.MEANING] = 1
        }
        return result
    }

    fun buildVocabPreview(
        sheet: ParsedSheet,
        mapping: Map<VocabField, Int?>,
        defaultLesson: String,
        zipImages: Map<String, ByteArray>,
        manualImageAssignments: Map<String, Int> // imageId -> target sourceRowNumber
    ): Pair<List<MappedVocabPreviewRow>, List<String>> {
        val warnings = mutableListOf<String>()
        val rows = mutableListOf<MappedVocabPreviewRow>()

        val embeddedByRow = LinkedHashMap<Int, ParsedEmbeddedImage>()
        for (img in sheet.embeddedImages) {
            val targetRow = manualImageAssignments[img.id] ?: img.rowNumber1Based
            if (targetRow != null) {
                embeddedByRow[targetRow] = img
            }
        }

        var missingWordCount = 0
        var missingMeaningCount = 0

        for ((rowNo, cells) in sheet.dataRowEntries) {
            val word = cellAt(cells, mapping[VocabField.WORD]).trim()
            val meaning = cellAt(cells, mapping[VocabField.MEANING]).trim()
            if (word.isEmpty() && meaning.isEmpty()) continue
            if (word.isEmpty()) {
                missingWordCount++
                continue
            }
            if (meaning.isEmpty()) {
                missingMeaningCount++
                continue
            }

            val lesson = cellAt(cells, mapping[VocabField.LESSON]).trim().ifBlank { defaultLesson }
            val imageFile = cellAt(cells, mapping[VocabField.IMAGE_FILE]).trim().ifBlank { null }

            val embeddedImg = embeddedByRow[rowNo]
            val zipImgBytes = if (embeddedImg == null && !imageFile.isNullOrBlank()) {
                val keyFull = imageFile.replace('\\', '/').trimStart('/').lowercase(Locale.ROOT)
                val keyBase = keyFull.substringAfterLast('/')
                zipImages[keyFull] ?: zipImages[keyBase]
            } else null

            rows.add(
                MappedVocabPreviewRow(
                    sourceRowNumber = rowNo,
                    lesson = lesson,
                    word = word,
                    meaning = meaning,
                    pos = cellAt(cells, mapping[VocabField.POS]).trim().ifBlank { null },
                    phonetic = cellAt(cells, mapping[VocabField.PHONETIC]).trim().ifBlank { null },
                    example = cellAt(cells, mapping[VocabField.EXAMPLE]).trim().ifBlank { null },
                    exampleMeaning = cellAt(cells, mapping[VocabField.EXAMPLE_MEANING]).trim().ifBlank { null },
                    imageFile = imageFile,
                    imageUrl = cellAt(cells, mapping[VocabField.IMAGE_URL]).trim().ifBlank { null },
                    imagePrompt = cellAt(cells, mapping[VocabField.IMAGE_PROMPT]).trim().ifBlank { null },
                    levelTag = cellAt(cells, mapping[VocabField.LEVEL_TAG]).trim().ifBlank { null },
                    matchedImageBytes = embeddedImg?.bytes ?: zipImgBytes,
                    matchedImageLabel = embeddedImg?.sourceName ?: if (zipImgBytes != null) imageFile else null
                )
            )
        }

        if (missingWordCount > 0) {
            warnings.add("Bỏ qua $missingWordCount dòng thiếu cột từ vựng (word).")
        }
        if (missingMeaningCount > 0) {
            warnings.add("Bỏ qua $missingMeaningCount dòng thiếu nghĩa (meaning).")
        }
        return rows to warnings
    }

    fun buildExercisePreview(
        sheet: ParsedSheet?,
        defaultLesson: String
    ): Pair<List<MappedExercisePreviewRow>, List<String>> {
        if (sheet == null) return emptyList<MappedExercisePreviewRow>() to emptyList()
        val headers = sheet.headers.map { normalizeHeader(it) }
        fun findCol(vararg aliases: String): Int? =
            headers.indexOfFirst { h -> aliases.any { normalizeHeader(it) == h } }.takeIf { it >= 0 }

        val lessonCol = findCol("lesson", "deck", "day", "bai hoc")
        val orderCol = findCol("order_no", "order", "stt", "no")
        val typeCol = findCol("type", "loai")
        val questionCol = findCol("question", "cau hoi", "prompt")
        val baseWordCol = findCol("base_word", "base word", "word", "tu goc")
        val answerCol = findCol("answer", "dap an")
        val distractorsCol = findCol("distractors", "options", "nhieu")
        val hintCol = findCol("form_hint", "form hint", "hint", "goi y")

        if (questionCol == null || answerCol == null) {
            return emptyList<MappedExercisePreviewRow>() to listOf(
                "Sheet bài tập \"${sheet.name}\" thiếu cột question hoặc answer."
            )
        }

        val items = mutableListOf<MappedExercisePreviewRow>()
        val warnings = mutableListOf<String>()
        var missingBlankCount = 0

        for ((idx, entry) in sheet.dataRowEntries.withIndex()) {
            val rowNo = entry.key
            val cells = entry.value
            val question = cellAt(cells, questionCol).trim()
            val answer = cellAt(cells, answerCol).trim()
            if (question.isEmpty() || answer.isEmpty()) continue

            val rawType = cellAt(cells, typeCol).trim().lowercase(Locale.ROOT).let {
                when (it) {
                    "fill_blank", "fill", "blank" -> "fill_blank"
                    "mcq", "multiple_choice" -> "mcq"
                    else -> "both"
                }
            }
            if (!question.contains("___")) {
                missingBlankCount++
            }
            val baseWord = cellAt(cells, baseWordCol).trim().ifBlank {
                answer.substringBefore('/').trim()
            }
            val lesson = cellAt(cells, lessonCol).trim().ifBlank { defaultLesson }
            val orderNo = cellAt(cells, orderCol).trim().toIntOrNull() ?: (idx + 1)

            items.add(
                MappedExercisePreviewRow(
                    sourceRowNumber = rowNo,
                    lesson = lesson,
                    orderNo = orderNo,
                    type = rawType,
                    question = question,
                    baseWord = baseWord,
                    answer = answer,
                    distractors = cellAt(cells, distractorsCol).trim().ifBlank { null },
                    formHint = cellAt(cells, hintCol).trim().ifBlank { null }
                )
            )
        }

        if (missingBlankCount > 0) {
            warnings.add("Có $missingBlankCount câu bài tập không chứa dấu chỗ trống ___.")
        }
        return items to warnings
    }

    private fun cellAt(cells: List<String>, colIndex: Int?): String {
        if (colIndex == null || colIndex < 0 || colIndex >= cells.size) return ""
        return cells[colIndex]
    }

    private fun normalizeHeader(raw: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
        val noAccent = Normalizer.normalize(lower, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
        return noAccent.replace(Regex("[^a-z0-9]+"), " ").trim()
    }
}
