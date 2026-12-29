package com.sotaytuvung.app.ui.screens.flashcard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.local.SrsProgressEntity
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.media.AiImageGenerator
import com.sotaytuvung.app.data.media.ImageStorageManager
import com.sotaytuvung.app.data.tts.TtsManager
import com.sotaytuvung.app.domain.exercise.StudyMode
import com.sotaytuvung.app.domain.srs.SrsRating
import com.sotaytuvung.app.domain.srs.SrsScheduler
import com.sotaytuvung.app.ui.components.CardImageView
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.NotebookSecondaryButton
import com.sotaytuvung.app.ui.components.PosBadge
import com.sotaytuvung.app.ui.screens.deck.VocabCardEditorDialog
import com.sotaytuvung.app.ui.theme.NotebookTheme
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun FlashcardScreen(
    project: ProjectEntity,
    ttsRate: Float,
    autoReadOnFlip: Boolean,
    viewModel: FlashcardViewModel,
    imageStorage: ImageStorageManager,
    aiImageGenerator: AiImageGenerator? = null,
    ttsManager: TtsManager,
    onBack: () -> Unit,
    onToggleAutoRead: (Boolean) -> Unit,
    onSelectStudyMode: (StudyMode, Long?) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val palette = NotebookTheme.palette
    val scrollState = rememberScrollState()
    var showCardSettings by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<VocabCardEntity?>(null) }

    val currentItem = state.currentItem
    val currentCard = currentItem?.card
    val currentProgress = currentItem?.toProgressEntity(project.id)
    val langCodeShort = project.targetLang.uppercase(Locale.US).take(2)

    // Auto-read TTS when flipped to back (if enabled)
    LaunchedEffect(currentCard?.id, state.isFlipped, autoReadOnFlip) {
        if (currentCard != null && autoReadOnFlip && state.isFlipped && !state.isAutoPlay) {
            val textToSpeak = if (state.displayMode == FlashcardDisplayMode.EXAMPLE && !currentCard.example.isNullOrBlank()) {
                currentCard.example
            } else {
                currentCard.word
            }
            ttsManager.speak(textToSpeak, project.ttsCode, ttsRate)
        }
    }

    // Auto-play loop: speak -> wait -> flip -> wait -> next card
    LaunchedEffect(state.isAutoPlay, currentCard?.id) {
        if (!state.isAutoPlay || currentCard == null || state.isCompleted) return@LaunchedEffect
        val textToSpeak = if (state.displayMode == FlashcardDisplayMode.EXAMPLE && !currentCard.example.isNullOrBlank()) {
            currentCard.example
        } else {
            currentCard.word
        }
        ttsManager.speak(textToSpeak, project.ttsCode, ttsRate)
        delay(2_600L)
        if (!state.isFlipped) {
            viewModel.flipCard()
            delay(2_800L)
        }
        if (state.isAutoPlay) {
            viewModel.nextCard()
        }
    }

    DisposableEffect(Unit) {
        onDispose { ttsManager.stop() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Minimal Top Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barSurface)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardSurface)
                        .border(1.25.dp, palette.borderPen, RoundedCornerShape(10.dp))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = NotebookIcons.ArrowLeft,
                        contentDescription = "Quay lại",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
        }

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.activeBg)
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Toolbar Row 1: Segmented [Từ vựng | Ví dụ]  •  [1 / 12]  •  [Settings]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardSurface)
                        .border(1.25.dp, palette.borderPen, RoundedCornerShape(10.dp))
                ) {
                    FlashcardDisplayMode.entries.forEach { mode ->
                        val selected = mode == state.displayMode
                        Row(
                            modifier = Modifier
                                .background(if (selected) palette.activeBg else Color.Transparent)
                                .clickable { viewModel.setDisplayMode(mode) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (mode == FlashcardDisplayMode.VOCAB) NotebookIcons.Review else NotebookIcons.Book,
                                contentDescription = null,
                                tint = if (selected) palette.activeText else palette.textPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.activeText else palette.textPrimary
                            )
                        }
                    }
                }

                // Progress Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.25.dp, palette.borderPen)
                ) {
                    val progressText = if (state.queue.isEmpty()) "0 / 0" else "${state.currentIndex + 1} / ${state.queue.size}"
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                // Card Settings icon
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardSurface)
                        .border(1.25.dp, palette.borderPen, RoundedCornerShape(10.dp))
                        .clickable { showCardSettings = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = NotebookIcons.Settings,
                        contentDescription = "Cài đặt thẻ",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Toolbar Row 2: Compact scrollable chips matching screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolbarChip(
                    label = if (state.isReversed) "VI → $langCodeShort" else "$langCodeShort → VI",
                    icon = NotebookIcons.SwapHoriz,
                    active = state.isReversed,
                    onClick = viewModel::toggleDirection
                )
                ToolbarChip(
                    label = if (state.isAutoPlay) "Đang tự động" else "Tự động",
                    icon = if (state.isAutoPlay) NotebookIcons.Pause else NotebookIcons.Play,
                    active = state.isAutoPlay,
                    onClick = viewModel::toggleAutoPlay
                )
                ToolbarChip(
                    label = "Xáo trộn",
                    icon = NotebookIcons.Shuffle,
                    active = state.isShuffled,
                    onClick = viewModel::toggleShuffle
                )
                ToolbarChip(
                    label = if (state.showImage) "Ẩn ảnh" else "Hiện ảnh",
                    icon = NotebookIcons.ImageFrame,
                    active = state.showImage,
                    onClick = viewModel::toggleShowImage
                )
            }

            // Main Flashcard Area OR Session Complete Card
            if (state.isCompleted || currentCard == null) {
                SessionCompleteCard(
                    hasCards = state.queue.isNotEmpty(),
                    reviewedCount = state.reviewedCount,
                    rememberedCount = state.rememberedCount,
                    forgotCount = state.forgotCount,
                    onRestart = viewModel::loadSession,
                    onBack = onBack
                )
            } else {
                MainFlashcardPanel(
                    card = currentCard,
                    progress = currentProgress,
                    displayMode = state.displayMode,
                    isFlipped = state.isFlipped,
                    isReversed = state.isReversed,
                    showImage = state.showImage,
                    cardModeSimple = state.cardModeSimple,
                    imageStorage = imageStorage,
                    onFlip = viewModel::flipCard,
                    onSwipeNext = viewModel::nextCard,
                    onSwipePrev = viewModel::previousCard,
                    onSpeakWord = { ttsManager.speak(currentCard.word, project.ttsCode, ttsRate) },
                    onSpeakExample = {
                        currentCard.example?.let { ttsManager.speak(it, project.ttsCode, ttsRate) }
                    },
                    onEditCard = { editingCard = currentCard },
                    onRate = viewModel::rateCurrent
                )
            }

            // "Chọn chế độ học" Section (2 columns x 3 rows grid)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Chọn chế độ học",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )

            StudyModeGrid(
                onSelectMode = { mode ->
                    if (mode == StudyMode.FLASHCARD) return@StudyModeGrid
                    val targetDeckId = currentCard?.deckId
                    if (targetDeckId != null) {
                        onSelectStudyMode(mode, targetDeckId)
                    } else {
                        onShowMessage("Vui lòng chọn một bộ thẻ cụ thể để luyện \"${mode.label}\".")
                    }
                }
            )

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showCardSettings) {
        FlashcardSettingsDialog(
            simpleMode = state.cardModeSimple,
            autoReadOnFlip = autoReadOnFlip,
            showImage = state.showImage,
            onToggleSimpleMode = viewModel::toggleCardModeSimple,
            onToggleAutoRead = { onToggleAutoRead(!autoReadOnFlip) },
            onToggleShowImage = viewModel::toggleShowImage,
            onDismiss = { showCardSettings = false }
        )
    }

    editingCard?.let { card ->
        VocabCardEditorDialog(
            initialCard = card,
            imageStorage = imageStorage,
            aiImageGenerator = aiImageGenerator,
            onDismiss = { editingCard = null },
            onSave = { word, meaning, pos, phonetic, example, exampleMeaning, imagePath ->
                if (card.imagePath != null && card.imagePath != imagePath) {
                    imageStorage.deleteImage(card.imagePath)
                }
                viewModel.updateCurrentCard(
                    card.copy(
                        word = word,
                        meaning = meaning,
                        pos = pos,
                        phonetic = phonetic,
                        example = example,
                        exampleMeaning = exampleMeaning,
                        imagePath = imagePath
                    )
                )
                editingCard = null
            }
        )
    }
}

@Composable
private fun MainFlashcardPanel(
    card: VocabCardEntity,
    progress: SrsProgressEntity?,
    displayMode: FlashcardDisplayMode,
    isFlipped: Boolean,
    isReversed: Boolean,
    showImage: Boolean,
    cardModeSimple: Boolean,
    imageStorage: ImageStorageManager,
    onFlip: () -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit,
    onSpeakWord: () -> Unit,
    onSpeakExample: () -> Unit,
    onEditCard: () -> Unit,
    onRate: (SrsRating) -> Unit
) {
    val palette = NotebookTheme.palette
    val density = LocalDensity.current.density
    var dragAccumulated by remember(card.id) { mutableFloatStateOf(0f) }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "cardFlipRotation"
    )

    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .drawBehind {
                val r = 16.dp.toPx()
                drawRoundRect(
                    color = palette.shadowFlat,
                    topLeft = Offset(0f, 3.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .clip(shape)
            .background(palette.cardSurface)
            .border(BorderStroke(1.5.dp, palette.borderPen), shape)
            .pointerInput(card.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                    onDragEnd = {
                        if (dragAccumulated < -110f) onSwipeNext()
                        else if (dragAccumulated > 110f) onSwipePrev()
                        dragAccumulated = 0f
                    }
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Flippable Upper Card Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onFlip
                    )
                    .padding(18.dp)
            ) {
                if (rotation <= 90f) {
                    CardFrontContent(
                        card = card,
                        displayMode = displayMode,
                        isReversed = isReversed,
                        showImage = showImage,
                        imageStorage = imageStorage,
                        onSpeak = if (displayMode == FlashcardDisplayMode.EXAMPLE && !card.example.isNullOrBlank()) {
                            onSpeakExample
                        } else {
                            onSpeakWord
                        },
                        onEditImage = onEditCard
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationY = 180f }
                    ) {
                        CardBackContent(
                            card = card,
                            imageStorage = imageStorage,
                            onSpeakWord = onSpeakWord,
                            onSpeakExample = onSpeakExample,
                            onEditCard = onEditCard
                        )
                    }
                }
            }

            // Inner divider separating card content & bottom action bar (just like reference image!)
            HorizontalDivider(thickness = 1.dp, color = palette.borderPen)

            // Bottom Action Bar inside the card frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.cardSurface)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .graphicsLayer {
                        // Keep buttons upright during the second half of flip
                        if (rotation > 90f) rotationY = 180f
                    }
            ) {
                if (!isFlipped || cardModeSimple) {
                    // Quick Mode / Reference Screenshot 4-Button Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmallNavButton(
                            text = "Trước",
                            leadingIcon = NotebookIcons.ChevronLeft,
                            onClick = onSwipePrev,
                            modifier = Modifier.weight(0.9f)
                        )
                        StatusActionButton(
                            text = "Chưa thuộc",
                            icon = NotebookIcons.Close,
                            bg = palette.srsAgain,
                            fg = palette.cardSurface,
                            border = palette.borderPen,
                            onClick = { onRate(SrsRating.AGAIN) },
                            modifier = Modifier.weight(1.2f)
                        )
                        StatusActionButton(
                            text = "Đã thuộc",
                            icon = NotebookIcons.Check,
                            bg = palette.srsGood,
                            fg = palette.cardSurface,
                            border = palette.borderPen,
                            onClick = { onRate(SrsRating.GOOD) },
                            modifier = Modifier.weight(1.2f)
                        )
                        SmallNavButton(
                            text = "Sau",
                            trailingIcon = NotebookIcons.ChevronRight,
                            onClick = onSwipeNext,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                } else {
                    // Full 4-level SM-2 SRS Rating Row
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SrsRatingButton(
                                rating = SrsRating.AGAIN,
                                intervalLabel = SrsScheduler.previewLabel(progress, SrsRating.AGAIN),
                                bg = palette.srsAgainBg,
                                border = palette.srsAgain,
                                fg = palette.srsAgainText,
                                onClick = { onRate(SrsRating.AGAIN) },
                                modifier = Modifier.weight(1f)
                            )
                            SrsRatingButton(
                                rating = SrsRating.HARD,
                                intervalLabel = SrsScheduler.previewLabel(progress, SrsRating.HARD),
                                bg = palette.srsHardBg,
                                border = palette.srsHard,
                                fg = palette.srsHardText,
                                onClick = { onRate(SrsRating.HARD) },
                                modifier = Modifier.weight(1f)
                            )
                            SrsRatingButton(
                                rating = SrsRating.GOOD,
                                intervalLabel = SrsScheduler.previewLabel(progress, SrsRating.GOOD),
                                bg = palette.srsGoodBg,
                                border = palette.srsGood,
                                fg = palette.srsGoodText,
                                onClick = { onRate(SrsRating.GOOD) },
                                modifier = Modifier.weight(1f)
                            )
                            SrsRatingButton(
                                rating = SrsRating.EASY,
                                intervalLabel = SrsScheduler.previewLabel(progress, SrsRating.EASY),
                                bg = palette.srsEasyBg,
                                border = palette.srsEasy,
                                fg = palette.srsEasyText,
                                onClick = { onRate(SrsRating.EASY) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SmallNavButton(
                                text = "Trước",
                                leadingIcon = NotebookIcons.ChevronLeft,
                                onClick = onSwipePrev
                            )
                            SmallNavButton(
                                text = "Sau",
                                trailingIcon = NotebookIcons.ChevronRight,
                                onClick = onSwipeNext
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardFrontContent(
    card: VocabCardEntity,
    displayMode: FlashcardDisplayMode,
    isReversed: Boolean,
    showImage: Boolean,
    imageStorage: ImageStorageManager,
    onSpeak: () -> Unit,
    onEditImage: () -> Unit
) {
    val palette = NotebookTheme.palette

    Box(modifier = Modifier.fillMaxSize()) {
        // Speaker button top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.paperBackground)
                .border(1.25.dp, palette.borderPen, RoundedCornerShape(10.dp))
                .clickable(onClick = onSpeak),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = NotebookIcons.Volume,
                contentDescription = "Nghe phát âm",
                tint = palette.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (showImage && !card.imagePath.isNullOrBlank()) {
                CardImageView(
                    imagePath = card.imagePath,
                    imageStorage = imageStorage,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(124.dp),
                    contentDescription = card.word
                )
                Spacer(Modifier.height(14.dp))
            } else if (showImage && card.imagePath.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.paperBackground,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable(onClick = onEditImage)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = NotebookIcons.ImageFrame,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Thêm ảnh minh họa",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            if (displayMode == FlashcardDisplayMode.EXAMPLE && !card.example.isNullOrBlank()) {
                Text(
                    text = card.example,
                    style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 30.sp),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            } else {
                val mainText = if (isReversed) card.meaning else card.word
                val fontSize = adaptiveWordFontSize(mainText)
                Text(
                    text = mainText,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.18f,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            if (!isReversed && !card.pos.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                PosBadge(label = card.pos)
            }
        }

        // Bottom hint
        Text(
            text = "Chạm để lật",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun CardBackContent(
    card: VocabCardEntity,
    imageStorage: ImageStorageManager,
    onSpeakWord: () -> Unit,
    onSpeakExample: () -> Unit,
    onEditCard: () -> Unit
) {
    val palette = NotebookTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.word,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                if (!card.phonetic.isNullOrBlank()) {
                    Text(
                        text = card.phonetic,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.paperBackground)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                        .clickable(onClick = onSpeakWord),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = NotebookIcons.Volume,
                        contentDescription = "Đọc từ",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.paperBackground)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                        .clickable(onClick = onEditCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = NotebookIcons.Edit,
                        contentDescription = "Sửa thẻ",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = palette.borderSubtle)

        // Meaning prominent
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!card.pos.isNullOrBlank()) {
                PosBadge(label = card.pos)
            }
            Text(
                text = card.meaning,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
        }

        // Example block
        if (!card.example.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.paperBackground,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        val highlighted = remember(card.example, card.word) {
                            highlightKeyword(card.example, card.word)
                        }
                        Text(
                            text = highlighted,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = NotebookIcons.Volume,
                            contentDescription = "Đọc ví dụ",
                            tint = palette.textPrimary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable(onClick = onSpeakExample)
                        )
                    }
                    if (!card.exampleMeaning.isNullOrBlank()) {
                        Text(
                            text = card.exampleMeaning,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // User sentence if saved
        if (!card.userSentence.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.srsGoodBg,
                border = BorderStroke(1.dp, palette.srsGood.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Câu bạn tự đặt",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.srsGoodText
                    )
                    Text(
                        text = card.userSentence,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

private fun adaptiveWordFontSize(text: String): TextUnit {
    val len = text.trim().length
    return when {
        len <= 6 -> 44.sp
        len <= 12 -> 38.sp
        len <= 20 -> 30.sp
        len <= 32 -> 24.sp
        else -> 20.sp
    }
}

private fun highlightKeyword(sentence: String, keyword: String) = buildAnnotatedString {
    append(sentence)
    val kw = keyword.trim()
    if (kw.length < 2) return@buildAnnotatedString
    val lowerSentence = sentence.lowercase(Locale.ROOT)
    val lowerKw = kw.lowercase(Locale.ROOT)
    var startIndex = lowerSentence.indexOf(lowerKw)
    while (startIndex >= 0) {
        addStyle(
            style = SpanStyle(fontWeight = FontWeight.Bold),
            start = startIndex,
            end = (startIndex + kw.length).coerceAtMost(sentence.length)
        )
        startIndex = lowerSentence.indexOf(lowerKw, startIndex + kw.length)
    }
}

@Composable
private fun ToolbarChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val palette = NotebookTheme.palette
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) palette.activeBg else palette.cardSurface,
        border = BorderStroke(1.25.dp, if (active) palette.borderPen else palette.borderSubtle),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) palette.activeText else palette.textPrimary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (active) palette.activeText else palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SmallNavButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    val palette = NotebookTheme.palette
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = palette.paperBackground,
        border = BorderStroke(1.25.dp, palette.borderPen)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(2.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusActionButton(
    text: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.25.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SrsRatingButton(
    rating: SrsRating,
    intervalLabel: String,
    bg: Color,
    border: Color,
    fg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.25.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = rating.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = fg
            )
            Text(
                text = intervalLabel,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun StudyModeGrid(
    onSelectMode: (StudyMode) -> Unit
) {
    val palette = NotebookTheme.palette
    val items = listOf(
        Triple(StudyMode.FLASHCARD, NotebookIcons.Review, true),
        Triple(StudyMode.MCQ, NotebookIcons.Target, false),
        Triple(StudyMode.TYPING, NotebookIcons.Keyboard, false),
        Triple(StudyMode.FILL_BLANK, NotebookIcons.FillBlank, false),
        Triple(StudyMode.REPEAT_3X, NotebookIcons.Repeat, false),
        Triple(StudyMode.SENTENCE, NotebookIcons.PenLine, false)
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (mode, icon, active) ->
                    NotebookCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 12.dp,
                        shadowOffsetY = 2.dp,
                        backgroundColor = if (active) palette.activeBg else palette.cardSurface,
                        borderColor = palette.borderPen,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        onClick = { onSelectMode(mode) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) palette.activeText else palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (active) palette.activeText else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCompleteCard(
    hasCards: Boolean,
    reviewedCount: Int,
    rememberedCount: Int,
    forgotCount: Int,
    onRestart: () -> Unit,
    onBack: () -> Unit
) {
    val palette = NotebookTheme.palette
    NotebookCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (hasCards) "Hoàn thành phiên ôn tập!" else "Không có thẻ nào để học",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            if (hasCards) {
                Text(
                    text = "Đã ôn $reviewedCount lượt • Nhớ/Dễ: $rememberedCount • Quên: $forgotCount",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "Tất cả thẻ trong nhóm này đều đã được ôn xong hoặc chưa có từ vựng.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NotebookSecondaryButton(
                    text = "Quay lại",
                    onClick = onBack,
                    modifier = Modifier.weight(1f)
                )
                if (hasCards) {
                    NotebookButton(
                        text = "Học lại",
                        onClick = onRestart,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardSettingsDialog(
    simpleMode: Boolean,
    autoReadOnFlip: Boolean,
    showImage: Boolean,
    onToggleSimpleMode: () -> Unit,
    onToggleAutoRead: () -> Unit,
    onToggleShowImage: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = NotebookTheme.palette
    Dialog(onDismissRequest = onDismiss) {
        NotebookCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tùy chọn thẻ học",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )

                SettingToggleRow(
                    title = "Chế độ Học nhanh",
                    subtitle = "2 nút Chưa thuộc / Đã thuộc thay vì 4 nút SRS",
                    checked = simpleMode,
                    onToggle = onToggleSimpleMode
                )
                SettingToggleRow(
                    title = "Tự động đọc khi lật thẻ",
                    subtitle = "Phát âm từ vựng / ví dụ bằng TTS",
                    checked = autoReadOnFlip,
                    onToggle = onToggleAutoRead
                )
                SettingToggleRow(
                    title = "Hiển thị ảnh minh họa",
                    subtitle = "Hiện ảnh 2D ở mặt trước thẻ (nếu có)",
                    checked = showImage,
                    onToggle = onToggleShowImage
                )

                NotebookButton(
                    text = "Đóng",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val palette = NotebookTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.cardSurface,
                checkedTrackColor = palette.srsGood,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.progressTrack
            )
        )
    }
}
