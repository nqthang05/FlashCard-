package com.sotaytuvung.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "source_lang") val sourceLang: String = "vi",
    @ColumnInfo(name = "target_lang") val targetLang: String,
    @ColumnInfo(name = "tts_code") val ttsCode: String,
    @ColumnInfo(name = "level_system") val levelSystem: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "decks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("project_id")]
)
data class DeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "project_id") val projectId: Long,
    val title: String,
    @ColumnInfo(name = "level_tag") val levelTag: String? = null,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vocab_cards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deck_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("deck_id"),
        Index(value = ["deck_id", "word"])
    ]
)
data class VocabCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "deck_id") val deckId: Long,
    val word: String,
    val meaning: String,
    val pos: String? = null,
    val phonetic: String? = null,
    val example: String? = null,
    @ColumnInfo(name = "example_meaning") val exampleMeaning: String? = null,
    @ColumnInfo(name = "image_path") val imagePath: String? = null,
    @ColumnInfo(name = "image_prompt") val imagePrompt: String? = null,
    @ColumnInfo(name = "user_sentence") val userSentence: String? = null,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exercises",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deck_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deck_id")]
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "deck_id") val deckId: Long,
    @ColumnInfo(name = "order_no") val orderNo: Int = 0,
    val type: String = "both", // "both" | "fill_blank" | "mcq"
    val question: String,
    @ColumnInfo(name = "base_word") val baseWord: String,
    val answer: String,
    val distractors: String? = null,
    @ColumnInfo(name = "form_hint") val formHint: String? = null
)

@Entity(
    tableName = "srs_progress",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deck_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["item_type", "item_id"], unique = true),
        Index(value = ["project_id", "next_review_at"]),
        Index(value = ["deck_id", "status"])
    ]
)
data class SrsProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "item_type") val itemType: String = "vocab", // "vocab" | "grammar"
    @ColumnInfo(name = "item_id") val itemId: Long,
    @ColumnInfo(name = "project_id") val projectId: Long,
    @ColumnInfo(name = "deck_id") val deckId: Long,
    val status: String = "NEW", // NEW | LEARNING | REVIEW | MASTERED
    val repetitions: Int = 0,
    @ColumnInfo(name = "interval_days") val intervalDays: Int = 0,
    @ColumnInfo(name = "ease_factor") val easeFactor: Float = 2.5f,
    val lapses: Int = 0,
    @ColumnInfo(name = "last_reviewed_at") val lastReviewedAt: Long? = null,
    @ColumnInfo(name = "next_review_at") val nextReviewAt: Long? = null,
    @ColumnInfo(name = "is_hard_flagged") val isHardFlagged: Boolean = false
)

@Entity(
    tableName = "study_settings",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class StudySettingsEntity(
    @PrimaryKey @ColumnInfo(name = "project_id") val projectId: Long,
    @ColumnInfo(name = "daily_new_limit") val dailyNewLimit: Int = 15,
    @ColumnInfo(name = "daily_review_limit") val dailyReviewLimit: Int = 100,
    @ColumnInfo(name = "reminder_enabled") val reminderEnabled: Boolean = true,
    @ColumnInfo(name = "reminder_hour") val reminderHour: Int = 20,
    @ColumnInfo(name = "reminder_minute") val reminderMinute: Int = 0,
    @ColumnInfo(name = "evening_review_enabled") val eveningReviewEnabled: Boolean = true,
    @ColumnInfo(name = "evening_hour") val eveningHour: Int = 21,
    @ColumnInfo(name = "evening_minute") val eveningMinute: Int = 30,
    @ColumnInfo(name = "streak_count") val streakCount: Int = 0,
    @ColumnInfo(name = "last_study_date") val lastStudyDate: String? = null,
    @ColumnInfo(name = "auto_show_image") val autoShowImage: Boolean = true,
    @ColumnInfo(name = "card_mode_simple") val cardModeSimple: Boolean = false
)

@Entity(
    tableName = "grammar_notes",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deck_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("project_id"),
        Index("deck_id")
    ]
)
data class GrammarNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "deck_id") val deckId: Long? = null,
    @ColumnInfo(name = "project_id") val projectId: Long,
    val title: String,
    val formula: String,
    val explanation: String,
    @ColumnInfo(name = "examples_json") val examplesJson: String = "[]",
    @ColumnInfo(name = "level_tag") val levelTag: String? = null
)

@Entity(
    tableName = "study_logs",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["project_id", "date"], unique = true)
    ]
)
data class StudyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "project_id") val projectId: Long,
    val date: String, // ISO yyyy-MM-dd
    @ColumnInfo(name = "cards_reviewed") val cardsReviewed: Int = 0,
    @ColumnInfo(name = "exercises_completed") val exercisesCompleted: Int = 0
)
