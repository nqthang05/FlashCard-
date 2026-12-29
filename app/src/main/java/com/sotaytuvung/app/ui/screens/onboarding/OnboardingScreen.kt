package com.sotaytuvung.app.ui.screens.onboarding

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sotaytuvung.app.domain.model.LanguagePresets
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.theme.NotebookTheme
import com.sotaytuvung.app.ui.theme.paperGridBackground
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onCompleted: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val palette = NotebookTheme.palette
    val scrollState = rememberScrollState()

    val reminderTimes = listOf(7 to 0, 12 to 30, 20 to 0, 21 to 0, 22 to 0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .paperGridBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand intro header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.activeBg)
                    .border(1.5.dp, palette.borderPen, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = NotebookIcons.Book,
                    contentDescription = null,
                    tint = palette.activeText,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column {
                Text(
                    text = "Sổ Tay Từ Vựng",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "Học ngoại ngữ offline kiểu sổ tay ô ly",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        // Main onboarding notebook card
        NotebookCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "1. Chọn ngôn ngữ bạn muốn học",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LanguagePresets.all.forEach { preset ->
                        val selected = preset.code == state.selectedPreset.code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.activeBg else palette.paperBackground,
                            border = BorderStroke(
                                1.25.dp,
                                if (selected) palette.borderPen else palette.borderSubtle
                            ),
                            modifier = Modifier.clickable { viewModel.selectPreset(preset) }
                        ) {
                            Text(
                                text = if (preset.code == "custom") preset.label
                                else "${preset.label} (${preset.ttsCode})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.activeText else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = "2. Đặt tên sổ tay (Project)",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )

                val textFieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.borderPen,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    focusedContainerColor = palette.paperBackground.copy(alpha = 0.5f),
                    unfocusedContainerColor = palette.paperBackground.copy(alpha = 0.35f),
                    focusedLabelColor = palette.textPrimary,
                    unfocusedLabelColor = palette.textSecondary,
                    cursorColor = palette.activeBg
                )

                OutlinedTextField(
                    value = state.projectName,
                    onValueChange = viewModel::updateProjectName,
                    label = { Text("Tên Project (VD: Tiếng Anh TOEIC)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.levelSystem,
                    onValueChange = viewModel::updateLevelSystem,
                    label = { Text("Hệ cấp độ (tùy chọn: TOEIC, HSK, JLPT...)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.selectedPreset.code == "custom") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.targetLang,
                            onValueChange = viewModel::updateTargetLang,
                            label = { Text("Mã ngôn ngữ") },
                            placeholder = { Text("fr") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = textFieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.ttsCode,
                            onValueChange = viewModel::updateTtsCode,
                            label = { Text("Mã TTS") },
                            placeholder = { Text("fr-FR") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = textFieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Reminder card
        NotebookCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "3. Giờ nhắc ôn hằng ngày",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Có thể đổi lại trong mục Cài đặt bất kỳ lúc nào",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Switch(
                        checked = state.reminderEnabled,
                        onCheckedChange = viewModel::toggleReminder,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.cardSurface,
                            checkedTrackColor = palette.srsGood,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.progressTrack
                        )
                    )
                }

                if (state.reminderEnabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        reminderTimes.forEach { (h, m) ->
                            val selected = h == state.reminderHour && m == state.reminderMinute
                            val label = String.format(Locale.US, "%02d:%02d", h, m)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.activeBg else palette.paperBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.borderPen else palette.borderSubtle
                                ),
                                modifier = Modifier.clickable { viewModel.setReminderTime(h, m) }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.activeText else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.toggleSampleDeck(!state.includeSampleDeck) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = state.includeSampleDeck,
                        onCheckedChange = viewModel::toggleSampleDeck,
                        colors = CheckboxDefaults.colors(
                            checkedColor = palette.activeBg,
                            checkmarkColor = palette.activeText,
                            uncheckedColor = palette.borderPen
                        )
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Tạo kèm 1 bộ thẻ mẫu (3 từ) để xem thử giao diện",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.srsAgainBg,
                border = BorderStroke(1.dp, palette.srsAgain),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.srsAgainText,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        NotebookButton(
            text = if (state.isSubmitting) "Đang tạo sổ tay..." else "Tạo sổ tay & bắt đầu học",
            enabled = !state.isSubmitting,
            onClick = { viewModel.submit(onCompleted) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        )

        Spacer(Modifier.height(12.dp))
    }
}
