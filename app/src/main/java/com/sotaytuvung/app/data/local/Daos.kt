package com.sotaytuvung.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY created_at ASC, id ASC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProjectEntity?

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(project: ProjectEntity): Long

    @Update
    suspend fun update(project: ProjectEntity)

    @Delete
    suspend fun delete(project: ProjectEntity)
}

@Dao
interface DeckDao {
    @Query(
        """
        SELECT 
            d.id,
            d.project_id,
            d.title,
            d.level_tag,
            d.sort_order,
            d.is_completed,
            COUNT(DISTINCT c.id) AS total_cards,
            SUM(CASE WHEN c.id IS NOT NULL AND (s.id IS NULL OR s.status = 'NEW') THEN 1 ELSE 0 END) AS new_cards,
            SUM(CASE WHEN s.status = 'LEARNING' OR s.is_hard_flagged = 1 THEN 1 ELSE 0 END) AS learning_cards,
            SUM(CASE WHEN s.next_review_at IS NOT NULL AND s.next_review_at <= :nowMillis THEN 1 ELSE 0 END) AS due_cards,
            SUM(CASE WHEN s.status = 'MASTERED' THEN 1 ELSE 0 END) AS mastered_cards,
            (SELECT COUNT(*) FROM exercises e WHERE e.deck_id = d.id) AS exercise_count
        FROM decks d
        LEFT JOIN vocab_cards c ON c.deck_id = d.id
        LEFT JOIN srs_progress s ON s.item_type = 'vocab' AND s.item_id = c.id
        WHERE d.project_id = :projectId
        GROUP BY d.id
        ORDER BY d.sort_order ASC, d.id ASC
        """
    )
    fun observeDeckSummaries(projectId: Long, nowMillis: Long): Flow<List<DeckSummaryRow>>

    @Query("SELECT * FROM decks WHERE project_id = :projectId ORDER BY sort_order ASC, id ASC")
    fun observeByProject(projectId: Long): Flow<List<DeckEntity>>

    @Query("SELECT * FROM decks WHERE project_id = :projectId ORDER BY sort_order ASC, id ASC")
    suspend fun getByProject(projectId: Long): List<DeckEntity>

    @Query("SELECT * FROM decks WHERE id = :deckId LIMIT 1")
    suspend fun getById(deckId: Long): DeckEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM decks WHERE project_id = :projectId")
    suspend fun getMaxSortOrder(projectId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(deck: DeckEntity): Long

    @Update
    suspend fun update(deck: DeckEntity)

    @Delete
    suspend fun delete(deck: DeckEntity)
}

@Dao
interface VocabCardDao {
    @Query("SELECT * FROM vocab_cards WHERE deck_id = :deckId ORDER BY sort_order ASC, id ASC")
    fun observeByDeck(deckId: Long): Flow<List<VocabCardEntity>>

    @Query("SELECT * FROM vocab_cards WHERE deck_id = :deckId ORDER BY sort_order ASC, id ASC")
    suspend fun getByDeck(deckId: Long): List<VocabCardEntity>

    @Query("SELECT * FROM vocab_cards WHERE id = :cardId LIMIT 1")
    suspend fun getById(cardId: Long): VocabCardEntity?

    @Query(
        """
        SELECT 
            c.*,
            s.id AS srs_id,
            s.project_id AS srs_project_id,
            s.status AS srs_status,
            s.repetitions AS srs_repetitions,
            s.interval_days AS srs_interval_days,
            s.ease_factor AS srs_ease_factor,
            s.lapses AS srs_lapses,
            s.last_reviewed_at AS srs_last_reviewed_at,
            s.next_review_at AS srs_next_review_at,
            s.is_hard_flagged AS srs_is_hard_flagged,
            d.title AS deck_title
        FROM vocab_cards c
        INNER JOIN decks d ON d.id = c.deck_id
        LEFT JOIN srs_progress s ON s.item_type = 'vocab' AND s.item_id = c.id
        WHERE c.deck_id = :deckId
        ORDER BY c.sort_order ASC, c.id ASC
        """
    )
    fun observeWithSrsByDeck(deckId: Long): Flow<List<VocabCardWithSrs>>

    @Query(
        """
        SELECT 
            c.*,
            s.id AS srs_id,
            s.project_id AS srs_project_id,
            s.status AS srs_status,
            s.repetitions AS srs_repetitions,
            s.interval_days AS srs_interval_days,
            s.ease_factor AS srs_ease_factor,
            s.lapses AS srs_lapses,
            s.last_reviewed_at AS srs_last_reviewed_at,
            s.next_review_at AS srs_next_review_at,
            s.is_hard_flagged AS srs_is_hard_flagged,
            d.title AS deck_title
        FROM vocab_cards c
        INNER JOIN decks d ON d.id = c.deck_id
        LEFT JOIN srs_progress s ON s.item_type = 'vocab' AND s.item_id = c.id
        WHERE d.project_id = :projectId
        ORDER BY COALESCE(s.next_review_at, 9223372036854775807) ASC, c.id ASC
        """
    )
    fun observeWithSrsByProject(projectId: Long): Flow<List<VocabCardWithSrs>>

    @Query(
        """
        SELECT 
            c.*,
            s.id AS srs_id,
            s.project_id AS srs_project_id,
            s.status AS srs_status,
            s.repetitions AS srs_repetitions,
            s.interval_days AS srs_interval_days,
            s.ease_factor AS srs_ease_factor,
            s.lapses AS srs_lapses,
            s.last_reviewed_at AS srs_last_reviewed_at,
            s.next_review_at AS srs_next_review_at,
            s.is_hard_flagged AS srs_is_hard_flagged,
            d.title AS deck_title
        FROM vocab_cards c
        INNER JOIN decks d ON d.id = c.deck_id
        LEFT JOIN srs_progress s ON s.item_type = 'vocab' AND s.item_id = c.id
        WHERE c.deck_id = :deckId
        ORDER BY c.sort_order ASC, c.id ASC
        """
    )
    suspend fun getWithSrsByDeck(deckId: Long): List<VocabCardWithSrs>

    @Query(
        """
        SELECT 
            c.*,
            s.id AS srs_id,
            s.project_id AS srs_project_id,
            s.status AS srs_status,
            s.repetitions AS srs_repetitions,
            s.interval_days AS srs_interval_days,
            s.ease_factor AS srs_ease_factor,
            s.lapses AS srs_lapses,
            s.last_reviewed_at AS srs_last_reviewed_at,
            s.next_review_at AS srs_next_review_at,
            s.is_hard_flagged AS srs_is_hard_flagged,
            d.title AS deck_title
        FROM vocab_cards c
        INNER JOIN decks d ON d.id = c.deck_id
        LEFT JOIN srs_progress s ON s.item_type = 'vocab' AND s.item_id = c.id
        WHERE d.project_id = :projectId
          AND (
              (s.next_review_at IS NOT NULL AND s.next_review_at <= :nowMillis)
              OR s.is_hard_flagged = 1
          )
        ORDER BY s.is_hard_flagged DESC, COALESCE(s.next_review_at, 0) ASC
        """
    )
    suspend fun getDueWithSrsByProject(projectId: Long, nowMillis: Long): List<VocabCardWithSrs>

    @Query("SELECT * FROM vocab_cards WHERE deck_id = :deckId AND LOWER(TRIM(word)) = LOWER(TRIM(:word)) LIMIT 1")
    suspend fun findByWordInDeck(deckId: Long, word: String): VocabCardEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM vocab_cards WHERE deck_id = :deckId")
    suspend fun getMaxSortOrder(deckId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(card: VocabCardEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(cards: List<VocabCardEntity>): List<Long>

    @Update
    suspend fun update(card: VocabCardEntity)

    @Delete
    suspend fun delete(card: VocabCardEntity)
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE deck_id = :deckId ORDER BY order_no ASC, id ASC")
    fun observeByDeck(deckId: Long): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE deck_id = :deckId ORDER BY order_no ASC, id ASC")
    suspend fun getByDeck(deckId: Long): List<ExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(exercises: List<ExerciseEntity>): List<Long>

    @Query("DELETE FROM exercises WHERE deck_id = :deckId")
    suspend fun deleteByDeck(deckId: Long)
}

@Dao
interface SrsProgressDao {
    @Query(
        """
        SELECT
            COUNT(c.id) AS total_cards,
            SUM(CASE WHEN s.id IS NULL OR s.status = 'NEW' THEN 1 ELSE 0 END) AS new_cards,
            SUM(CASE WHEN s.next_review_at IS NOT NULL AND s.next_review_at <= :nowMillis THEN 1 ELSE 0 END) AS due_cards,
            SUM(CASE WHEN s.status = 'LEARNING' OR s.is_hard_flagged = 1 THEN 1 ELSE 0 END) AS learning_cards,
            SUM(CASE WHEN s.status = 'MASTERED' THEN 1 ELSE 0 END) AS mastered_cards,
            SUM(CASE WHEN s.is_hard_flagged = 1 THEN 1 ELSE 0 END) AS hard_flagged_cards
        FROM vocab_cards c
        INNER JOIN decks d ON d.id = c.deck_id
        LEFT JOIN srs_progress s ON s.item_type = 'vocab' AND s.item_id = c.id
        WHERE d.project_id = :projectId
        """
    )
    fun observeProjectStats(projectId: Long, nowMillis: Long): Flow<ProjectStatsRow>

    @Query("SELECT COUNT(*) FROM srs_progress WHERE project_id = :projectId AND next_review_at IS NOT NULL AND next_review_at <= :nowMillis")
    fun observeDueCount(projectId: Long, nowMillis: Long): Flow<Int>

    @Query("SELECT * FROM srs_progress WHERE item_type = :itemType AND item_id = :itemId LIMIT 1")
    suspend fun getProgress(itemType: String, itemId: Long): SrsProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: SrsProgressEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<SrsProgressEntity>)
}

@Dao
interface StudySettingsDao {
    @Query("SELECT * FROM study_settings WHERE project_id = :projectId LIMIT 1")
    fun observeByProject(projectId: Long): Flow<StudySettingsEntity?>

    @Query("SELECT * FROM study_settings WHERE project_id = :projectId LIMIT 1")
    suspend fun getByProject(projectId: Long): StudySettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: StudySettingsEntity)
}

@Dao
interface GrammarNoteDao {
    @Query("SELECT * FROM grammar_notes WHERE project_id = :projectId ORDER BY id ASC")
    fun observeByProject(projectId: Long): Flow<List<GrammarNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: GrammarNoteEntity): Long
}

@Dao
interface StudyLogDao {
    @Query("SELECT * FROM study_logs WHERE project_id = :projectId ORDER BY date DESC LIMIT 30")
    fun observeRecent(projectId: Long): Flow<List<StudyLogEntity>>

    @Query("SELECT * FROM study_logs WHERE project_id = :projectId AND date = :date LIMIT 1")
    suspend fun getByDate(projectId: Long, date: String): StudyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: StudyLogEntity): Long
}
