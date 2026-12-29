package com.sotaytuvung.app

import android.content.Context
import com.sotaytuvung.app.data.backup.BackupManager
import com.sotaytuvung.app.data.local.AppDatabase
import com.sotaytuvung.app.data.media.AiImageGenerator
import com.sotaytuvung.app.data.media.ImageStorageManager
import com.sotaytuvung.app.data.prefs.AppPreferences
import com.sotaytuvung.app.data.prefs.SecureAiPrefs
import com.sotaytuvung.app.data.repository.ImportRepository
import com.sotaytuvung.app.data.repository.ProjectRepository
import com.sotaytuvung.app.data.repository.VocabRepository

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getInstance(context)
    val preferences: AppPreferences = AppPreferences(context)
    val secureAiPrefs: SecureAiPrefs = SecureAiPrefs(context)
    val imageStorage: ImageStorageManager = ImageStorageManager(context)
    val aiImageGenerator: AiImageGenerator = AiImageGenerator(secureAiPrefs, imageStorage)
    val backupManager: BackupManager = BackupManager(database, imageStorage)
    val projectRepository: ProjectRepository = ProjectRepository(database, preferences)
    val vocabRepository: VocabRepository = VocabRepository(database)
    val importRepository: ImportRepository = ImportRepository(database, imageStorage)
}
