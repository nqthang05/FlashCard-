package com.sotaytuvung.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation

data class DeckSummaryRow(
    val id: Long,
    @ColumnInfo(name = "project_id") val projectId: Long,
    val title: String,
    @ColumnInfo(name = "level_tag") val levelTag: String?,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean,
    @ColumnInfo(name = "total_cards") val totalCards: Int,
    @ColumnInfo(name = "new_cards") val newCards: Int,
    @ColumnInfo(name = "learning_cards") val learningCards: Int,
    @ColumnInfo(name = "due_cards") val dueCards: Int,
    @ColumnInfo(name = "mastered_cards") val masteredCards: Int,
    @ColumnInfo(name = "exercise_count") val exerciseCount: Int
)

data class ProjectStatsRow(
    @ColumnInfo(name = "total_cards") val totalCards: Int,
    @ColumnInfo(name = "new_cards") val newCards: Int,
    @ColumnInfo(name = "due_cards") val dueCards: Int,
    @ColumnInfo(name = "learning_cards") val learningCards: Int,
    @ColumnInfo(name = "mastered_cards") val masteredCards: Int,
    @ColumnInfo(name = "hard_flagged_cards") val hardFlaggedCards: Int
)

data class VocabCardWithSrs(
    @Embedded val card: VocabCardEntity,
    @ColumnInfo(name = "srs_id") val srsId: Long?,
    @ColumnInfo(name = "srs_project_id") val srsProjectId: Long?,
    @ColumnInfo(name = "srs_status") val srsStatus: String?,
    @ColumnInfo(name = "srs_repetitions") val srsRepetitions: Int?,
    @ColumnInfo(name = "srs_interval_days") val srsIntervalDays: Int?,
    @ColumnInfo(name = "srs_ease_factor") val srsEaseFactor: Float?,
    @ColumnInfo(name = "srs_lapses") val srsLapses: Int?,
    @ColumnInfo(name = "srs_last_reviewed_at") val srsLastReviewedAt: Long?,
    @ColumnInfo(name = "srs_next_review_at") val srsNextReviewAt: Long?,
    @ColumnInfo(name = "srs_is_hard_flagged") val srsIsHardFlagged: Boolean?,
    @ColumnInfo(name = "deck_title") val deckTitle: String = ""
) {
    fun toProgressEntity(fallbackProjectId: Long): SrsProgressEntity? {
        if (srsId == null) return null
        return SrsProgressEntity(
            id = srsId,
            itemType = "vocab",
            itemId = card.id,
            projectId = srsProjectId ?: fallbackProjectId,
            deckId = card.deckId,
            status = srsStatus ?: "NEW",
            repetitions = srsRepetitions ?: 0,
            intervalDays = srsIntervalDays ?: 0,
            easeFactor = srsEaseFactor ?: 2.5f,
            lapses = srsLapses ?: 0,
            lastReviewedAt = srsLastReviewedAt,
            nextReviewAt = srsNextReviewAt,
            isHardFlagged = srsIsHardFlagged ?: false
        )
    }
}

