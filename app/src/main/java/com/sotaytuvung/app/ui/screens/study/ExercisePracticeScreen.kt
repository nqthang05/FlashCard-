package com.sotaytuvung.app.ui.screens.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.media.ImageStorageManager
import com.sotaytuvung.app.data.repository.VocabRepository
import com.sotaytuvung.app.data.tts.TtsManager
import com.sotaytuvung.app.domain.exercise.AnswerMatcher
import com.sotaytuvung.app.domain.exercise.ExerciseGenerator
import com.sotaytuvung.app.domain.exercise.FillBlankItem
import com.sotaytuvung.app.domain.exercise.McqItem
import com.sotaytuvung.app.domain.exercise.StudyMode
import com.sotaytuvung.app.domain.exercise.TypingItem
import com.sotaytuvung.app.ui.components.CardImageView
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.NotebookSecondaryButton
import com.sotaytuvung.app.ui.components.PosBadge
import com.sotaytuvung.app.ui.theme.NotebookTheme
import kotlinx.coroutines.launch

/**
 * Unified practice screen for MCQ (Trắc nghiệm), Fill-in-the-blank (Điền từ), and Typing (Gõ từ).
 * Automatically flags missed baseWord cards as isHardFlagged + nextReviewAt = now in SRS.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExercisePracticeScreen(
    project: ProjectEntity,
    deckId: Long,
    mode: StudyMode, // MCQ, FILL_BLANK, or TYPING
    ttsRate: Float,
    vocabRepository: VocabRepository,
    imageStorage: ImageStorageManager,
    ttsManager: TtsManager,
    onBack: () -> Unit,
    onSwitchMode: (StudyMode) -> Unit
) {
    val palette = NotebookTheme.palette
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var isLoading by remember { mutableStateOf(true) }
    var deckTitle by remember { mutableStateOf("Bài tập") }
    var mcqItems by remember { mutableStateOf<List<McqItem>>(emptyList()) }
    var fillItems by remember { mutableStateOf<List<FillBlankItem>>(emptyList()) }
    var wordBank by remember { mutableStateOf<List<String>>(emptyList()) }
    var typingItems by remember { mutableStateOf<List<TypingItem>>(emptyList()) }

    var currentIndex by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var isCompleted by remember { mutableStateOf(false) }

    // Per-question state
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var typedInput by remember { mutableStateOf("") }
    var showHint by remember { mutableStateOf(false) }
    var submittedAnswer by remember { mutableStateOf<Boolean?>(null) } // true=correct, false=wrong
    var previewCard by remember { mutableStateOf<VocabCardEntity?>(null) }

    fun resetQuestionState() {
        selectedOption = null
        typedInput = ""
        showHint = false
        submittedAnswer = null
    }

    LaunchedEffect(deckId, mode) {
        isLoading = true
        currentIndex = 0
        correctCount = 0
        wrongCount = 0
        isCompleted = false
        resetQuestionState()

        val deck = vocabRepository.getDeck(deckId)
        deckTitle = deck?.title ?: "Bài tập"
        val deckCards = vocabRepository.getCardsByDeck(deckId).map { it.card }
        val projectCards = vocabRepository.getAllProjectCardsRaw(project.id)
        val exercises = vocabRepository.getExercisesByDeck(deckId)

        when (mode) {
            StudyMode.MCQ -> mcqItems = ExerciseGenerator.buildMcqItems(deckCards, projectCards, exercises)
            StudyMode.FILL_BLANK -> {
                val (items, bank) = ExerciseGenerator.buildFillBlankItems(deckCards, exercises)
                fillItems = items
                wordBank = bank
            }
            StudyMode.TYPING -> typingItems = ExerciseGenerator.buildTypingItems(deckCards)
            else -> Unit
        }
        isLoading = false
    }

    val totalCount = when (mode) {
        StudyMode.MCQ -> mcqItems.size
        StudyMode.FILL_BLANK -> fillItems.size
        StudyMode.TYPING -> typingItems.size
        else -> 0
    }

    fun advanceOrComplete() {
        if (currentIndex + 1 >= totalCount) {
            isCompleted = true
            scope.launch {
                vocabRepository.recordExerciseCompleted(
                    projectId = project.id,
                    deckId = deckId,
                    markDeckComplete = (mode == StudyMode.FILL_BLANK)
                )
            }
        } else {
            currentIndex++
            resetQuestionState()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Header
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = deckTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (totalCount > 0 && !isCompleted) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.25.dp, palette.borderPen)
                    ) {
                        Text(
                            text = "${currentIndex + 1} / $totalCount",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.activeBg)
            }
            return@Column
        }

        if (totalCount == 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (mode == StudyMode.FILL_BLANK) {
                                "Chưa có câu Điền từ"
                            } else {
                                "Bộ thẻ chưa có từ vựng"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (mode == StudyMode.FILL_BLANK) {
                                "Hãy thêm câu ví dụ chứa từ vựng vào thẻ hoặc nhập sheet exercises từ Excel."
                            } else {
                                "Thêm từ vựng vào bộ thẻ trước khi luyện tập."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        NotebookButton(text = "Quay lại", onClick = onBack)
                    }
                }
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isCompleted) {
                ExerciseSummaryCard(
                    mode = mode,
                    correct = correctCount,
                    wrong = wrongCount,
                    onRetry = {
                        currentIndex = 0
                        correctCount = 0
                        wrongCount = 0
                        isCompleted = false
                        resetQuestionState()
                    },
                    onGoFillBlank = { onSwitchMode(StudyMode.FILL_BLANK) },
                    onBack = onBack
                )
                return@Column
            }

            // Score strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScoreChip("Đúng: $correctCount", palette.srsGoodBg, palette.srsGoodText)
                ScoreChip("Sai (đã gắn khó): $wrongCount", palette.srsAgainBg, palette.srsAgainText)
            }

            when (mode) {
                StudyMode.MCQ -> {
                    val item = mcqItems[currentIndex]
                    McqContent(
                        item = item,
                        selectedOption = selectedOption,
                        submitted = submittedAnswer,
                        onSpeak = { ttsManager.speak(item.baseWord, project.ttsCode, ttsRate) },
                        onSelectOption = { choice ->
                            if (submittedAnswer != null) return@McqContent
                            selectedOption = choice
                            val ok = AnswerMatcher.isCorrect(choice, item.acceptedAnswers)
                            submittedAnswer = ok
                            if (ok) {
                                correctCount++
                            } else {
                                wrongCount++
                                scope.launch {
                                    vocabRepository.flagCardHardByBaseWord(
                                        projectId = project.id,
                                        deckId = deckId,
                                        baseWord = item.baseWord,
                                        fallbackCardId = item.linkedCard?.id
                                    )
                                }
                            }
                        },
                        onPreviewCard = { item.linkedCard?.let { previewCard = it } },
                        onNext = { advanceOrComplete() }
                    )
                }

                StudyMode.FILL_BLANK -> {
                    val item = fillItems[currentIndex]
                    FillBlankContent(
                        item = item,
                        wordBank = wordBank,
                        typedInput = typedInput,
                        onInputChange = { typedInput = it },
                        submitted = submittedAnswer,
                        onSubmit = {
                            if (submittedAnswer != null || typedInput.isBlank()) return@FillBlankContent
                            val ok = AnswerMatcher.isCorrect(typedInput, item.acceptedAnswers)
                            submittedAnswer = ok
                            if (ok) {
                                correctCount++
                            } else {
                                wrongCount++
                                scope.launch {
                                    vocabRepository.flagCardHardByBaseWord(
                                        projectId = project.id,
                                        deckId = deckId,
                                        baseWord = item.baseWord,
                                        fallbackCardId = item.linkedCard?.id
                                    )
                                }
                            }
                        },
                        onPreviewCard = { item.linkedCard?.let { previewCard = it } },
                        onNext = { advanceOrComplete() }
                    )
                }

                StudyMode.TYPING -> {
                    val item = typingItems[currentIndex]
                    TypingContent(
                        item = item,
                        imageStorage = imageStorage,
                        typedInput = typedInput,
                        showHint = showHint,
                        onInputChange = { typedInput = it },
                        onToggleHint = { showHint = true },
                        onSpeak = { ttsManager.speak(item.card.word, project.ttsCode, ttsRate) },
                        submitted = submittedAnswer,
                        onSubmit = {
                            if (submittedAnswer != null || typedInput.isBlank()) return@TypingContent
                            val ok = AnswerMatcher.isCorrect(typedInput, item.acceptedAnswers)
                            submittedAnswer = ok
                            if (ok) {
                                correctCount++
                                ttsManager.speak(item.card.word, project.ttsCode, ttsRate)
                            } else {
                                wrongCount++
                                scope.launch {
                                    vocabRepository.flagCardHardByBaseWord(
                                        projectId = project.id,
                                        deckId = deckId,
                                        baseWord = item.card.word,
                                        fallbackCardId = item.card.id
                                    )
                                }
                            }
                        },
                        onPreviewCard = { previewCard = item.card },
                        onNext = { advanceOrComplete() }
                    )
                }

                else -> Unit
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    previewCard?.let { card ->
        CardPreviewDialog(
            card = card,
            ttsCode = project.ttsCode,
            ttsRate = ttsRate,
            imageStorage = imageStorage,
            ttsManager = ttsManager,
            onDismiss = { previewCard = null }
        )
    }
}

@Composable
private fun McqContent(
    item: McqItem,
    selectedOption: String?,
    submitted: Boolean?,
    onSpeak: () -> Unit,
    onSelectOption: (String) -> Unit,
    onPreviewCard: () -> Unit,
    onNext: () -> Unit
) {
    val palette = NotebookTheme.palette

    NotebookCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!item.formHint.isNullOrBlank()) PosBadge(label = item.formHint)
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.paperBackground)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                        .clickable(onClick = onSpeak),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = NotebookIcons.Volume,
                        contentDescription = "Nghe từ",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = item.prompt,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
            if (!item.subtitle.isNullOrBlank() && item.isFromExerciseSheet) {
                Text(
                    text = "Gợi ý nghĩa: ${item.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item.options.forEach { option ->
            val isSelected = option == selectedOption
            val isCorrectOption = AnswerMatcher.isCorrect(option, item.acceptedAnswers)

            val (bg, border, fg) = when {
                submitted == null -> Triple(palette.cardSurface, palette.borderPen, palette.textPrimary)
                isCorrectOption -> Triple(palette.srsGoodBg, palette.srsGood, palette.srsGoodText)
                isSelected && !isCorrectOption -> Triple(palette.srsAgainBg, palette.srsAgain, palette.srsAgainText)
                else -> Triple(palette.cardSurface.copy(alpha = 0.65f), palette.borderSubtle, palette.textSecondary)
            }

            NotebookCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp,
                shadowOffsetY = 2.dp,
                backgroundColor = bg,
                borderColor = border,
                onClick = { if (submitted == null) onSelectOption(option) }
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (submitted != null && (isCorrectOption || isSelected)) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = fg
                )
            }
        }
    }

    if (submitted != null) {
        AnswerFeedbackPanel(
            isCorrect = submitted,
            correctAnswerText = item.correctAnswer,
            hasLinkedCard = item.linkedCard != null,
            onPreviewCard = onPreviewCard,
            onNext = onNext
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FillBlankContent(
    item: FillBlankItem,
    wordBank: List<String>,
    typedInput: String,
    onInputChange: (String) -> Unit,
    submitted: Boolean?,
    onSubmit: () -> Unit,
    onPreviewCard: () -> Unit,
    onNext: () -> Unit
) {
    val palette = NotebookTheme.palette

    // Word Bank
    if (wordBank.isNotEmpty()) {
        NotebookCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ngân hàng từ (Word Bank)",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    wordBank.forEach { bankWord ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.paperBackground,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.clickable(enabled = submitted == null) {
                                onInputChange(bankWord)
                            }
                        ) {
                            Text(
                                text = bankWord,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    NotebookCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!item.formHint.isNullOrBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PosBadge(label = "Gợi ý dạng từ: ${item.formHint}")
                }
            }
            Text(
                text = item.question,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )

            OutlinedTextField(
                value = typedInput,
                onValueChange = onInputChange,
                enabled = submitted == null,
                label = { Text("Điền từ vào chỗ trống ___") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.borderPen,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (submitted == null) {
                NotebookButton(
                    text = "Kiểm tra đáp án",
                    enabled = typedInput.isNotBlank(),
                    onClick = onSubmit,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (submitted != null) {
        AnswerFeedbackPanel(
            isCorrect = submitted,
            correctAnswerText = item.acceptedAnswers.joinToString(" / "),
            hasLinkedCard = item.linkedCard != null,
            onPreviewCard = onPreviewCard,
            onNext = onNext
        )
    }
}

@Composable
private fun TypingContent(
    item: TypingItem,
    imageStorage: ImageStorageManager,
    typedInput: String,
    showHint: Boolean,
    onInputChange: (String) -> Unit,
    onToggleHint: () -> Unit,
    onSpeak: () -> Unit,
    submitted: Boolean?,
    onSubmit: () -> Unit,
    onPreviewCard: () -> Unit,
    onNext: () -> Unit
) {
    val palette = NotebookTheme.palette
    val card = item.card

    NotebookCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!card.imagePath.isNullOrBlank()) {
                CardImageView(
                    imagePath = card.imagePath,
                    imageStorage = imageStorage,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(100.dp)
                )
            }
            if (!card.pos.isNullOrBlank()) PosBadge(label = card.pos)
            Text(
                text = card.meaning,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )

            if (showHint) {
                Text(
                    text = "Gợi ý: ${AnswerMatcher.firstLetterHint(card.word)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.srsHardText
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NotebookSecondaryButton(
                    text = "Gợi ý chữ đầu",
                    onClick = onToggleHint,
                    enabled = submitted == null && !showHint
                )
                NotebookSecondaryButton(
                    text = "Nghe TTS",
                    leadingIcon = NotebookIcons.Volume,
                    onClick = onSpeak
                )
            }

            OutlinedTextField(
                value = typedInput,
                onValueChange = onInputChange,
                enabled = submitted == null,
                label = { Text("Gõ từ tương ứng") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.borderPen,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (submitted == null) {
                NotebookButton(
                    text = "Kiểm tra",
                    enabled = typedInput.isNotBlank(),
                    onClick = onSubmit,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (submitted != null) {
        AnswerFeedbackPanel(
            isCorrect = submitted,
            correctAnswerText = card.word,
            hasLinkedCard = true,
            onPreviewCard = onPreviewCard,
            onNext = onNext
        )
    }
}

@Composable
private fun AnswerFeedbackPanel(
    isCorrect: Boolean,
    correctAnswerText: String,
    hasLinkedCard: Boolean,
    onPreviewCard: () -> Unit,
    onNext: () -> Unit
) {
    val palette = NotebookTheme.palette
    NotebookCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = if (isCorrect) palette.srsGoodBg else palette.srsAgainBg,
        borderColor = if (isCorrect) palette.srsGood else palette.srsAgain,
        shadowOffsetY = 2.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isCorrect) "Chính xác!" else "Chưa đúng — Đã gắn cờ cần ôn sớm trong SRS",
                style = MaterialTheme.typography.titleSmall,
                color = if (isCorrect) palette.srsGoodText else palette.srsAgainText
            )
            Text(
                text = "Đáp án đúng: $correctAnswerText",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasLinkedCard) {
                    NotebookSecondaryButton(
                        text = "Xem lại thẻ từ",
                        onClick = onPreviewCard,
                        modifier = Modifier.weight(1f)
                    )
                }
                NotebookButton(
                    text = "Câu tiếp theo",
                    onClick = onNext,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ScoreChip(label: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ExerciseSummaryCard(
    mode: StudyMode,
    correct: Int,
    wrong: Int,
    onRetry: () -> Unit,
    onGoFillBlank: () -> Unit,
    onBack: () -> Unit
) {
    val palette = NotebookTheme.palette
    NotebookCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Hoàn thành ${mode.label}!",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
            Text(
                text = "Đúng: $correct • Sai: $wrong" + if (wrong > 0) " (đã tự gắn khó trong SRS)" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            if (mode == StudyMode.MCQ) {
                NotebookButton(
                    text = "Tiếp theo: Luyện Điền từ",
                    onClick = onGoFillBlank,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotebookSecondaryButton(
                    text = "Quay lại",
                    onClick = onBack,
                    modifier = Modifier.weight(1f)
                )
                NotebookButton(
                    text = "Làm lại",
                    onClick = onRetry,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
