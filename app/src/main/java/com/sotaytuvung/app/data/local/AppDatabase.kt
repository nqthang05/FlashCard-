package com.sotaytuvung.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectEntity::class,
        DeckEntity::class,
        VocabCardEntity::class,
        ExerciseEntity::class,
        SrsProgressEntity::class,
        StudySettingsEntity::class,
        GrammarNoteEntity::class,
        StudyLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun deckDao(): DeckDao
    abstract fun vocabCardDao(): VocabCardDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun srsProgressDao(): SrsProgressDao
    abstract fun studySettingsDao(): StudySettingsDao
    abstract fun grammarNoteDao(): GrammarNoteDao
    abstract fun studyLogDao(): StudyLogDao

    companion object {
        private const val DB_NAME = "sotay_tuvung.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
