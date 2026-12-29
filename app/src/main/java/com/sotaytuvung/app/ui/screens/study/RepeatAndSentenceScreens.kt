package com.sotaytuvung.app.ui.screens.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.repository.VocabRepository
import com.sotaytuvung.app.data.tts.TtsManager
import com.sotaytuvung.app.domain.exercise.AnswerMatcher
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.NotebookSecondaryButton
import com.sotaytuvung.app.ui.components.PosBadge
import com.sotaytuvung.app.ui.theme.NotebookTheme
import kotlinx.coroutines.launch

/**
 * 3x Repetition Typing (Gõ lặp 3x):
 * - Pass 1: Full word shown
 * - Pass 2: First letter + underscores
 * - Pass 3: Meaning only (recall from memory)
 */
@Composable
fun Repeat3xScreen(
    project: ProjectEntity,
    deckId: Long,
    ttsRate: Float,
    vocabRepository: VocabRepository,
    ttsManager: TtsManager,
    onBack: () -> Unit
) {
    val palette = NotebookTheme.palette
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var deckTitle by remember { mutableStateOf("Gõ lặp 3x") }
    var cards by remember { mutableStateOf<List<VocabCardEntity>>(emptyList()) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var step by remember { mutableIntStateOf(1) } // 1, 2, 3
    var input by remember { mutableStateOf("") }
    var feedbackError by remember { mutableStateOf<String?>(null) }
    var isDone by remember { mutableStateOf(false) }

    LaunchedEffect(deckId) {
        isLoading = true
        deckTitle = vocabRepository.getDeck(deckId)?.title ?: "Gõ lặp 3x"
        cards = vocabRepository.getCardsByDeck(deckId).map { it.card }
        isLoading = false
    }

    fun checkInput() {
        val current = cards.getOrNull(cardIndex) ?: return
        val accepted = AnswerMatcher.splitAcceptedAnswers(current.word)
        if (AnswerMatcher.isCorrect(input, accepted)) {
            feedbackError = null
            input = ""
            ttsManager.speak(current.word, project.ttsCode, ttsRate)
            if (step < 3) {
                step++
            } else {
                step = 1
                if (cardIndex + 1 >= cards.size) {
                    isDone = true
                    scope.launch { vocabRepository.recordExerciseCompleted(project.id, deckId) }
                } else {
                    cardIndex++
                }
            }
        } else {
            feedbackError = "Chưa khớp! Đáp án: ${current.word}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        StudyHeaderBar(
            title = "Gõ lặp 3x",
            subtitle = deckTitle,
            progressText = if (cards.isEmpty() || isDone) null else "${cardIndex + 1} / ${cards.size}",
            onBack = onBack
        )

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.activeBg)
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (cards.isEmpty() || isDone) {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (cards.isEmpty()) "Bộ thẻ chưa có từ vựng" else "Hoàn thành Gõ lặp 3x!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NotebookSecondaryButton(text = "Quay lại", onClick = onBack, modifier = Modifier.weight(1f))
                            if (cards.isNotEmpty()) {
                                NotebookButton(
                                    text = "Luyện lại",
                                    onClick = { cardIndex = 0; step = 1; input = ""; feedbackError = null; isDone = false },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                return@Column
            }

            val current = cards[cardIndex]
            val hint = AnswerMatcher.repeatHint(current.word, step)

            // Step indicator pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1 to "Lần 1: Đủ chữ", 2 to "Lần 2: Chữ đầu", 3 to "Lần 3: Tự nhớ").forEach { (s, label) ->
                    val active = s == step
                    val passed = s < step
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            passed -> palette.srsGoodBg
                            active -> palette.activeBg
                            else -> palette.paperBackground
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                passed -> palette.srsGood
                                active -> palette.borderPen
                                else -> palette.borderSubtle
                            }
                        )
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active || passed) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = when {
                                passed -> palette.srsGoodText
                                active -> palette.activeText
                                else -> palette.textSecondary
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            NotebookCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!current.pos.isNullOrBlank()) PosBadge(label = current.pos)
                    Text(
                        text = current.meaning,
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    if (hint != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.paperBackground,
                            border = BorderStroke(1.dp, palette.borderSubtle)
                        ) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (step == 1) palette.textPrimary else palette.srsHardText,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Không có gợi ý — tự gõ từ trí nhớ!",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }

                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it; feedbackError = null },
                        label = { Text("Gõ từ ($step/3)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { checkInput() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.borderPen,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!feedbackError.isNullOrBlank()) {
                        Text(
                            text = feedbackError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.srsAgainText
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NotebookSecondaryButton(
                            text = "Nghe",
                            leadingIcon = NotebookIcons.Volume,
                            onClick = { ttsManager.speak(current.word, project.ttsCode, ttsRate) }
                        )
                        NotebookButton(
                            text = "Kiểm tra",
                            enabled = input.isNotBlank(),
                            onClick = { checkInput() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sentence Writing (Tự đặt câu):
 * Lists every card in the deck with an input field persisted to vocab_cards.userSentence
 * and a TTS button to hear the user's own sentence read aloud.
 */
@Composable
fun SentenceWritingScreen(
    project: ProjectEntity,
    deckId: Long,
    ttsRate: Float,
    vocabRepository: VocabRepository,
    ttsManager: TtsManager,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = NotebookTheme.palette
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var deckTitle by remember { mutableStateOf("Tự đặt câu") }
    var cards by remember { mutableStateOf<List<VocabCardEntity>>(emptyList()) }

    LaunchedEffect(deckId) {
        isLoading = true
        deckTitle = vocabRepository.getDeck(deckId)?.title ?: "Tự đặt câu"
        cards = vocabRepository.getCardsByDeck(deckId).map { it.card }
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        StudyHeaderBar(
            title = "Tự đặt câu",
            subtitle = deckTitle,
            progressText = "${cards.size} từ",
            onBack = onBack
        )

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.activeBg)
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(cards, key = { it.id }) { card ->
                var sentence by remember(card.id, card.userSentence) {
                    mutableStateOf(card.userSentence.orEmpty())
                }
                NotebookCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = card.word,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    if (!card.pos.isNullOrBlank()) PosBadge(label = card.pos)
                                }
                                Text(
                                    text = card.meaning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Icon(
                                imageVector = NotebookIcons.Volume,
                                contentDescription = "Đọc từ",
                                tint = palette.textPrimary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { ttsManager.speak(card.word, project.ttsCode, ttsRate) }
                            )
                        }

                        OutlinedTextField(
                            value = sentence,
                            onValueChange = { sentence = it },
                            label = { Text("Câu bạn tự đặt với \"${card.word}\"") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.borderPen,
                                unfocusedBorderColor = palette.borderSubtle,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NotebookSecondaryButton(
                                text = "Đọc câu",
                                leadingIcon = NotebookIcons.Volume,
                                enabled = sentence.isNotBlank(),
                                onClick = { ttsManager.speak(sentence, project.ttsCode, ttsRate) },
                                modifier = Modifier.weight(1f)
                            )
                            NotebookButton(
                                text = "Lưu câu",
                                onClick = {
                                    scope.launch {
                                        vocabRepository.updateUserSentence(card.id, sentence)
                                        onShowMessage("Đã lưu câu cho \"${card.word}\".")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StudyHeaderBar(
    title: String,
    subtitle: String,
    progressText: String?,
    onBack: () -> Unit
) {
    val palette = NotebookTheme.palette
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
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!progressText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.25.dp, palette.borderPen)
                ) {
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
    }
}
