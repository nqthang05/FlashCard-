package com.sotaytuvung.app.ui.screens.review

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.repository.VocabRepository
import com.sotaytuvung.app.data.tts.TtsManager
import com.sotaytuvung.app.domain.model.DeckSummary
import com.sotaytuvung.app.domain.model.ProjectOverviewStats
import com.sotaytuvung.app.domain.srs.CardStatusFilter
import com.sotaytuvung.app.domain.srs.SrsScheduler
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.SectionHeader
import com.sotaytuvung.app.ui.theme.NotebookTheme

@Composable
fun ReviewTabScreen(
    activeProject: ProjectEntity,
    stats: ProjectOverviewStats,
    decks: List<DeckSummary>,
    ttsRate: Float,
    vocabRepository: VocabRepository,
    ttsManager: TtsManager,
    onStartDueSession: () -> Unit,
    onOpenDeckStudy: (Long, CardStatusFilter) -> Unit
) {
    val palette = NotebookTheme.palette
    val allProjectCards by remember(activeProject.id) {
        vocabRepository.observeCardsByProject(activeProject.id)
    }.collectAsState(initial = emptyList())

    var selectedFilter by remember { mutableStateOf(CardStatusFilter.DUE) }
    val now = remember(allProjectCards) { System.currentTimeMillis() }
    val dueCardsCount = remember(allProjectCards, now) {
        allProjectCards.count {
            val p = it.toProgressEntity(activeProject.id)
            (p?.nextReviewAt != null && p.nextReviewAt <= now) || p?.isHardFlagged == true
        }
    }
    val filteredCards = remember(allProjectCards, selectedFilter, now) {
        allProjectCards.filter {
            SrsScheduler.matchesFilter(it.toProgressEntity(activeProject.id), selectedFilter, now)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barSurface)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Ôn tập SRS",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = activeProject.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Tổng quan trạng thái thẻ",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReviewStatusBox("Chưa học", stats.newCards, palette.srsEasyBg, palette.srsEasyText, palette.srsEasy, Modifier.weight(1f))
                            ReviewStatusBox("Đang học", stats.learningCards, palette.srsHardBg, palette.srsHardText, palette.srsHard, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReviewStatusBox("Cần ôn", dueCardsCount, palette.srsAgainBg, palette.srsAgainText, palette.srsAgain, Modifier.weight(1f))
                            ReviewStatusBox("Đã vững", stats.masteredCards, palette.srsGoodBg, palette.srsGoodText, palette.srsGood, Modifier.weight(1f))
                        }

                        NotebookButton(
                            text = if (dueCardsCount > 0) {
                                "Bắt đầu ôn tập ($dueCardsCount từ)"
                            } else {
                                "Chưa có từ đến hạn hôm nay"
                            },
                            leadingIcon = NotebookIcons.Play,
                            enabled = dueCardsCount > 0,
                            onClick = onStartDueSession,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Decks with due/new cards quick launch
            val priorityDecks = decks.filter { it.dueCards > 0 || it.learningCards > 0 }
            if (priorityDecks.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Bộ thẻ cần ôn ưu tiên",
                        subtitle = "Chạm để vào học Flashcard ngay"
                    )
                }
                items(priorityDecks, key = { "deck_${it.id}" }) { deck ->
                    NotebookCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onOpenDeckStudy(deck.id, CardStatusFilter.ALL) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = deck.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${deck.totalCards} từ • ${deck.dueCards} đến hạn • ${deck.learningCards} đang học",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            if (deck.dueCards > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.srsAgainBg,
                                    border = BorderStroke(1.dp, palette.srsAgain)
                                ) {
                                    Text(
                                        text = "${deck.dueCards} từ",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.srsAgainText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Project-wide status filter list
            item {
                SectionHeader(
                    title = "Lọc từ toàn Project",
                    subtitle = "${filteredCards.size} từ phù hợp"
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardStatusFilter.entries.forEach { filter ->
                        val count = allProjectCards.count {
                            SrsScheduler.matchesFilter(it.toProgressEntity(activeProject.id), filter, now)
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
                        Text(
                            text = "Không có từ nào trong mục \"${selectedFilter.label}\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                items(filteredCards.take(40), key = { "card_${it.card.id}" }) { item ->
                    NotebookCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        shadowOffsetY = 2.dp,
                        onClick = { onOpenDeckStudy(item.card.deckId, CardStatusFilter.ALL) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.card.word,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.card.meaning} • ${item.deckTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = NotebookIcons.Volume,
                                contentDescription = "Nghe phát âm",
                                tint = palette.textPrimary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        ttsManager.speak(item.card.word, activeProject.ttsCode, ttsRate)
                                    }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ReviewStatusBox(
    label: String,
    count: Int,
    bg: Color,
    fg: Color,
    border: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.9f)
            )
        }
    }
}
