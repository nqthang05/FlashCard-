package com.sotaytuvung.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalNotebookPalette = staticCompositionLocalOf { LightNotebookPalette }

object NotebookTheme {
    val palette: NotebookPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalNotebookPalette.current
}

private val LightColorScheme = lightColorScheme(
    primary = ActiveBgLight,
    onPrimary = ActiveTextLight,
    secondary = SrsGoodMain,
    onSecondary = CardSurfaceLight,
    background = PaperBackgroundLight,
    onBackground = TextPrimaryLight,
    surface = CardSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = BarSurfaceLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderPenLight,
    outlineVariant = BorderSubtleLight,
    error = SrsAgainMain,
    onError = CardSurfaceLight
)

private val DarkColorScheme = darkColorScheme(
    primary = ActiveBgDark,
    onPrimary = ActiveTextDark,
    secondary = SrsGoodMain,
    onSecondary = PaperBackgroundDark,
    background = PaperBackgroundDark,
    onBackground = TextPrimaryDark,
    surface = CardSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = BarSurfaceDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderPenDark,
    outlineVariant = BorderSubtleDark,
    error = SrsAgainMain,
    onError = PaperBackgroundDark
)

@Composable
fun SoTayTuVungTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkNotebookPalette else LightNotebookPalette
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = palette.barSurface.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = palette.barSurface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalNotebookPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NotebookTypography,
            content = content
        )
    }
}
