package com.sotaytuvung.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sotay_preferences"
)

data class AppUserPrefs(
    val activeProjectId: Long? = null,
    val darkMode: Boolean = false,
    val ttsRate: Float = 1.0f,
    val autoReadOnFlip: Boolean = true,
    val onboardingCompleted: Boolean = false
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val ACTIVE_PROJECT_ID = longPreferencesKey("active_project_id")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val AUTO_READ_ON_FLIP = booleanPreferencesKey("auto_read_on_flip")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val prefsFlow: Flow<AppUserPrefs> = context.appDataStore.data.map { prefs ->
        AppUserPrefs(
            activeProjectId = prefs[Keys.ACTIVE_PROJECT_ID],
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            ttsRate = prefs[Keys.TTS_RATE] ?: 1.0f,
            autoReadOnFlip = prefs[Keys.AUTO_READ_ON_FLIP] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun setActiveProjectId(projectId: Long) {
        context.appDataStore.edit { it[Keys.ACTIVE_PROJECT_ID] = projectId }
    }

    suspend fun clearActiveProjectId() {
        context.appDataStore.edit { it.remove(Keys.ACTIVE_PROJECT_ID) }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setTtsRate(rate: Float) {
        val safeRate = rate.coerceIn(0.5f, 1.75f)
        context.appDataStore.edit { it[Keys.TTS_RATE] = safeRate }
    }

    suspend fun setAutoReadOnFlip(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.AUTO_READ_ON_FLIP] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.appDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
