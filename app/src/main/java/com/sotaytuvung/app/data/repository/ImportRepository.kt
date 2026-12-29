package com.sotaytuvung.app.data.repository

import androidx.room.withTransaction
import com.sotaytuvung.app.data.local.AppDatabase
import com.sotaytuvung.app.data.local.DeckEntity
import com.sotaytuvung.app.data.local.ExerciseEntity
import com.sotaytuvung.app.data.local.SrsProgressEntity
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.media.ImageStorageManager
import com.sotaytuvung.app.data.parser.DuplicatePolicy
import com.sotaytuvung.app.data.parser.ImportExecutionResult
import com.sotaytuvung.app.data.parser.MappedExercisePreviewRow
import com.sotaytuvung.app.data.parser.MappedVocabPreviewRow
import com.sotaytuvung.app.domain.model.SrsStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class ImportRepository(
    private val db: AppDatabase,
    private val imageStorage: ImageStorageManager
) {

    /**
     * Imports mapped vocab & exercise rows into a Project.
     * - Deduplication strictly scoped per lesson (Deck), never across the entire Project.
     * - Embedded / ZIP images are compressed to WebP (<= 640px, 80%).
     * - Remote image URLs are ONLY fetched when downloadRemoteImages = true (explicit user opt-in).
     */
    suspend fun executeImport(
        projectId: Long,
        vocabRows: List<MappedVocabPreviewRow>,
        exerciseRows: List<MappedExercisePreviewRow>,
        duplicatePolicy: DuplicatePolicy,
        downloadRemoteImages: Boolean
    ): ImportExecutionResult = withContext(Dispatchers.IO) {
        val warnings = mutableListOf<String>()
        var decksCreated = 0
        var cardsInserted = 0
        var cardsUpdated = 0
        var cardsMerged = 0
        var cardsSkipped = 0
        var exercisesInserted = 0
        var imagesSaved = 0
        var remoteDownloaded = 0

        // Pre-compress matched embedded/zip images (or download URLs if opted in) outside DB transaction
        val savedImagePathByRow = mutableMapOf<Int, String>()
        for (row in vocabRows) {
            val localBytes = row.matchedImageBytes
            if (localBytes != null) {
                val path = imageStorage.saveCompressedWebp(localBytes)
                if (path != null) {
                    savedImagePathByRow[row.sourceRowNumber] = path
                    imagesSaved++
                }
            } else if (downloadRemoteImages && !row.imageUrl.isNullOrBlank() &&
                (row.imageUrl.startsWith("http://") || row.imageUrl.startsWith("https://"))
            ) {
                val remoteBytes = downloadImageBytes(row.imageUrl)
                if (remoteBytes != null) {
                    val path = imageStorage.saveCompressedWebp(remoteBytes)
                    if (path != null) {
                        savedImagePathByRow[row.sourceRowNumber] = path
                        imagesSaved++
                        remoteDownloaded++
                    }
                } else {
                    warnings.add("Không tải được ảnh URL cho từ \"${row.word}\".")
                }
            }
        }

        db.withTransaction {
            val deckDao = db.deckDao()
            val cardDao = db.vocabCardDao()
            val srsDao = db.srsProgressDao()
            val exerciseDao = db.exerciseDao()

            // Map existing decks by lowercase title within this project
            val currentDeckMap = deckDao.getByProject(projectId)
                .associateBy { it.title.trim().lowercase(Locale.ROOT) }
                .toMutableMap()
            var nextDeckSort = deckDao.getMaxSortOrder(projectId) + 1

            suspend fun getOrCreateDeck(lessonTitle: String, levelTag: String?): DeckEntity {
                val cleanTitle = lessonTitle.trim().ifBlank { "Bài học mới" }
                val key = cleanTitle.lowercase(Locale.ROOT)
                currentDeckMap[key]?.let { return it }

                val newId = deckDao.insert(
                    DeckEntity(
                        projectId = projectId,
                        title = cleanTitle,
                        levelTag = levelTag?.trim()?.takeIf { it.isNotEmpty() },
                        sortOrder = nextDeckSort++
                    )
                )
                val created = DeckEntity(
                    id = newId,
                    projectId = projectId,
                    title = cleanTitle,
                    levelTag = levelTag,
                    sortOrder = nextDeckSort - 1
                )
                currentDeckMap[key] = created
                decksCreated++
                return created
            }

            val vocabByLesson = vocabRows.groupBy { it.lesson.trim().ifBlank { "Bài học mới" } }
            for ((lessonTitle, lessonRows) in vocabByLesson) {
                val firstLevel = lessonRows.firstNotNullOfOrNull { it.levelTag }
                val deck = getOrCreateDeck(lessonTitle, firstLevel)
                val existingCardsInDeck = cardDao.getByDeck(deck.id)
                    .associateBy { it.word.trim().lowercase(Locale.ROOT) }
                    .toMutableMap()
                var nextCardSort = cardDao.getMaxSortOrder(deck.id) + 1

                for (row in lessonRows) {
                    val wordKey = row.word.trim().lowercase(Locale.ROOT)
                    val existing = existingCardsInDeck[wordKey]
                    val newImgPath = savedImagePathByRow[row.sourceRowNumber]

                    if (existing == null) {
                        val cardId = cardDao.insert(
                            VocabCardEntity(
                                deckId = deck.id,
                                word = row.word.trim(),
                                meaning = row.meaning.trim(),
                                pos = row.pos,
                                phonetic = row.phonetic,
                                example = row.example,
                                exampleMeaning = row.exampleMeaning,
                                imagePath = newImgPath,
                                imagePrompt = row.imagePrompt,
                                sortOrder = nextCardSort++
                            )
                        )
                        srsDao.upsert(
                            SrsProgressEntity(
                                itemType = "vocab",
                                itemId = cardId,
                                projectId = projectId,
                                deckId = deck.id,
                                status = SrsStatus.NEW.raw
                            )
                        )
                        existingCardsInDeck[wordKey] = VocabCardEntity(
                            id = cardId,
                            deckId = deck.id,
                            word = row.word.trim(),
                            meaning = row.meaning.trim(),
                            imagePath = newImgPath
                        )
                        cardsInserted++
                    } else {
                        when (duplicatePolicy) {
                            DuplicatePolicy.SKIP -> {
                                if (newImgPath != null) imageStorage.deleteImage(newImgPath)
                                cardsSkipped++
                            }

                            DuplicatePolicy.OVERWRITE -> {
                                if (newImgPath != null && existing.imagePath != null) {
                                    imageStorage.deleteImage(existing.imagePath)
                                }
                                cardDao.update(
                                    existing.copy(
                                        meaning = row.meaning.trim(),
                                        pos = row.pos ?: existing.pos,
                                        phonetic = row.phonetic ?: existing.phonetic,
                                        example = row.example ?: existing.example,
                                        exampleMeaning = row.exampleMeaning ?: existing.exampleMeaning,
                                        imagePath = newImgPath ?: existing.imagePath,
                                        imagePrompt = row.imagePrompt ?: existing.imagePrompt
                                    )
                                )
                                cardsUpdated++
                            }

                            DuplicatePolicy.MERGE -> {
                                val mergedMeaning = mergeMeanings(existing.meaning, row.meaning)
                                val resolvedImg = existing.imagePath ?: newImgPath
                                if (existing.imagePath != null && newImgPath != null) {
                                    imageStorage.deleteImage(newImgPath)
                                }
                                cardDao.update(
                                    existing.copy(
                                        meaning = mergedMeaning,
                                        pos = existing.pos ?: row.pos,
                                        phonetic = existing.phonetic ?: row.phonetic,
                                        example = existing.example ?: row.example,
                                        exampleMeaning = existing.exampleMeaning ?: row.exampleMeaning,
                                        imagePath = resolvedImg,
                                        imagePrompt = existing.imagePrompt ?: row.imagePrompt
                                    )
                                )
                                cardsMerged++
                            }
                        }
                    }
                }
            }

            // Insert exercises linked to decks by lesson title
            val exercisesByLesson = exerciseRows.groupBy { it.lesson.trim().ifBlank { "Bài học mới" } }
            for ((lessonTitle, list) in exercisesByLesson) {
                val deck = getOrCreateDeck(lessonTitle, null)
                val entities = list.map { ex ->
                    ExerciseEntity(
                        deckId = deck.id,
                        orderNo = ex.orderNo,
                        type = ex.type,
                        question = ex.question,
                        baseWord = ex.baseWord,
                        answer = ex.answer,
                        distractors = ex.distractors,
                        formHint = ex.formHint
                    )
                }
                if (entities.isNotEmpty()) {
                    exerciseDao.insertAll(entities)
                    exercisesInserted += entities.size
                }
            }
        }

        ImportExecutionResult(
            decksCreated = decksCreated,
            cardsInserted = cardsInserted,
            cardsUpdated = cardsUpdated,
            cardsMerged = cardsMerged,
            cardsSkipped = cardsSkipped,
            exercisesInserted = exercisesInserted,
            imagesSaved = imagesSaved,
            remoteImagesDownloaded = remoteDownloaded,
            warnings = warnings
        )
    }

    private fun mergeMeanings(oldMeaning: String, newMeaning: String): String {
        val oldClean = oldMeaning.trim()
        val newClean = newMeaning.trim()
        if (newClean.isEmpty()) return oldClean
        if (oldClean.isEmpty()) return newClean
        if (oldClean.lowercase(Locale.ROOT).contains(newClean.lowercase(Locale.ROOT))) {
            return oldClean
        }
        return "$oldClean; $newClean"
    }

    private fun downloadImageBytes(urlString: String): ByteArray? {
        return runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.use { it.readBytes() }
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
