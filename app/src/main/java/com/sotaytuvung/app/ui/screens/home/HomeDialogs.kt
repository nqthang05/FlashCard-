package com.sotaytuvung.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sotaytuvung.app.domain.model.LanguagePresets
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookSecondaryButton
import com.sotaytuvung.app.ui.theme.NotebookTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, targetLang: String, ttsCode: String, levelSystem: String?, onResult: (String?) -> Unit) -> Unit
) {
    val palette = NotebookTheme.palette
    var selectedPreset by remember { mutableStateOf(LanguagePresets.English) }
    var name by remember { mutableStateOf(LanguagePresets.English.suggestedProjectName) }
    var targetLang by remember { mutableStateOf(LanguagePresets.English.targetLang) }
    var ttsCode by remember { mutableStateOf(LanguagePresets.English.ttsCode) }
    var levelSystem by remember { mutableStateOf(LanguagePresets.English.defaultLevelSystem.orEmpty()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.borderPen,
        unfocusedBorderColor = palette.borderSubtle,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.textPrimary,
        unfocusedLabelColor = palette.textSecondary,
        cursorColor = palette.activeBg
    )

    Dialog(onDismissRequest = onDismiss) {
        NotebookCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tạo Project mới",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LanguagePresets.all.forEach { preset ->
                        val selected = preset.code == selectedPreset.code
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) palette.activeBg else palette.paperBackground,
                            border = BorderStroke(
                                1.dp,
                                if (selected) palette.borderPen else palette.borderSubtle
                            ),
                            modifier = Modifier.clickable {
                                selectedPreset = preset
                                name = preset.suggestedProjectName
                                targetLang = preset.targetLang
                                ttsCode = preset.ttsCode
                                levelSystem = preset.defaultLevelSystem.orEmpty()
                                errorMessage = null
                            }
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.activeText else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Tên Project") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = levelSystem,
                    onValueChange = { levelSystem = it },
                    label = { Text("Hệ cấp độ (tùy chọn)") },
                    placeholder = { Text("TOEIC, HSK, JLPT...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedPreset.code == "custom") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetLang,
                            onValueChange = { targetLang = it; errorMessage = null },
                            label = { Text("Mã NN") },
                            placeholder = { Text("fr") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ttsCode,
                            onValueChange = { ttsCode = it; errorMessage = null },
                            label = { Text("Mã TTS") },
                            placeholder = { Text("fr-FR") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.srsAgainText
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    NotebookSecondaryButton(text = "Hủy", onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    NotebookButton(
                        text = "Tạo mới",
                        onClick = {
                            onCreate(
                                name,
                                targetLang,
                                ttsCode,
                                levelSystem.takeIf { it.isNotBlank() }
                            ) { err ->
                                if (err == null) onDismiss() else errorMessage = err
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CreateDeckDialog(
    defaultLevelTag: String?,
    onDismiss: () -> Unit,
    onCreate: (title: String, levelTag: String?, onResult: (String?) -> Unit) -> Unit
) {
    val palette = NotebookTheme.palette
    var title by remember { mutableStateOf("") }
    var levelTag by remember { mutableStateOf(defaultLevelTag.orEmpty()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.borderPen,
        unfocusedBorderColor = palette.borderSubtle,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.textPrimary,
        unfocusedLabelColor = palette.textSecondary,
        cursorColor = palette.activeBg
    )

    Dialog(onDismissRequest = onDismiss) {
        NotebookCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Thêm bộ thẻ / bài học",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMessage = null },
                    label = { Text("Tên bộ thẻ (VD: Day 01)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = levelTag,
                    onValueChange = { levelTag = it },
                    label = { Text("Nhãn cấp độ (tùy chọn)") },
                    placeholder = { Text("VD: N5, HSK 1, B1...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.srsAgainText
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    NotebookSecondaryButton(text = "Hủy", onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    NotebookButton(
                        text = "Lưu",
                        onClick = {
                            onCreate(title, levelTag.takeIf { it.isNotBlank() }) { err ->
                                if (err == null) onDismiss() else errorMessage = err
                            }
                        }
                    )
                }
            }
        }
    }
}
