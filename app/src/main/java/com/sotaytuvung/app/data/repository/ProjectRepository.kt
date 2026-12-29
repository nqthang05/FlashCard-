package com.sotaytuvung.app.data.repository

import androidx.room.withTransaction
import com.sotaytuvung.app.data.local.AppDatabase
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.local.StudySettingsEntity
import com.sotaytuvung.app.data.prefs.AppPreferences
import kotlinx.coroutines.flow.Flow

class ProjectRepository(
    private val db: AppDatabase,
    private val prefs: AppPreferences
) {
    fun observeAllProjects(): Flow<List<ProjectEntity>> = db.projectDao().observeAll()

    fun observeProject(projectId: Long): Flow<ProjectEntity?> = db.projectDao().observeById(projectId)

    fun observeStudySettings(projectId: Long): Flow<StudySettingsEntity?> =
        db.studySettingsDao().observeByProject(projectId)

    suspend fun createProject(
        name: String,
        targetLang: String,
        ttsCode: String,
        levelSystem: String?,
        reminderEnabled: Boolean = true,
        reminderHour: Int = 20,
        reminderMinute: Int = 0
    ): Long {
        val projectId = db.withTransaction {
            val newId = db.projectDao().insert(
                ProjectEntity(
                    name = name.trim(),
                    sourceLang = "vi",
                    targetLang = targetLang.trim().lowercase(),
                    ttsCode = ttsCode.trim(),
                    levelSystem = levelSystem?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            db.studySettingsDao().upsert(
                StudySettingsEntity(
                    projectId = newId,
                    reminderEnabled = reminderEnabled,
                    reminderHour = reminderHour.coerceIn(0, 23),
                    reminderMinute = reminderMinute.coerceIn(0, 59)
                )
            )
            newId
        }
        prefs.setActiveProjectId(projectId)
        prefs.setOnboardingCompleted(true)
        return projectId
    }

    suspend fun selectActiveProject(projectId: Long) {
        prefs.setActiveProjectId(projectId)
    }

    suspend fun updateReminderSettings(
        projectId: Long,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        val current = db.studySettingsDao().getByProject(projectId)
            ?: StudySettingsEntity(projectId = projectId)
        db.studySettingsDao().upsert(
            current.copy(
                reminderEnabled = enabled,
                reminderHour = hour.coerceIn(0, 23),
                reminderMinute = minute.coerceIn(0, 59)
            )
        )
    }

    suspend fun updateEveningReminderSettings(
        projectId: Long,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        val current = db.studySettingsDao().getByProject(projectId)
            ?: StudySettingsEntity(projectId = projectId)
        db.studySettingsDao().upsert(
            current.copy(
                eveningReviewEnabled = enabled,
                eveningHour = hour.coerceIn(0, 23),
                eveningMinute = minute.coerceIn(0, 59)
            )
        )
    }

    suspend fun updateCardModeSimple(projectId: Long, simpleMode: Boolean) {
        val current = db.studySettingsDao().getByProject(projectId)
            ?: StudySettingsEntity(projectId = projectId)
        db.studySettingsDao().upsert(current.copy(cardModeSimple = simpleMode))
    }

    suspend fun updateAutoShowImage(projectId: Long, showImage: Boolean) {
        val current = db.studySettingsDao().getByProject(projectId)
            ?: StudySettingsEntity(projectId = projectId)
        db.studySettingsDao().upsert(current.copy(autoShowImage = showImage))
    }

    suspend fun deleteProject(project: ProjectEntity) {
        db.projectDao().delete(project)
    }
}
