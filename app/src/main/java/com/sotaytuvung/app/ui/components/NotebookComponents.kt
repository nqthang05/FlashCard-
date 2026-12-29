package com.sotaytuvung.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sotaytuvung.app.ui.theme.NotebookTheme

/**
 * Notebook-styled card with crisp pen border and flat hard offset shadow (no heavy blur).
 */
@Composable
fun NotebookCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    borderWidth: Dp = 1.25.dp,
    shadowOffsetY: Dp = 3.dp,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    shadowColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val palette = NotebookTheme.palette
    val bg = backgroundColor ?: palette.cardSurface
    val border = borderColor ?: palette.borderPen
    val shadow = shadowColor ?: palette.shadowFlat
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .drawBehind {
                if (shadowOffsetY > 0.dp) {
                    val radiusPx = cornerRadius.toPx()
                    drawRoundRect(
                        color = shadow,
                        topLeft = Offset(0f, shadowOffsetY.toPx()),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                }
            }
            .clip(shape)
            .background(bg)
            .border(BorderStroke(borderWidth, border), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Flat pen-bordered button matching the notebook style.
 */
@Composable
fun NotebookButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null,
    leadingIcon: ImageVector? = null,
    cornerRadius: Dp = 12.dp,
    shadowOffsetY: Dp = 2.dp
) {
    val palette = NotebookTheme.palette
    val bg = if (enabled) (containerColor ?: palette.activeBg) else palette.progressTrack
    val fg = if (enabled) (contentColor ?: palette.activeText) else palette.textSecondary
    val border = if (enabled) (borderColor ?: palette.borderPen) else palette.borderSubtle
    val shape = RoundedCornerShape(cornerRadius)

    Row(
        modifier = modifier
            .drawBehind {
                if (enabled && shadowOffsetY > 0.dp) {
                    val radiusPx = cornerRadius.toPx()
                    drawRoundRect(
                        color = palette.shadowFlat,
                        topLeft = Offset(0f, shadowOffsetY.toPx()),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                }
            }
            .clip(shape)
            .background(bg)
            .border(BorderStroke(1.25.dp, border), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NotebookSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val palette = NotebookTheme.palette
    NotebookButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        containerColor = palette.cardSurface,
        contentColor = palette.textPrimary,
        borderColor = palette.borderPen,
        leadingIcon = leadingIcon,
        shadowOffsetY = 2.dp
    )
}

@Composable
fun PosBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = NotebookTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = palette.posBg,
        border = BorderStroke(1.dp, palette.posBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.posText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun StreakBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    val palette = NotebookTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = palette.streakBg,
        border = BorderStroke(1.25.dp, palette.streak.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = NotebookIcons.Bolt,
                contentDescription = "Chuỗi ngày học",
                tint = palette.streak,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.streakText
            )
        }
    }
}

@Composable
fun SegmentedDeckProgressBar(
    masteredRatio: Float,
    learningRatio: Float,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp
) {
    val palette = NotebookTheme.palette
    val safeMastered = masteredRatio.coerceIn(0f, 1f)
    val safeLearning = learningRatio.coerceIn(0f, 1f - safeMastered)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(palette.progressTrack)
            .border(0.75.dp, palette.borderSubtle, RoundedCornerShape(50))
    ) {
        if (safeMastered > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(safeMastered)
                    .background(palette.srsGood)
            )
        }
        if (safeLearning > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(safeLearning)
                    .background(palette.srsHard)
            )
        }
        val remaining = (1f - safeMastered - safeLearning).coerceAtLeast(0f)
        if (remaining > 0f) {
            Spacer(modifier = Modifier.weight(remaining))
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val palette = NotebookTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}
