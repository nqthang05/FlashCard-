package com.sotaytuvung.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sotaytuvung.app.data.media.ImageStorageManager
import com.sotaytuvung.app.ui.theme.NotebookTheme

@Composable
fun CardImageView(
    imagePath: String?,
    imageStorage: ImageStorageManager,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    contentDescription: String? = null
) {
    val palette = NotebookTheme.palette
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = imagePath) {
        value = imageStorage.loadBitmap(imagePath)
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.paperBackground)
            .border(1.dp, palette.borderSubtle, shape),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null && !loaded.isRecycled) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = NotebookIcons.ImageFrame,
                contentDescription = null,
                tint = palette.textSecondary.copy(alpha = 0.55f)
            )
        }
    }
}
