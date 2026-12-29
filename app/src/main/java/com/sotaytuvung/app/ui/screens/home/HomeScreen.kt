package com.sotaytuvung.app.ui.screens.home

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.domain.model.DeckSummary
import com.sotaytuvung.app.domain.model.ProjectOverviewStats
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.NotebookSecondaryButton
import com.sotaytuvung.app.ui.components.PosBadge
import com.sotaytuvung.app.ui.components.SectionHeader
import com.sotaytuvung.app.ui.components.SegmentedDeckProgressBar
import com.sotaytuvung.app.ui.components.StreakBadge
import com.sotaytuvung.app.ui.theme.NotebookTheme
import java.util.Locale

@Composable
fun HomeScreen(
    activeProject: ProjectEntity,
    projects: List<ProjectEntity>,
    streakCount: Int,
    stats: ProjectOverviewStats,
    decks: List<DeckSummary>,
    dueCount: Int,
    onSelectProject: (Long) -> Unit,
    onCreateProject: (name: String, targetLang: String, ttsCode: String, levelSystem: String?, onResult: (String?) -> Unit) -> Unit,
    onCreateDeck: (title: String, levelTag: String?, onResult: (String?) -> Unit) -> Unit,
    onDeleteDeck: (Long) -> Unit,
    onOpenReview: () -> Unit,
    onOpenImport: () -> Unit,
    onDeckClick: (DeckSummary) -> Unit
) {
    val palette = NotebookTheme.palette
    var showProjectMenu by remember { mutableStateOf(false) }
    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var showCreateDeckDialog by remember { mutableStateOf(false) }
    var deckPendingDelete by remember { mutableStateOf<DeckSummary?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barSurface)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Project Switcher Dropdown Pill
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.25.dp, palette.borderPen),
                        modifier = Modifier.clickable { showProjectMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.activeBg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = activeProject.targetLang.uppercase(Locale.US).take(2),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.activeText
                                )
                            }
                            Text(
                                text = activeProject.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = NotebookIcons.ChevronDown,
                                contentDescription = "Đổi Project",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showProjectMenu,
                        onDismissRequest = { showProjectMenu = false },
                        containerColor = palette.cardSurface,
                        border = BorderStroke(1.25.dp, palette.borderPen)
                    ) {
                        projects.forEach { project ->
                            val isSelected = project.id == activeProject.id
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = project.name,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "(${project.ttsCode})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = NotebookIcons.Check,
                                            contentDescription = null,
                                            tint = palette.srsGood,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    showProjectMenu = false
                                    onSelectProject(project.id)
                                }
                            )
                        }
                        HorizontalDivider(color = palette.borderSubtle)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "+ Tạo Project mới",
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.activeBg
                                )
                            },
                            onClick = {
                                showProjectMenu = false
                                showCreateProjectDialog = true
                            }
                        )
                    }
                }

                StreakBadge(count = streakCount)

                // Notification bell with due count badge
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardSurface)
                        .border(1.25.dp, palette.borderPen, RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenReview),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = NotebookIcons.Bell,
                        contentDescription = "Thẻ cần ôn hôm nay",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    if (dueCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-4).dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.srsAgain)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (dueCount > 99) "99+" else dueCount.toString(),
                                color = palette.cardSurface,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 11.sp
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
        }

        // Scrollable Content
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Today's Overview Card
            item {
                TodayOverviewCard(
                    project = activeProject,
                    stats = stats,
                    dueCount = dueCount,
                    onReviewClick = onOpenReview,
                    onImportClick = onOpenImport
                )
            }

            // Decks section header
            item {
                SectionHeader(
                    title = "Bộ thẻ / Bài học",
                    subtitle = "${decks.size} bộ thẻ • ${stats.totalCards} từ vựng",
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.25.dp, palette.borderPen),
                            modifier = Modifier.clickable { showCreateDeckDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = NotebookIcons.Plus,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Thêm bộ thẻ",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                )
            }

            if (decks.isEmpty()) {
                item {
                    EmptyDecksCard(
                        onCreateDeck = { showCreateDeckDialog = true },
                        onOpenImport = onOpenImport
                    )
                }
            } else {
                items(decks, key = { it.id }) { deck ->
                    DeckListCard(
                        deck = deck,
                        onClick = { onDeckClick(deck) },
                        onDeleteClick = { deckPendingDelete = deck }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showCreateProjectDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateProjectDialog = false },
            onCreate = onCreateProject
        )
    }

    if (showCreateDeckDialog) {
        CreateDeckDialog(
            defaultLevelTag = activeProject.levelSystem,
            onDismiss = { showCreateDeckDialog = false },
            onCreate = onCreateDeck
        )
    }

    deckPendingDelete?.let { deck ->
        AlertDialog(
            onDismissRequest = { deckPendingDelete = null },
            containerColor = palette.cardSurface,
            title = { Text("Xóa bộ thẻ?", color = palette.textPrimary) },
            text = {
                Text(
                    "Bạn có chắc muốn xóa \"${deck.title}\" cùng toàn bộ ${deck.totalCards} từ bên trong?",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDeck(deck.id)
                        deckPendingDelete = null
                    }
                ) {
                    Text("Xóa", color = palette.srsAgainText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deckPendingDelete = null }) {
                    Text("Hủy", color = palette.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun TodayOverviewCard(
    project: ProjectEntity,
    stats: ProjectOverviewStats,
    dueCount: Int,
    onReviewClick: () -> Unit,
    onImportClick: () -> Unit
) {
    val palette = NotebookTheme.palette

    NotebookCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hôm nay",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = buildString {
                            append("TTS: ${project.ttsCode}")
                            if (!project.levelSystem.isNullOrBlank()) {
                                append(" • ${project.levelSystem}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                if (dueCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.srsAgainBg,
                        border = BorderStroke(1.dp, palette.srsAgain)
                    ) {
                        Text(
                            text = "$dueCount từ cần ôn",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.srsAgainText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMiniPill(
                    label = "Từ mới",
                    value = stats.newCards.toString(),
                    bg = palette.srsEasyBg,
                    fg = palette.srsEasyText,
                    border = palette.srsEasy.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                )
                StatMiniPill(
                    label = "Cần ôn",
                    value = stats.dueCards.toString(),
                    bg = palette.srsAgainBg,
                    fg = palette.srsAgainText,
                    border = palette.srsAgain.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                )
                StatMiniPill(
                    label = "Đã vững",
                    value = stats.masteredCards.toString(),
                    bg = palette.srsGoodBg,
                    fg = palette.srsGoodText,
                    border = palette.srsGood.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                )
            }

            if (dueCount > 0) {
                NotebookButton(
                    text = "Ôn tập ngay ($dueCount từ)",
                    onClick = onReviewClick,
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (stats.totalCards == 0) {
                NotebookButton(
                    text = "Nhập file Excel / CSV đầu tiên",
                    leadingIcon = NotebookIcons.ImportFile,
                    onClick = onImportClick,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                NotebookSecondaryButton(
                    text = "Chưa có từ đến hạn — Xem hàng chờ ôn tập",
                    onClick = onReviewClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun StatMiniPill(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    border: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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

@Composable
private fun DeckListCard(
    deck: DeckSummary,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val palette = NotebookTheme.palette

    NotebookCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = deck.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!deck.levelTag.isNullOrBlank()) {
                            PosBadge(label = deck.levelTag)
                        }
                        if (deck.isCompleted) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.srsGoodBg)
                                    .border(1.dp, palette.srsGood, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = NotebookIcons.Check,
                                    contentDescription = "Hoàn thành",
                                    tint = palette.srsGoodText,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append("${deck.totalCards} từ")
                            if (deck.exerciseCount > 0) {
                                append(" • ${deck.exerciseCount} bài tập")
                            }
                            if (deck.dueCards > 0) {
                                append(" • ${deck.dueCards} cần ôn")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDeleteClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = NotebookIcons.Trash,
                        contentDescription = "Xóa bộ thẻ",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            SegmentedDeckProgressBar(
                masteredRatio = deck.masteredRatio,
                learningRatio = deck.learningRatio
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Mới: ${deck.newCards}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "Đang học: ${deck.learningCards}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.srsHardText
                )
                Text(
                    text = "Đã vững: ${deck.masteredCards}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.srsGoodText
                )
            }
        }
    }
}

@Composable
private fun EmptyDecksCard(
    onCreateDeck: () -> Unit,
    onOpenImport: () -> Unit
) {
    val palette = NotebookTheme.palette

    NotebookCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = palette.borderSubtle,
        shadowOffsetY = 2.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = NotebookIcons.Book,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Sổ tay chưa có bộ thẻ nào",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = "Tạo bộ thẻ thủ công (VD: Day 01) hoặc chuẩn bị file Excel / CSV để nhập hàng loạt.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NotebookSecondaryButton(
                    text = "Tạo bộ thẻ",
                    leadingIcon = NotebookIcons.Plus,
                    onClick = onCreateDeck,
                    modifier = Modifier.weight(1f)
                )
                NotebookButton(
                    text = "Nhập file",
                    leadingIcon = NotebookIcons.ImportFile,
                    onClick = onOpenImport,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
