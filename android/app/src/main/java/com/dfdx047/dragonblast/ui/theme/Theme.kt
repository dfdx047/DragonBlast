// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dfdx047.dragonblast.R
import com.dfdx047.dragonblast.data.GameTitle

/**
 * Per-game visual identity palette:
 * - **Raging Blast 2 (RB2):** Classic Dragon Blast Graphite + Ember Amber (#DDA05A) + Steel Blue (#8AA9C7).
 * - **Raging Blast 1 (RB1):** Distinct Solar Cobalt / Ki Storm — Deep Obsidian Indigo (#090D18) +
 *   Electric Cobalt (#4AA3FF) + Super Saiyan Gold (#F4C542).
 */
data class GamePalette(
    val ink: Color,
    val graphite: Color,
    val slate: Color,
    val slateHigh: Color,
    val slateHighest: Color,
    val line: Color,
    val lineSoft: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentGlow: Color,
    val secondary: Color,
    val secondaryDeep: Color,
    val silver: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val onAccent: Color,
)

val Rb2Palette = GamePalette(
    ink = Color(0xFF0B0D11),
    graphite = Color(0xFF0E1014),
    slate = Color(0xFF161A21),
    slateHigh = Color(0xFF1C2129),
    slateHighest = Color(0xFF242A34),
    line = Color(0xFF2A313C),
    lineSoft = Color(0xFF1F252E),
    accent = Color(0xFFDDA05A),
    accentDeep = Color(0xFFB9783A),
    accentGlow = Color(0xFFF2C48A),
    secondary = Color(0xFF8AA9C7),
    secondaryDeep = Color(0xFF4F6B87),
    silver = Color(0xFFD5DAE1),
    text = Color(0xFFE7E9ED),
    textDim = Color(0xFF9AA3AF),
    textFaint = Color(0xFF6C7480),
    onAccent = Color(0xFF2A1A08),
)

val Rb1Palette = GamePalette(
    ink = Color(0xFF070A12),
    graphite = Color(0xFF0A0E19),
    slate = Color(0xFF111829),
    slateHigh = Color(0xFF172136),
    slateHighest = Color(0xFF1F2C46),
    line = Color(0xFF283A5C),
    lineSoft = Color(0xFF1B2740),
    accent = Color(0xFF4EA8FF),          // Electric Cobalt Ki
    accentDeep = Color(0xFF2374C9),
    accentGlow = Color(0xFFA6D4FF),
    secondary = Color(0xFFF4C542),       // Super Saiyan Gold
    secondaryDeep = Color(0xFFB58A1E),
    silver = Color(0xFFDCE7F7),
    text = Color(0xFFECF2FC),
    textDim = Color(0xFF9DB0CC),
    textFaint = Color(0xFF6B7E9E),
    onAccent = Color(0xFF061629),
)

val LocalGamePalette = staticCompositionLocalOf { Rb2Palette }

/** Static default colors kept for non-themed components and legacy references. */
object DbColors {
    val Ink = Rb2Palette.ink
    val Graphite = Rb2Palette.graphite
    val Slate = Rb2Palette.slate
    val SlateHigh = Rb2Palette.slateHigh
    val SlateHighest = Rb2Palette.slateHighest
    val Line = Rb2Palette.line
    val LineSoft = Rb2Palette.lineSoft

    val Ember = Rb2Palette.accent
    val EmberDeep = Rb2Palette.accentDeep
    val EmberGlow = Rb2Palette.accentGlow
    val Steel = Rb2Palette.secondary
    val SteelDeep = Rb2Palette.secondaryDeep
    val Silver = Rb2Palette.silver
    val Text = Rb2Palette.text
    val TextDim = Rb2Palette.textDim
    val TextFaint = Rb2Palette.textFaint

    // RB1 signature colors for selector badges
    val Cobalt = Rb1Palette.accent
    val CobaltDeep = Rb1Palette.accentDeep
    val Gold = Rb1Palette.secondary

    val Ok = Color(0xFF6FBF8E)
    val Warn = Color(0xFFE0B45C)
    val Error = Color(0xFFE2786B)
}

private fun schemeFor(p: GamePalette) = darkColorScheme(
    primary = p.accent,
    onPrimary = p.onAccent,
    primaryContainer = p.slateHighest,
    onPrimaryContainer = p.accentGlow,
    secondary = p.secondary,
    onSecondary = p.ink,
    secondaryContainer = p.slateHigh,
    onSecondaryContainer = p.silver,
    tertiary = p.silver,
    onTertiary = p.graphite,
    background = p.graphite,
    onBackground = p.text,
    surface = p.graphite,
    onSurface = p.text,
    surfaceVariant = p.slateHigh,
    onSurfaceVariant = p.textDim,
    surfaceContainerLowest = p.ink,
    surfaceContainerLow = p.graphite,
    surfaceContainer = p.slate,
    surfaceContainerHigh = p.slateHigh,
    surfaceContainerHighest = p.slateHighest,
    outline = p.line,
    outlineVariant = p.lineSoft,
    error = DbColors.Error,
    onError = Color(0xFF2B0B07),
    inverseSurface = p.silver,
    inverseOnSurface = p.graphite,
    scrim = Color(0xCC000000),
)

val Rajdhani = FontFamily(
    Font(R.font.rajdhani_semibold, FontWeight.SemiBold),
    Font(R.font.rajdhani_bold, FontWeight.Bold),
)

private val DbTypography = Typography().let { t ->
    t.copy(
        headlineMedium = t.headlineMedium.copy(fontFamily = Rajdhani, fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontFamily = Rajdhani, fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontFamily = Rajdhani, fontWeight = FontWeight.Bold, fontSize = 24.sp),
        titleMedium = t.titleMedium.copy(fontFamily = Rajdhani, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 0.3.sp),
        titleSmall = t.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
    )
}

val LogoStyle = TextStyle(
    fontFamily = Rajdhani,
    fontWeight = FontWeight.Bold,
    fontSize = 30.sp,
    letterSpacing = 4.sp,
)

@Composable
fun DragonBlastTheme(game: GameTitle? = null, content: @Composable () -> Unit) {
    val palette = if (game == GameTitle.RB1) Rb1Palette else Rb2Palette
    CompositionLocalProvider(LocalGamePalette provides palette) {
        MaterialTheme(colorScheme = schemeFor(palette), typography = DbTypography, content = content)
    }
}
