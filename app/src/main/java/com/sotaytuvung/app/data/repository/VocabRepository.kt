package com.sotaytuvung.app.data.repository

import androidx.room.withTransaction
import com.sotaytuvung.app.data.local.AppDatabase
import com.sotaytuvung.app.data.local.DeckEntity
import com.sotaytuvung.app.data.local.SrsProgressEntity
import com.sotaytuvung.app.data.local.StudyLogEntity
import com.sotaytuvung.app.data.local.StudySettingsEntity
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.local.VocabCardWithSrs
import com.sotaytuvung.app.domain.model.DeckSummary
import com.sotaytuvung.app.domain.model.ProjectOverviewStats
import com.sotaytuvung.app.domain.model.SrsStatus
import com.sotaytuvung.app.domain.srs.SrsRating
import com.sotaytuvung.app.domain.srs.SrsScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class VocabRepository(private val db: AppDatabase) {

    fun observeDeckSummaries(projectId: Long, nowMillis: Long): Flow<List<DeckSummary>> {
        return db.deckDao().observeDeckSummaries(projectId, nowMillis).map { rows ->
            rows.map { row ->
                DeckSummary(
                    id = row.id,
                    projectId = row.projectId,
                    title = row.title,
                    levelTag = row.levelTag,
                    sortOrder = row.sortOrder,
                    isCompleted = row.isCompleted,
                    totalCards = row.totalCards,
                    newCards = row.newCards,
                    learningCards = row.learningCards,
                    dueCards = row.dueCards,
                    masteredCards = row.masteredCards,
                    exerciseCount = row.exerciseCount
                )
            }
        }
    }

    fun observeProjectStats(projectId: Long, nowMillis: Long): Flow<ProjectOverviewStats> {
        return db.srsProgressDao().observeProjectStats(projectId, nowMillis).map { row ->
            ProjectOverviewStats(
                totalCards = row.totalCards,
                newCards = row.newCards,
                dueCards = row.dueCards,
                learningCards = row.learningCards,
                masteredCards = row.masteredCards,
                hardFlaggedCards = row.hardFlaggedCards
            )
        }
    }

    fun observeDueCount(projectId: Long, nowMillis: Long): Flow<Int> =
        db.srsProgressDao().observeDueCount(projectId, nowMillis)

    fun observeCardsByDeck(deckId: Long): Flow<List<VocabCardWithSrs>> =
        db.vocabCardDao().observeWithSrsByDeck(deckId)

    fun observeCardsByProject(projectId: Long): Flow<List<VocabCardWithSrs>> =
        db.vocabCardDao().observeWithSrsByProject(projectId)

    suspend fun getDeck(deckId: Long): DeckEntity? = db.deckDao().getById(deckId)

    suspend fun getCardsByDeck(deckId: Long): List<VocabCardWithSrs> =
        db.vocabCardDao().getWithSrsByDeck(deckId)

    suspend fun getDueCardsByProject(projectId: Long, nowMillis: Long): List<VocabCardWithSrs> =
        db.vocabCardDao().getDueWithSrsByProject(projectId, nowMillis)

    suspend fun getExercisesByDeck(deckId: Long): List<com.sotaytuvung.app.data.local.ExerciseEntity> =
        db.exerciseDao().getByDeck(deckId)

    suspend fun getAllProjectCardsRaw(projectId: Long): List<VocabCardEntity> {
        val decks = db.deckDao().getByProject(projectId)
        return decks.flatMap { db.vocabCardDao().getByDeck(it.id) }
    }

    /**
     * Penalty link-back from Exercises -> SRS:
     * When user gets MCQ / Fill-blank / Typing wrong, find matching vocab_card in same deckId
     * by baseWord (case-insensitive) and mark isHardFlagged = true + nextReviewAt = now.
     */
    suspend fun flagCardHardByBaseWord(
        projectId: Long,
        deckId: Long,
        baseWord: String,
        fallbackCardId: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        db.withTransaction {
            val matched = if (baseWord.isNotBlank()) {
                db.vocabCardDao().findByWordInDeck(deckId, baseWord)
            } else null
            val targetCardId = matched?.id ?: fallbackCardId ?: return@withTransaction
            val existing = db.srsProgressDao().getProgress("vocab", targetCardId)
            db.srsProgressDao().upsert(
                SrsProgressEntity(
                    id = existing?.id ?: 0,
                    itemType = "vocab",
                    itemId = targetCardId,
                    projectId = projectId,
                    deckId = matched?.deckId ?: deckId,
                    status = SrsStatus.LEARNING.raw,
                    repetitions = 0,
                    intervalDays = 0,
                    easeFactor = ((existing?.easeFactor ?: 2.5f) - 0.1f).coerceAtLeast(1.3f),
                    lapses = (existing?.lapses ?: 0) + 1,
                    lastReviewedAt = nowMillis,
                    nextReviewAt = nowMillis,
                    isHardFlagged = true
                )
            )
        }
    }

    suspend fun recordExerciseCompleted(
        projectId: Long,
        deckId: Long? = null,
        markDeckComplete: Boolean = false
    ) {
        val today = LocalDate.now().toString()
        val yesterday = LocalDate.now().minusDays(1).toString()
        db.withTransaction {
            val existingLog = db.studyLogDao().getByDate(projectId, today)
            db.studyLogDao().upsert(
                StudyLogEntity(
                    id = existingLog?.id ?: 0,
                    projectId = projectId,
                    date = today,
                    cardsReviewed = existingLog?.cardsReviewed ?: 0,
                    exercisesCompleted = (existingLog?.exercisesCompleted ?: 0) + 1
                )
            )
            val settings = db.studySettingsDao().getByProject(projectId)
                ?: StudySettingsEntity(projectId = projectId)
            val nextStreak = when (settings.lastStudyDate) {
                today -> settings.streakCount.coerceAtLeast(1)
                yesterday -> settings.streakCount + 1
                else -> 1
            }
            if (settings.lastStudyDate != today || settings.streakCount != nextStreak) {
                db.studySettingsDao().upsert(
                    settings.copy(streakCount = nextStreak, lastStudyDate = today)
                )
            }
            if (markDeckComplete && deckId != null) {
                val deck = db.deckDao().getById(deckId)
                if (deck != null && !deck.isCompleted) {
                    db.deckDao().update(deck.copy(isCompleted = true))
                }
            }
        }
    }

    suspend fun updateUserSentence(cardId: Long, sentence: String) {
        val card = db.vocabCardDao().getById(cardId) ?: return
        db.vocabCardDao().update(
            card.copy(userSentence = sentence.trim().takeIf { it.isNotEmpty() })
        )
    }

    suspend fun createDeck(
        projectId: Long,
        title: String,
        levelTag: String? = null
    ): Long {
        val nextOrder = db.deckDao().getMaxSortOrder(projectId) + 1
        return db.deckDao().insert(
            DeckEntity(
                projectId = projectId,
                title = title.trim(),
                levelTag = levelTag?.trim()?.takeIf { it.isNotEmpty() },
                sortOrder = nextOrder
            )
        )
    }

    suspend fun addVocabCard(
        projectId: Long,
        deckId: Long,
        word: String,
        meaning: String,
        pos: String? = null,
        phonetic: String? = null,
        example: String? = null,
        exampleMeaning: String? = null,
        imagePath: String? = null
    ): Long {
        val nextOrder = db.vocabCardDao().getMaxSortOrder(deckId) + 1
        return db.withTransaction {
            val cardId = db.vocabCardDao().insert(
                VocabCardEntity(
                    deckId = deckId,
                    word = word.trim(),
                    meaning = meaning.trim(),
                    pos = pos?.trim()?.takeIf { it.isNotEmpty() },
                    phonetic = phonetic?.trim()?.takeIf { it.isNotEmpty() },
                    example = example?.trim()?.takeIf { it.isNotEmpty() },
                    exampleMeaning = exampleMeaning?.trim()?.takeIf { it.isNotEmpty() },
                    imagePath = imagePath?.takeIf { it.isNotBlank() },
                    sortOrder = nextOrder
                )
            )
            db.srsProgressDao().upsert(
                SrsProgressEntity(
                    itemType = "vocab",
                    itemId = cardId,
                    projectId = projectId,
                    deckId = deckId,
                    status = SrsStatus.NEW.raw
                )
            )
            cardId
        }
    }

    suspend fun updateVocabCard(card: VocabCardEntity) {
        db.vocabCardDao().update(
            card.copy(
                word = card.word.trim(),
                meaning = card.meaning.trim(),
                pos = card.pos?.trim()?.takeIf { it.isNotEmpty() },
                phonetic = card.phonetic?.trim()?.takeIf { it.isNotEmpty() },
                example = card.example?.trim()?.takeIf { it.isNotEmpty() },
                exampleMeaning = card.exampleMeaning?.trim()?.takeIf { it.isNotEmpty() },
                imagePath = card.imagePath?.takeIf { it.isNotBlank() },
                userSentence = card.userSentence?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }

    suspend fun deleteVocabCard(card: VocabCardEntity) {
        db.withTransaction {
            db.vocabCardDao().delete(card)
        }
    }

    suspend fun deleteDeck(deckId: Long) {
        val deck = db.deckDao().getById(deckId) ?: return
        db.deckDao().delete(deck)
    }

    suspend fun markDeckCompleted(deckId: Long, completed: Boolean) {
        val deck = db.deckDao().getById(deckId) ?: return
        db.deckDao().update(deck.copy(isCompleted = completed))
    }

    /**
     * Applies modified SM-2 rating, updates study_logs for today, and maintains the daily streak.
     */
    suspend fun reviewVocabCard(
        projectId: Long,
        card: VocabCardEntity,
        rating: SrsRating,
        nowMillis: Long = System.currentTimeMillis()
    ): SrsProgressEntity {
        val today = LocalDate.now().toString()
        val yesterday = LocalDate.now().minusDays(1).toString()

        return db.withTransaction {
            val current = db.srsProgressDao().getProgress("vocab", card.id)
            val result = SrsScheduler.schedule(current, rating, nowMillis)

            val updated = SrsProgressEntity(
                id = current?.id ?: 0,
                itemType = "vocab",
                itemId = card.id,
                projectId = projectId,
                deckId = card.deckId,
                status = result.status.raw,
                repetitions = result.repetitions,
                intervalDays = result.intervalDays,
                easeFactor = result.easeFactor,
                lapses = result.lapses,
                lastReviewedAt = nowMillis,
                nextReviewAt = result.nextReviewAt,
                isHardFlagged = result.isHardFlagged
            )
            val rowId = db.srsProgressDao().upsert(updated)

            // Study log increment
            val existingLog = db.studyLogDao().getByDate(projectId, today)
            db.studyLogDao().upsert(
                StudyLogEntity(
                    id = existingLog?.id ?: 0,
                    projectId = projectId,
                    date = today,
                    cardsReviewed = (existingLog?.cardsReviewed ?: 0) + 1,
                    exercisesCompleted = existingLog?.exercisesCompleted ?: 0
                )
            )

            // Streak maintenance
            val settings = db.studySettingsDao().getByProject(projectId)
                ?: StudySettingsEntity(projectId = projectId)
            val nextStreak = when (settings.lastStudyDate) {
                today -> settings.streakCount.coerceAtLeast(1)
                yesterday -> settings.streakCount + 1
                else -> 1
            }
            if (settings.lastStudyDate != today || settings.streakCount != nextStreak) {
                db.studySettingsDao().upsert(
                    settings.copy(
                        streakCount = nextStreak,
                        lastStudyDate = today
                    )
                )
            }

            updated.copy(id = if (updated.id > 0) updated.id else rowId)
        }
    }
}
