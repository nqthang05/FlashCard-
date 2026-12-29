package com.sotaytuvung.app.ui.screens.deck

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.media.AiImageGenerator
import com.sotaytuvung.app.data.media.ImageStorageManager
import com.sotaytuvung.app.ui.components.CardImageView
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.NotebookSecondaryButton
import com.sotaytuvung.app.ui.theme.NotebookTheme
import kotlinx.coroutines.launch

@Composable
fun VocabCardEditorDialog(
    initialCard: VocabCardEntity?,
    imageStorage: ImageStorageManager,
    aiImageGenerator: AiImageGenerator? = null,
    onDismiss: () -> Unit,
    onSave: (
        word: String,
        meaning: String,
        pos: String?,
        phonetic: String?,
        example: String?,
        exampleMeaning: String?,
        imagePath: String?
    ) -> Unit
) {
    val palette = NotebookTheme.palette
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var word by remember { mutableStateOf(initialCard?.word.orEmpty()) }
    var meaning by remember { mutableStateOf(initialCard?.meaning.orEmpty()) }
    var pos by remember { mutableStateOf(initialCard?.pos.orEmpty()) }
    var phonetic by remember { mutableStateOf(initialCard?.phonetic.orEmpty()) }
    var example by remember { mutableStateOf(initialCard?.example.orEmpty()) }
    var exampleMeaning by remember { mutableStateOf(initialCard?.exampleMeaning.orEmpty()) }
    var imagePath by remember { mutableStateOf(initialCard?.imagePath) }
    var isSavingImage by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingImage = true
            scope.launch {
                val saved = imageStorage.saveFromUri(uri)
                isSavingImage = false
                if (saved != null) {
                    imagePath = saved
                } else {
                    errorMessage = "Không thể nén ảnh đã chọn."
                }
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.borderPen,
        unfocusedBorderColor = palette.borderSubtle,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.textPrimary,
        unfocusedLabelColor = palette.textSecondary,
        cursorColor = palette.activeBg
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NotebookCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialCard == null) "Thêm thẻ từ mới" else "Sửa thẻ từ",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.paperBackground,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.clickable(onClick = onDismiss)
                    ) {
                        Icon(
                            imageVector = NotebookIcons.Close,
                            contentDescription = "Đóng",
                            tint = palette.textPrimary,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                }

                // Image Picker Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CardImageView(
                        imagePath = imagePath,
                        imageStorage = imageStorage,
                        cornerRadius = 12.dp,
                        modifier = Modifier.size(72.dp),
                        contentDescription = "Ảnh minh họa"
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        NotebookSecondaryButton(
                            text = if (isSavingImage) "Đang nén WebP..." else "Chọn ảnh từ thư viện",
                            leadingIcon = NotebookIcons.ImageFrame,
                            enabled = !isSavingImage,
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!imagePath.isNullOrBlank()) {
                            Text(
                                text = "Gỡ ảnh minh họa",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.srsAgainText,
                                modifier = Modifier
                                    .clickable { imagePath = null }
                                    .padding(vertical = 2.dp)
                            )
                        } else {
                            Text(
                                text = "Tự động nén WebP <= 640px, lưu offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        if (aiImageGenerator != null && aiImageGenerator.isConfigured()) {
                            NotebookSecondaryButton(
                                text = if (isSavingImage) "Đang tạo ảnh..." else "Tạo ảnh minh họa AI",
                                enabled = !isSavingImage && word.isNotBlank() && meaning.isNotBlank(),
                                onClick = {
                                    isSavingImage = true
                                    errorMessage = null
                                    scope.launch {
                                        val tempCard = (initialCard ?: VocabCardEntity(
                                            deckId = 0,
                                            word = word,
                                            meaning = meaning
                                        )).copy(word = word, meaning = meaning)
                                        val res = aiImageGenerator.generateForCard(tempCard)
                                        isSavingImage = false
                                        res.onSuccess { path -> imagePath = path }
                                            .onFailure { err -> errorMessage = err.message ?: "Lỗi tạo ảnh AI." }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it; errorMessage = null },
                    label = { Text("Từ vựng / Cụm từ *") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it; errorMessage = null },
                    label = { Text("Nghĩa tiếng Việt *") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = pos,
                        onValueChange = { pos = it },
                        label = { Text("Từ loại") },
                        placeholder = { Text("Danh từ, n, v...") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phonetic,
                        onValueChange = { phonetic = it },
                        label = { Text("IPA / Pinyin") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = example,
                    onValueChange = { example = it },
                    label = { Text("Câu ví dụ (tùy chọn)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = exampleMeaning,
                    onValueChange = { exampleMeaning = it },
                    label = { Text("Nghĩa câu ví dụ (tùy chọn)") },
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

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    NotebookSecondaryButton(text = "Hủy", onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    NotebookButton(
                        text = "Lưu thẻ",
                        enabled = !isSavingImage,
                        onClick = {
                            if (word.isBlank()) {
                                errorMessage = "Vui lòng nhập từ vựng."
                                return@NotebookButton
                            }
                            if (meaning.isBlank()) {
                                errorMessage = "Vui lòng nhập nghĩa tiếng Việt."
                                return@NotebookButton
                            }
                            onSave(
                                word,
                                meaning,
                                pos.takeIf { it.isNotBlank() },
                                phonetic.takeIf { it.isNotBlank() },
                                example.takeIf { it.isNotBlank() },
                                exampleMeaning.takeIf { it.isNotBlank() },
                                imagePath
                            )
                        }
                    )
                }
            }
        }
    }
}
