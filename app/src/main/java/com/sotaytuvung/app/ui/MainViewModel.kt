package com.sotaytuvung.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.local.StudySettingsEntity
import com.sotaytuvung.app.data.prefs.AppPreferences
import com.sotaytuvung.app.data.prefs.AppUserPrefs
import com.sotaytuvung.app.data.repository.ProjectRepository
import com.sotaytuvung.app.data.repository.VocabRepository
import com.sotaytuvung.app.domain.model.DeckSummary
import com.sotaytuvung.app.domain.model.ProjectOverviewStats
import com.sotaytuvung.app.domain.validation.Validators
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val isLoading: Boolean = true,
    val prefs: AppUserPrefs = AppUserPrefs(),
    val projects: List<ProjectEntity> = emptyList(),
    val activeProject: ProjectEntity? = null,
    val activeSettings: StudySettingsEntity? = null,
    val decks: List<DeckSummary> = emptyList(),
    val stats: ProjectOverviewStats = ProjectOverviewStats(),
    val dueCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val projectRepository: ProjectRepository,
    private val vocabRepository: VocabRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val nowTicker = MutableStateFlow(System.currentTimeMillis())

    private val projectsAndPrefs = combine(
        projectRepository.observeAllProjects(),
        preferences.prefsFlow
    ) { projects, prefs ->
        val active = projects.firstOrNull { it.id == prefs.activeProjectId } ?: projects.firstOrNull()
        Triple(projects, prefs, active)
    }

    val uiState: StateFlow<AppUiState> = combine(
        projectsAndPrefs,
        nowTicker
    ) { (projects, prefs, active), now ->
        Triple(projects, prefs, active) to now
    }.flatMapLatest { (triple, now) ->
        val (projects, prefs, active) = triple
        if (active == null) {
            flowOf(
                AppUiState(
                    isLoading = false,
                    prefs = prefs,
                    projects = projects,
                    activeProject = null
                )
            )
        } else {
            combine(
                projectRepository.observeStudySettings(active.id),
                vocabRepository.observeDeckSummaries(active.id, now),
                vocabRepository.observeProjectStats(active.id, now),
                vocabRepository.observeDueCount(active.id, now)
            ) { settings, decks, stats, due ->
                AppUiState(
                    isLoading = false,
                    prefs = prefs,
                    projects = projects,
                    activeProject = active,
                    activeSettings = settings,
                    decks = decks,
                    stats = stats,
                    dueCount = due
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState()
    )

    fun refreshNow() {
        nowTicker.value = System.currentTimeMillis()
    }

    fun selectProject(projectId: Long) {
        viewModelScope.launch {
            projectRepository.selectActiveProject(projectId)
            refreshNow()
        }
    }

    fun createProject(
        name: String,
        targetLang: String,
        ttsCode: String,
        levelSystem: String?,
        onResult: (String?) -> Unit
    ) {
        val nameErr = Validators.validateProjectName(name)
        if (nameErr != null) {
            onResult(nameErr); return
        }
        val langErr = Validators.validateLangCode(targetLang)
        if (langErr != null) {
            onResult(langErr); return
        }
        val ttsErr = Validators.validateTtsCode(ttsCode)
        if (ttsErr != null) {
            onResult(ttsErr); return
        }

        viewModelScope.launch {
            runCatching {
                projectRepository.createProject(
                    name = name,
                    targetLang = targetLang,
                    ttsCode = ttsCode,
                    levelSystem = levelSystem
                )
            }.onSuccess {
                refreshNow()
                onResult(null)
            }.onFailure { err ->
                onResult(err.message ?: "Không thể tạo Project.")
            }
        }
    }

    fun createDeck(
        title: String,
        levelTag: String?,
        onResult: (String?) -> Unit
    ) {
        val projectId = uiState.value.activeProject?.id ?: return
        val err = Validators.validateDeckTitle(title)
        if (err != null) {
            onResult(err); return
        }

        viewModelScope.launch {
            runCatching {
                vocabRepository.createDeck(projectId, title, levelTag)
            }.onSuccess {
                refreshNow()
                onResult(null)
            }.onFailure { throwable ->
                onResult(throwable.message ?: "Không thể tạo bộ thẻ.")
            }
        }
    }

    fun deleteDeck(deckId: Long) {
        viewModelScope.launch {
            vocabRepository.deleteDeck(deckId)
            refreshNow()
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setDarkMode(enabled) }
    }

    fun setTtsRate(rate: Float) {
        viewModelScope.launch { preferences.setTtsRate(rate) }
    }

    fun setAutoReadOnFlip(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoReadOnFlip(enabled) }
    }

    fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        val projectId = uiState.value.activeProject?.id ?: return
        viewModelScope.launch {
            projectRepository.updateReminderSettings(projectId, enabled, hour, minute)
        }
    }

    fun updateEveningReminder(enabled: Boolean, hour: Int, minute: Int) {
        val projectId = uiState.value.activeProject?.id ?: return
        viewModelScope.launch {
            projectRepository.updateEveningReminderSettings(projectId, enabled, hour, minute)
        }
    }

    class Factory(
        private val projectRepository: ProjectRepository,
        private val vocabRepository: VocabRepository,
        private val preferences: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(projectRepository, vocabRepository, preferences) as T
        }
    }
}
