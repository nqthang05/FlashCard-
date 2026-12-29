package com.sotaytuvung.app.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sotaytuvung.app.data.repository.ProjectRepository
import com.sotaytuvung.app.data.repository.VocabRepository
import com.sotaytuvung.app.domain.model.LanguagePreset
import com.sotaytuvung.app.domain.model.LanguagePresets
import com.sotaytuvung.app.domain.validation.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val selectedPreset: LanguagePreset = LanguagePresets.English,
    val projectName: String = LanguagePresets.English.suggestedProjectName,
    val targetLang: String = LanguagePresets.English.targetLang,
    val ttsCode: String = LanguagePresets.English.ttsCode,
    val levelSystem: String = LanguagePresets.English.defaultLevelSystem.orEmpty(),
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val includeSampleDeck: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class OnboardingViewModel(
    private val projectRepository: ProjectRepository,
    private val vocabRepository: VocabRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun selectPreset(preset: LanguagePreset) {
        _uiState.update { state ->
            state.copy(
                selectedPreset = preset,
                projectName = preset.suggestedProjectName,
                targetLang = preset.targetLang,
                ttsCode = preset.ttsCode,
                levelSystem = preset.defaultLevelSystem.orEmpty(),
                errorMessage = null
            )
        }
    }

    fun updateProjectName(value: String) {
        _uiState.update { it.copy(projectName = value, errorMessage = null) }
    }

    fun updateTargetLang(value: String) {
        _uiState.update { it.copy(targetLang = value, errorMessage = null) }
    }

    fun updateTtsCode(value: String) {
        _uiState.update { it.copy(ttsCode = value, errorMessage = null) }
    }

    fun updateLevelSystem(value: String) {
        _uiState.update { it.copy(levelSystem = value) }
    }

    fun toggleReminder(enabled: Boolean) {
        _uiState.update { it.copy(reminderEnabled = enabled) }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        _uiState.update {
            it.copy(
                reminderHour = hour.coerceIn(0, 23),
                reminderMinute = minute.coerceIn(0, 59)
            )
        }
    }

    fun toggleSampleDeck(include: Boolean) {
        _uiState.update { it.copy(includeSampleDeck = include) }
    }

    fun submit(onDone: () -> Unit) {
        val state = _uiState.value
        val nameErr = Validators.validateProjectName(state.projectName)
        if (nameErr != null) {
            _uiState.update { it.copy(errorMessage = nameErr) }
            return
        }
        val langErr = Validators.validateLangCode(state.targetLang)
        if (langErr != null) {
            _uiState.update { it.copy(errorMessage = langErr) }
            return
        }
        val ttsErr = Validators.validateTtsCode(state.ttsCode)
        if (ttsErr != null) {
            _uiState.update { it.copy(errorMessage = ttsErr) }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                val projectId = projectRepository.createProject(
                    name = state.projectName,
                    targetLang = state.targetLang,
                    ttsCode = state.ttsCode,
                    levelSystem = state.levelSystem.takeIf { it.isNotBlank() },
                    reminderEnabled = state.reminderEnabled,
                    reminderHour = state.reminderHour,
                    reminderMinute = state.reminderMinute
                )
                if (state.includeSampleDeck) {
                    seedStarterDeck(projectId, state.selectedPreset)
                }
            }.onSuccess {
                _uiState.update { it.copy(isSubmitting = false) }
                onDone()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.message ?: "Không thể tạo sổ tay mới."
                    )
                }
            }
        }
    }

    private suspend fun seedStarterDeck(projectId: Long, preset: LanguagePreset) {
        val deckId = vocabRepository.createDeck(
            projectId = projectId,
            title = "Day 01 — Làm quen",
            levelTag = preset.defaultLevelSystem
        )
        when (preset.code) {
            "zh" -> {
                vocabRepository.addVocabCard(
                    projectId, deckId, "天气", "Thời tiết", "Danh từ", "tiānqì",
                    "今天的天气很好。", "Thời tiết hôm nay rất đẹp."
                )
                vocabRepository.addVocabCard(
                    projectId, deckId, "学习", "Học tập", "Động từ", "xuéxí",
                    "我每天学习中文。", "Mỗi ngày tôi học tiếng Trung."
                )
                vocabRepository.addVocabCard(
                    projectId, deckId, "时间", "Thời gian", "Danh từ", "shíjiān",
                    "你现在有时间吗？", "Bây giờ bạn có thời gian không?"
                )
            }
            "ja" -> {
                vocabRepository.addVocabCard(
                    projectId, deckId, "天気", "Thời tiết", "Danh từ", "てんき (tenki)",
                    "今日はいい天気です。", "Hôm nay thời tiết đẹp."
                )
                vocabRepository.addVocabCard(
                    projectId, deckId, "勉強", "Học tập", "Danh từ", "べんきょう (benkyou)",
                    "毎日日本語を勉強します。", "Mỗi ngày tôi học tiếng Nhật."
                )
                vocabRepository.addVocabCard(
                    projectId, deckId, "時間", "Thời gian", "Danh từ", "じかん (jikan)",
                    "時間がありません。", "Tôi không có thời gian."
                )
            }
            "ko" -> {
                vocabRepository.addVocabCard(
                    projectId, deckId, "날씨", "Thời tiết", "Danh từ", "nalssi",
                    "오늘 날씨가 좋아요.", "Hôm nay thời tiết đẹp."
                )
                vocabRepository.addVocabCard(
                    projectId, deckId, "공부", "Học tập", "Danh từ", "gongbu",
                    "한국어를 공부해요.", "Tôi đang học tiếng Hàn."
                )
                vocabRepository.addVocabCard(
                    projectId, deckId, "시간", "Thời gian", "Danh từ", "sigan",
                    "지금 시간 있어요?", "Bây giờ bạn có thời gian không?"
                )
            }
            else -> {
                vocabRepository.addVocabCard(
                    projectId, deckId, "schedule", "Lịch trình", "Danh từ", "/ˈʃedjuːl/",
                    "We need to keep the project on schedule.", "Chúng ta cần giữ dự án đúng lịch trình."
                )
                vocabRepository.addVocabCard(
                    projectId, deckId, "be in charge of", "Phụ trách, đảm nhiệm", "Cụm từ", "/bi ɪn tʃɑːrdʒ əv/",
                    "Lan is in charge of the design review.", "Lan phụ trách việc duyệt thiết kế."
                )
                vocabRepository.addVocabCard(
                    projectId, deckId, "improve", "Cải thiện", "Động từ", "/ɪmˈpruːv/",
                    "Daily practice will improve your vocabulary.", "Luyện tập mỗi ngày sẽ cải thiện vốn từ."
                )
            }
        }
    }

    class Factory(
        private val projectRepository: ProjectRepository,
        private val vocabRepository: VocabRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OnboardingViewModel(projectRepository, vocabRepository) as T
        }
    }
}
