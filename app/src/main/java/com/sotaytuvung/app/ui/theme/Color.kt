package com.sotaytuvung.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Mode — Soft Paper Grid
val PaperBackgroundLight = Color(0xFFF8F5EE)
val PaperGridLineLight = Color(0xFFECE6DA)
val BarSurfaceLight = Color(0xFFF2EDE3)
val CardSurfaceLight = Color(0xFFFFFEFA)
val TextPrimaryLight = Color(0xFF2F2C27)
val TextSecondaryLight = Color(0xFF726C62)
val BorderPenLight = Color(0xFF4E4942)
val BorderSubtleLight = Color(0xFFD8D0C2)
val ShadowPaperLight = Color(0xFFDFD7C8)
val ActiveBgLight = Color(0xFF36423E)
val ActiveTextLight = Color(0xFFFAF8F2)

// POS Badge
val PosBgLight = Color(0xFFE3EDF1)
val PosTextLight = Color(0xFF3E6170)
val PosBorderLight = Color(0xFFBCCFD7)

// SRS Pastel-Earth (Light)
val SrsAgainMain = Color(0xFFC36E5E)
val SrsAgainBgLight = Color(0xFFF8EAE7)
val SrsAgainTextLight = Color(0xFF8C4337)

val SrsHardMain = Color(0xFFCCA055)
val SrsHardBgLight = Color(0xFFFBF3E1)
val SrsHardTextLight = Color(0xFF8A6520)

val SrsGoodMain = Color(0xFF6E8E72)
val SrsGoodBgLight = Color(0xFFEBF2EC)
val SrsGoodTextLight = Color(0xFF405E44)

val SrsEasyMain = Color(0xFF62869A)
val SrsEasyBgLight = Color(0xFFE7F0F4)
val SrsEasyTextLight = Color(0xFF39586B)

// Streak Badge
val StreakGold = Color(0xFFC59249)
val StreakBgLight = Color(0xFFFBF3E3)
val StreakTextLight = Color(0xFF875F22)

// Soft Dark Mode
val PaperBackgroundDark = Color(0xFF1E1E1C)
val PaperGridLineDark = Color(0xFF292825)
val BarSurfaceDark = Color(0xFF242320)
val CardSurfaceDark = Color(0xFF262522)
val TextPrimaryDark = Color(0xFFECE7DE)
val TextSecondaryDark = Color(0xFFA7A196)
val BorderPenDark = Color(0xFF46433E)
val BorderSubtleDark = Color(0xFF383631)
val ShadowPaperDark = Color(0xFF121210)
val ActiveBgDark = Color(0xFF566B63)
val ActiveTextDark = Color(0xFFF8F5EE)

val PosBgDark = Color(0xFF26343A)
val PosTextDark = Color(0xFFA6C6D4)
val PosBorderDark = Color(0xFF3D525C)

val SrsAgainBgDark = Color(0xFF3A2825)
val SrsAgainTextDark = Color(0xFFE8A498)
val SrsHardBgDark = Color(0xFF3A3122)
val SrsHardTextDark = Color(0xFFE6C584)
val SrsGoodBgDark = Color(0xFF273429)
val SrsGoodTextDark = Color(0xFFA8C9AC)
val SrsEasyBgDark = Color(0xFF25323A)
val SrsEasyTextDark = Color(0xFFA1C4D6)

val StreakBgDark = Color(0xFF382F21)
val StreakTextDark = Color(0xFFE5BA73)

@Immutable
data class NotebookPalette(
    val isDark: Boolean,
    val paperBackground: Color,
    val gridLine: Color,
    val barSurface: Color,
    val cardSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderPen: Color,
    val borderSubtle: Color,
    val shadowFlat: Color,
    val activeBg: Color,
    val activeText: Color,
    val posBg: Color,
    val posText: Color,
    val posBorder: Color,
    val srsAgain: Color,
    val srsAgainBg: Color,
    val srsAgainText: Color,
    val srsHard: Color,
    val srsHardBg: Color,
    val srsHardText: Color,
    val srsGood: Color,
    val srsGoodBg: Color,
    val srsGoodText: Color,
    val srsEasy: Color,
    val srsEasyBg: Color,
    val srsEasyText: Color,
    val streak: Color,
    val streakBg: Color,
    val streakText: Color,
    val progressTrack: Color
)

val LightNotebookPalette = NotebookPalette(
    isDark = false,
    paperBackground = PaperBackgroundLight,
    gridLine = PaperGridLineLight,
    barSurface = BarSurfaceLight,
    cardSurface = CardSurfaceLight,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    borderPen = BorderPenLight,
    borderSubtle = BorderSubtleLight,
    shadowFlat = ShadowPaperLight,
    activeBg = ActiveBgLight,
    activeText = ActiveTextLight,
    posBg = PosBgLight,
    posText = PosTextLight,
    posBorder = PosBorderLight,
    srsAgain = SrsAgainMain,
    srsAgainBg = SrsAgainBgLight,
    srsAgainText = SrsAgainTextLight,
    srsHard = SrsHardMain,
    srsHardBg = SrsHardBgLight,
    srsHardText = SrsHardTextLight,
    srsGood = SrsGoodMain,
    srsGoodBg = SrsGoodBgLight,
    srsGoodText = SrsGoodTextLight,
    srsEasy = SrsEasyMain,
    srsEasyBg = SrsEasyBgLight,
    srsEasyText = SrsEasyTextLight,
    streak = StreakGold,
    streakBg = StreakBgLight,
    streakText = StreakTextLight,
    progressTrack = Color(0xFFEAE3D5)
)

val DarkNotebookPalette = NotebookPalette(
    isDark = true,
    paperBackground = PaperBackgroundDark,
    gridLine = PaperGridLineDark,
    barSurface = BarSurfaceDark,
    cardSurface = CardSurfaceDark,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    borderPen = BorderPenDark,
    borderSubtle = BorderSubtleDark,
    shadowFlat = ShadowPaperDark,
    activeBg = ActiveBgDark,
    activeText = ActiveTextDark,
    posBg = PosBgDark,
    posText = PosTextDark,
    posBorder = PosBorderDark,
    srsAgain = SrsAgainMain,
    srsAgainBg = SrsAgainBgDark,
    srsAgainText = SrsAgainTextDark,
    srsHard = SrsHardMain,
    srsHardBg = SrsHardBgDark,
    srsHardText = SrsHardTextDark,
    srsGood = SrsGoodMain,
    srsGoodBg = SrsGoodBgDark,
    srsGoodText = SrsGoodTextDark,
    srsEasy = SrsEasyMain,
    srsEasyBg = SrsEasyBgDark,
    srsEasyText = SrsEasyTextDark,
    streak = StreakGold,
    streakBg = StreakBgDark,
    streakText = StreakTextDark,
    progressTrack = Color(0xFF35332E)
)
