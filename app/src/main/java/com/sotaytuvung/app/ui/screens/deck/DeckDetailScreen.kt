package com.sotaytuvung.app.ui.screens.deck

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sotaytuvung.app.data.local.DeckEntity
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.local.VocabCardWithSrs
import com.sotaytuvung.app.data.media.AiImageGenerator
import com.sotaytuvung.app.data.media.ImageStorageManager
import com.sotaytuvung.app.data.repository.VocabRepository
import com.sotaytuvung.app.data.tts.TtsManager
import com.sotaytuvung.app.domain.exercise.StudyMode
import com.sotaytuvung.app.domain.model.SrsStatus
import com.sotaytuvung.app.domain.srs.CardStatusFilter
import com.sotaytuvung.app.domain.srs.SrsScheduler
import com.sotaytuvung.app.ui.components.CardImageView
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.NotebookSecondaryButton
import com.sotaytuvung.app.ui.components.PosBadge
import com.sotaytuvung.app.ui.theme.NotebookTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DeckDetailScreen(
    project: ProjectEntity,
    deck: DeckEntity,
    ttsRate: Float,
    vocabRepository: VocabRepository,
    imageStorage: ImageStorageManager,
    aiImageGenerator: AiImageGenerator? = null,
    ttsManager: TtsManager,
    onBack: () -> Unit,
    onStartStudy: (CardStatusFilter) -> Unit,
    onOpenStudyMode: (StudyMode) -> Unit
) {
    val palette = NotebookTheme.palette
    val scope = rememberCoroutineScope()
    val allCards by remember(deck.id) {
        vocabRepository.observeCardsByDeck(deck.id)
    }.collectAsState(initial = emptyList())

    var selectedFilter by remember { mutableStateOf(CardStatusFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<VocabCardEntity?>(null) }
    var cardToDelete by remember { mutableStateOf<VocabCardEntity?>(null) }
    var batchAiJob by remember { mutableStateOf<Job?>(null) }
    var batchAiStatus by remember { mutableStateOf<String?>(null) }

    val now = remember(allCards) { System.currentTimeMillis() }
    val filteredCards = remember(allCards, selectedFilter, now) {
        allCards.filter { item ->
            SrsScheduler.matchesFilter(item.toProgressEntity(project.id), selectedFilter, now)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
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
                        .size(38.dp)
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
                        text = deck.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${allCards.size} từ vựng • TTS: ${project.ttsCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.25.dp, palette.borderPen),
                    modifier = Modifier.clickable { showAddDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = NotebookIcons.Plus,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Thêm từ",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
        }

        // Content
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (allCards.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NotebookButton(
                            text = if (selectedFilter == CardStatusFilter.ALL) {
                                "Học Flashcard (${allCards.size} từ)"
                            } else {
                                "Học nhóm \"${selectedFilter.label}\" (${filteredCards.size} từ)"
                            },
                            leadingIcon = NotebookIcons.Play,
                            enabled = filteredCards.isNotEmpty(),
                            onClick = { onStartStudy(selectedFilter) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                StudyMode.MCQ to NotebookIcons.Target,
                                StudyMode.TYPING to NotebookIcons.Keyboard,
                                StudyMode.FILL_BLANK to NotebookIcons.FillBlank,
                                StudyMode.REPEAT_3X to NotebookIcons.Repeat,
                                StudyMode.SENTENCE to NotebookIcons.PenLine
                            ).forEach { (mode, icon) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.25.dp, palette.borderPen),
                                    modifier = Modifier.clickable { onOpenStudyMode(mode) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = palette.textPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Optional rate-limited batch AI illustration generator with Stop button
                        val missingImgCards = allCards.filter { it.card.imagePath.isNullOrBlank() }
                        if (aiImageGenerator != null && aiImageGenerator.isConfigured() && (missingImgCards.isNotEmpty() || batchAiJob != null)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (batchAiJob?.isActive == true) {
                                    Text(
                                        text = batchAiStatus ?: "Đang tạo ảnh AI...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    NotebookSecondaryButton(
                                        text = "Dừng",
                                        onClick = {
                                            batchAiJob?.cancel()
                                            batchAiJob = null
                                            batchAiStatus = "Đã dừng."
                                        }
                                    )
                                } else {
                                    NotebookSecondaryButton(
                                        text = "Tạo ảnh AI hàng loạt (${missingImgCards.size} thẻ thiếu ảnh)",
                                        onClick = {
                                            batchAiJob = scope.launch {
                                                var done = 0
                                                var failed = 0
                                                for ((idx, item) in missingImgCards.withIndex()) {
                                                    batchAiStatus = "Đang tạo ${idx + 1}/${missingImgCards.size}: ${item.card.word}"
                                                    val res = aiImageGenerator.generateForCard(item.card)
                                                    res.onSuccess { path ->
                                                        vocabRepository.updateVocabCard(item.card.copy(imagePath = path))
                                                        done++
                                                    }.onFailure { failed++ }
                                                    delay(1_200L) // gentle rate limit
                                                }
                                                batchAiStatus = "Xong: $done thành công, $failed lỗi."
                                                batchAiJob = null
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Status filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardStatusFilter.entries.forEach { filter ->
                        val count = allCards.count {
                            SrsScheduler.matchesFilter(it.toProgressEntity(project.id), filter, now)
                        }
                        val selected = filter == selectedFilter
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.activeBg else palette.cardSurface,
                            border = BorderStroke(
                                1.25.dp,
                                if (selected) palette.borderPen else palette.borderSubtle
                            ),
                            modifier = Modifier.clickable { selectedFilter = filter }
                        ) {
                            Text(
                                text = "${filter.label} ($count)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.activeText else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            if (filteredCards.isEmpty()) {
                item {
                    NotebookCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = palette.borderSubtle,
                        shadowOffsetY = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (allCards.isEmpty()) {
                                    "Bộ thẻ này chưa có từ vựng nào"
                                } else {
                                    "Không có thẻ nào ở trạng thái \"${selectedFilter.label}\""
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            if (allCards.isEmpty()) {
                                NotebookButton(
                                    text = "Thêm từ đầu tiên",
                                    leadingIcon = NotebookIcons.Plus,
                                    onClick = { showAddDialog = true }
                                )
                            }
                        }
                    }
                }
            } else {
                items(filteredCards, key = { it.card.id }) { item ->
                    VocabCardRow(
                        item = item,
                        projectId = project.id,
                        ttsCode = project.ttsCode,
                        ttsRate = ttsRate,
                        imageStorage = imageStorage,
                        ttsManager = ttsManager,
                        onEdit = { editingCard = item.card },
                        onDelete = { cardToDelete = item.card }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddDialog) {
        VocabCardEditorDialog(
            initialCard = null,
            imageStorage = imageStorage,
            aiImageGenerator = aiImageGenerator,
            onDismiss = { showAddDialog = false },
            onSave = { word, meaning, pos, phonetic, example, exampleMeaning, imagePath ->
                scope.launch {
                    vocabRepository.addVocabCard(
                        projectId = project.id,
                        deckId = deck.id,
                        word = word,
                        meaning = meaning,
                        pos = pos,
                        phonetic = phonetic,
                        example = example,
                        exampleMeaning = exampleMeaning,
                        imagePath = imagePath
                    )
                    showAddDialog = false
                }
            }
        )
    }

    editingCard?.let { card ->
        VocabCardEditorDialog(
            initialCard = card,
            imageStorage = imageStorage,
            aiImageGenerator = aiImageGenerator,
            onDismiss = { editingCard = null },
            onSave = { word, meaning, pos, phonetic, example, exampleMeaning, imagePath ->
                scope.launch {
                    if (card.imagePath != null && card.imagePath != imagePath) {
                        imageStorage.deleteImage(card.imagePath)
                    }
                    vocabRepository.updateVocabCard(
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
            }
        )
    }

    cardToDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { cardToDelete = null },
            containerColor = palette.cardSurface,
            title = { Text("Xóa thẻ từ?", color = palette.textPrimary) },
            text = { Text("Xóa \"${card.word}\" khỏi bộ thẻ này?", color = palette.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            imageStorage.deleteImage(card.imagePath)
                            vocabRepository.deleteVocabCard(card)
                            cardToDelete = null
                        }
                    }
                ) {
                    Text("Xóa", color = palette.srsAgainText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { cardToDelete = null }) {
                    Text("Hủy", color = palette.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun VocabCardRow(
    item: VocabCardWithSrs,
    projectId: Long,
    ttsCode: String,
    ttsRate: Float,
    imageStorage: ImageStorageManager,
    ttsManager: TtsManager,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = NotebookTheme.palette
    val card = item.card
    val progress = item.toProgressEntity(projectId)
    val status = SrsStatus.fromRaw(progress?.status)

    val (statusLabel, statusBg, statusFg) = when {
        progress?.isHardFlagged == true -> Triple("Khó / Cần ôn", palette.srsAgainBg, palette.srsAgainText)
        status == SrsStatus.MASTERED -> Triple("Đã vững", palette.srsGoodBg, palette.srsGoodText)
        status == SrsStatus.REVIEW -> Triple("Đã thuộc", palette.srsEasyBg, palette.srsEasyText)
        status == SrsStatus.LEARNING -> Triple("Đang học", palette.srsHardBg, palette.srsHardText)
        else -> Triple("Mới", palette.progressTrack, palette.textSecondary)
    }

    NotebookCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!card.imagePath.isNullOrBlank()) {
                CardImageView(
                    imagePath = card.imagePath,
                    imageStorage = imageStorage,
                    cornerRadius = 10.dp,
                    modifier = Modifier.size(50.dp),
                    contentDescription = card.word
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = card.word,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!card.pos.isNullOrBlank()) {
                        PosBadge(label = card.pos)
                    }
                }
                if (!card.phonetic.isNullOrBlank()) {
                    Text(
                        text = card.phonetic,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = card.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.paperBackground)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                        .clickable { ttsManager.speak(card.word, ttsCode, ttsRate) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = NotebookIcons.Volume,
                        contentDescription = "Đọc từ",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onEdit),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = NotebookIcons.Edit,
                            contentDescription = "Sửa",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = NotebookIcons.Trash,
                            contentDescription = "Xóa",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
