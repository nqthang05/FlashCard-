package com.sotaytuvung.app.data.parser

enum class DuplicatePolicy(val label: String, val description: String) {
    SKIP("Bỏ qua", "Giữ nguyên từ đã có trong bài học"),
    OVERWRITE("Ghi đè", "Cập nhật nghĩa, ví dụ và ảnh mới"),
    MERGE("Gộp nghĩa", "Nối nghĩa mới nếu chưa có trong nghĩa cũ")
}

enum class VocabField(val label: String, val required: Boolean, val aliases: List<String>) {
    WORD("Từ vựng (word)", true, listOf("word", "term", "vocab", "tu vung", "từ vựng", "tu", "từ", "hanzi", "kanji", "korean", "english", "front")),
    MEANING("Nghĩa (meaning)", true, listOf("meaning", "definition", "nghia", "nghĩa", "nghia tieng viet", "nghĩa tiếng việt", "vietnamese", "back", "translation")),
    LESSON("Bài học (lesson)", false, listOf("lesson", "deck", "unit", "day", "bai", "bài", "bai hoc", "bài học", "bo the", "bộ thẻ", "chu de", "chủ đề")),
    POS("Từ loại (pos)", false, listOf("pos", "part of speech", "part_of_speech", "type", "tu loai", "từ loại", "loai tu", "loại từ")),
    PHONETIC("Phiên âm (ipa)", false, listOf("ipa", "phonetic", "pinyin", "romaji", "pronunciation", "phien am", "phiên âm", "cach doc", "cách đọc")),
    EXAMPLE("Ví dụ (example)", false, listOf("example", "sentence", "example_sentence", "vi du", "ví dụ", "cau vi du", "câu ví dụ")),
    EXAMPLE_MEANING("Nghĩa ví dụ", false, listOf("example_meaning", "example meaning", "example_vi", "nghia vi du", "nghĩa ví dụ", "dich vi du", "dịch ví dụ")),
    IMAGE_FILE("File ảnh (image_file)", false, listOf("image_file", "image file", "image", "img", "file anh", "file ảnh", "anh", "ảnh", "picture")),
    IMAGE_URL("URL ảnh (image_url)", false, listOf("image_url", "image url", "img_url", "url", "link anh", "link ảnh")),
    IMAGE_PROMPT("Gợi ý ảnh AI", false, listOf("image_prompt", "image prompt", "prompt", "ai_prompt")),
    LEVEL_TAG("Cấp độ (level_tag)", false, listOf("level_tag", "level tag", "level", "cap do", "cấp độ", "hsk", "jlpt", "toeic", "topik", "cefr"))
}

data class ParsedEmbeddedImage(
    val id: String,
    val sourceName: String,
    val bytes: ByteArray,
    /** 1-based worksheet row number if anchored, or null if unmapped. */
    val rowNumber1Based: Int?
) {
    override fun equals(other: Any?): Boolean =
        other is ParsedEmbeddedImage && id == other.id

    override fun hashCode(): Int = id.hashCode()
}

data class ParsedSheet(
    val name: String,
    /** Map from 1-based row number to list of cell strings (0-based column index). */
    val rowsByNumber: LinkedHashMap<Int, List<String>>,
    /** Floating or richData embedded images belonging to this sheet. */
    val embeddedImages: List<ParsedEmbeddedImage> = emptyList(),
    /** Header row number (usually 1). */
    val headerRowNumber: Int = 1,
    val headers: List<String> = emptyList()
) {
    val dataRowEntries: List<Map.Entry<Int, List<String>>>
        get() = rowsByNumber.entries.filter { (rowNo, cells) ->
            rowNo > headerRowNumber && cells.any { it.isNotBlank() }
        }
}

data class ParsedImportBundle(
    val fileName: String,
    val defaultDeckTitle: String,
    val sheets: List<ParsedSheet>,
    /** External images bundled inside a .zip archive, keyed by lowercase filename/basename. */
    val zipImagesByName: Map<String, ByteArray> = emptyMap(),
    val warnings: List<String> = emptyList()
)

data class MappedVocabPreviewRow(
    val sourceRowNumber: Int,
    val lesson: String,
    val word: String,
    val meaning: String,
    val pos: String?,
    val phonetic: String?,
    val example: String?,
    val exampleMeaning: String?,
    val imageFile: String?,
    val imageUrl: String?,
    val imagePrompt: String?,
    val levelTag: String?,
    val matchedImageBytes: ByteArray? = null,
    val matchedImageLabel: String? = null
)

data class MappedExercisePreviewRow(
    val sourceRowNumber: Int,
    val lesson: String,
    val orderNo: Int,
    val type: String,
    val question: String,
    val baseWord: String,
    val answer: String,
    val distractors: String?,
    val formHint: String?
)

data class ImportExecutionResult(
    val decksCreated: Int,
    val cardsInserted: Int,
    val cardsUpdated: Int,
    val cardsMerged: Int,
    val cardsSkipped: Int,
    val exercisesInserted: Int,
    val imagesSaved: Int,
    val remoteImagesDownloaded: Int,
    val warnings: List<String>
)
