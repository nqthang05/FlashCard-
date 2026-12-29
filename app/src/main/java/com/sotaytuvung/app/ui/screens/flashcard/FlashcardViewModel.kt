package com.sotaytuvung.app.ui.screens.flashcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.local.VocabCardWithSrs
import com.sotaytuvung.app.data.repository.ProjectRepository
import com.sotaytuvung.app.data.repository.VocabRepository
import com.sotaytuvung.app.domain.srs.CardStatusFilter
import com.sotaytuvung.app.domain.srs.SrsRating
import com.sotaytuvung.app.domain.srs.SrsScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FlashcardDisplayMode(val label: String) {
    VOCAB("Từ vựng"),
    EXAMPLE("Ví dụ")
}

data class FlashcardSessionState(
    val isLoading: Boolean = true,
    val title: String = "",
    val queue: List<VocabCardWithSrs> = emptyList(),
    val originalQueue: List<VocabCardWithSrs> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val displayMode: FlashcardDisplayMode = FlashcardDisplayMode.VOCAB,
    val isReversed: Boolean = false,
    val isShuffled: Boolean = false,
    val isAutoPlay: Boolean = false,
    val showImage: Boolean = true,
    val cardModeSimple: Boolean = false,
    val reviewedCount: Int = 0,
    val rememberedCount: Int = 0,
    val forgotCount: Int = 0,
    val isCompleted: Boolean = false
) {
    val currentItem: VocabCardWithSrs?
        get() = queue.getOrNull(currentIndex)
}

class FlashcardViewModel(
    private val projectId: Long,
    private val deckId: Long?,
    private val filter: CardStatusFilter,
    private val vocabRepository: VocabRepository,
    private val projectRepository: ProjectRepository,
    initialShowImage: Boolean,
    initialSimpleMode: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FlashcardSessionState(
            showImage = initialShowImage,
            cardModeSimple = initialSimpleMode
        )
    )
    val uiState: StateFlow<FlashcardSessionState> = _uiState.asStateFlow()

    init {
        loadSession()
    }

    fun loadSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val now = System.currentTimeMillis()
            val (title, items) = if (deckId != null) {
                val deckTitle = vocabRepository.getDeck(deckId)?.title ?: "Bộ thẻ"
                val deckCards = vocabRepository.getCardsByDeck(deckId)
                val filtered = deckCards.filter {
                    SrsScheduler.matchesFilter(it.toProgressEntity(projectId), filter, now)
                }
                deckTitle to filtered
            } else {
                val due = vocabRepository.getDueCardsByProject(projectId, now)
                "Ôn tập hôm nay" to due
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    title = title,
                    queue = items,
                    originalQueue = items,
                    currentIndex = 0,
                    isFlipped = false,
                    isShuffled = false,
                    reviewedCount = 0,
                    rememberedCount = 0,
                    forgotCount = 0,
                    isCompleted = items.isEmpty()
                )
            }
        }
    }

    fun flipCard() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun setDisplayMode(mode: FlashcardDisplayMode) {
        _uiState.update { it.copy(displayMode = mode, isFlipped = false) }
    }

    fun toggleDirection() {
        _uiState.update { it.copy(isReversed = !it.isReversed, isFlipped = false) }
    }

    fun toggleAutoPlay() {
        _uiState.update { it.copy(isAutoPlay = !it.isAutoPlay) }
    }

    fun setAutoPlay(enabled: Boolean) {
        _uiState.update { it.copy(isAutoPlay = enabled) }
    }

    fun toggleShuffle() {
        _uiState.update { state ->
            val nextShuffle = !state.isShuffled
            val newQueue = if (nextShuffle) state.queue.shuffled() else state.originalQueue
            state.copy(
                isShuffled = nextShuffle,
                queue = newQueue,
                currentIndex = 0,
                isFlipped = false,
                isCompleted = newQueue.isEmpty()
            )
        }
    }

    fun toggleShowImage() {
        val next = !_uiState.value.showImage
        _uiState.update { it.copy(showImage = next) }
        viewModelScope.launch { projectRepository.updateAutoShowImage(projectId, next) }
    }

    fun toggleCardModeSimple() {
        val next = !_uiState.value.cardModeSimple
        _uiState.update { it.copy(cardModeSimple = next) }
        viewModelScope.launch { projectRepository.updateCardModeSimple(projectId, next) }
    }

    fun nextCard() {
        _uiState.update { state ->
            if (state.queue.isEmpty()) return@update state
            if (state.currentIndex < state.queue.lastIndex) {
                state.copy(currentIndex = state.currentIndex + 1, isFlipped = false)
            } else {
                state.copy(currentIndex = 0, isFlipped = false)
            }
        }
    }

    fun previousCard() {
        _uiState.update { state ->
            if (state.queue.isEmpty()) return@update state
            val prev = if (state.currentIndex > 0) state.currentIndex - 1 else state.queue.lastIndex
            state.copy(currentIndex = prev, isFlipped = false)
        }
    }

    fun rateCurrent(rating: SrsRating) {
        val state = _uiState.value
        val item = state.currentItem ?: return

        viewModelScope.launch {
            val updatedProgress = vocabRepository.reviewVocabCard(
                projectId = projectId,
                card = item.card,
                rating = rating
            )

            _uiState.update { curr ->
                val updatedItem = item.copy(
                    srsId = updatedProgress.id,
                    srsProjectId = updatedProgress.projectId,
                    srsStatus = updatedProgress.status,
                    srsRepetitions = updatedProgress.repetitions,
                    srsIntervalDays = updatedProgress.intervalDays,
                    srsEaseFactor = updatedProgress.easeFactor,
                    srsLapses = updatedProgress.lapses,
                    srsLastReviewedAt = updatedProgress.lastReviewedAt,
                    srsNextReviewAt = updatedProgress.nextReviewAt,
                    srsIsHardFlagged = updatedProgress.isHardFlagged
                )

                val mutableQueue = curr.queue.toMutableList()
                val idx = curr.currentIndex.coerceIn(0, (mutableQueue.size - 1).coerceAtLeast(0))
                if (idx < mutableQueue.size) {
                    mutableQueue[idx] = updatedItem
                }

                // Re-queue "Again" cards to the end of the session so the learner practices them again!
                if (rating == SrsRating.AGAIN && mutableQueue.size > 1) {
                    val requeued = mutableQueue.removeAt(idx)
                    mutableQueue.add(requeued)
                    val nextIdx = idx.coerceAtMost(mutableQueue.lastIndex)
                    curr.copy(
                        queue = mutableQueue,
                        currentIndex = nextIdx,
                        isFlipped = false,
                        reviewedCount = curr.reviewedCount + 1,
                        forgotCount = curr.forgotCount + 1
                    )
                } else {
                    val isLast = idx >= mutableQueue.lastIndex
                    val rememberedDelta = if (rating == SrsRating.GOOD || rating == SrsRating.EASY) 1 else 0
                    val forgotDelta = if (rating == SrsRating.AGAIN) 1 else 0
                    curr.copy(
                        queue = mutableQueue,
                        currentIndex = if (isLast) idx else idx + 1,
                        isFlipped = false,
                        reviewedCount = curr.reviewedCount + 1,
                        rememberedCount = curr.rememberedCount + rememberedDelta,
                        forgotCount = curr.forgotCount + forgotDelta,
                        isCompleted = isLast
                    )
                }
            }
        }
    }

    fun updateCurrentCard(updated: VocabCardEntity) {
        viewModelScope.launch {
            vocabRepository.updateVocabCard(updated)
            _uiState.update { state ->
                val mapFn: (VocabCardWithSrs) -> VocabCardWithSrs = { item ->
                    if (item.card.id == updated.id) item.copy(card = updated) else item
                }
                state.copy(
                    queue = state.queue.map(mapFn),
                    originalQueue = state.originalQueue.map(mapFn)
                )
            }
        }
    }

    class Factory(
        private val projectId: Long,
        private val deckId: Long?,
        private val filter: CardStatusFilter,
        private val vocabRepository: VocabRepository,
        private val projectRepository: ProjectRepository,
        private val initialShowImage: Boolean,
        private val initialSimpleMode: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FlashcardViewModel(
                projectId = projectId,
                deckId = deckId,
                filter = filter,
                vocabRepository = vocabRepository,
                projectRepository = projectRepository,
                initialShowImage = initialShowImage,
                initialSimpleMode = initialSimpleMode
            ) as T
        }
    }
}
