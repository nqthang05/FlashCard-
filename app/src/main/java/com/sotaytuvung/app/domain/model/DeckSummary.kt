package com.sotaytuvung.app.domain.model

data class DeckSummary(
    val id: Long,
    val projectId: Long,
    val title: String,
    val levelTag: String?,
    val sortOrder: Int,
    val isCompleted: Boolean,
    val totalCards: Int,
    val newCards: Int,
    val learningCards: Int,
    val dueCards: Int,
    val masteredCards: Int,
    val exerciseCount: Int
) {
    val masteredRatio: Float
        get() = if (totalCards == 0) 0f else masteredCards.toFloat() / totalCards.toFloat()

    val learningRatio: Float
        get() = if (totalCards == 0) 0f else learningCards.toFloat() / totalCards.toFloat()

    val learnedCards: Int
        get() = (totalCards - newCards).coerceAtLeast(0)
}

data class ProjectOverviewStats(
    val totalCards: Int = 0,
    val newCards: Int = 0,
    val dueCards: Int = 0,
    val learningCards: Int = 0,
    val masteredCards: Int = 0,
    val hardFlaggedCards: Int = 0
)

enum class SrsStatus(val raw: String) {
    NEW("NEW"),
    LEARNING("LEARNING"),
    REVIEW("REVIEW"),
    MASTERED("MASTERED");

    companion object {
        fun fromRaw(value: String?): SrsStatus =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: NEW
    }
}

enum class ExerciseType(val raw: String) {
    BOTH("both"),
    FILL_BLANK("fill_blank"),
    MCQ("mcq");

    companion object {
        fun fromRaw(value: String?): ExerciseType =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: BOTH
    }
}
