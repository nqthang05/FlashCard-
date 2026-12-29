package com.sotaytuvung.app.ui.screens.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.media.ImageStorageManager
import com.sotaytuvung.app.data.tts.TtsManager
import com.sotaytuvung.app.ui.components.CardImageView
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.PosBadge
import com.sotaytuvung.app.ui.theme.NotebookTheme

@Composable
fun CardPreviewDialog(
    card: VocabCardEntity,
    ttsCode: String,
    ttsRate: Float,
    imageStorage: ImageStorageManager,
    ttsManager: TtsManager,
    onDismiss: () -> Unit
) {
    val palette = NotebookTheme.palette
    Dialog(onDismissRequest = onDismiss) {
        NotebookCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.word,
                            style = MaterialTheme.typography.headlineSmall,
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
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.paperBackground)
                            .border(1.25.dp, palette.borderPen, RoundedCornerShape(10.dp))
                            .clickable { ttsManager.speak(card.word, ttsCode, ttsRate) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = NotebookIcons.Volume,
                            contentDescription = "Nghe phát âm",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (!card.imagePath.isNullOrBlank()) {
                    CardImageView(
                        imagePath = card.imagePath,
                        imageStorage = imageStorage,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .size(110.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                }

                HorizontalDivider(color = palette.borderSubtle)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!card.pos.isNullOrBlank()) PosBadge(label = card.pos)
                    Text(
                        text = card.meaning,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }

                if (!card.example.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.paperBackground,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = card.example,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                            if (!card.exampleMeaning.isNullOrBlank()) {
                                Text(
                                    text = card.exampleMeaning,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }

                NotebookButton(
                    text = "Đóng",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
