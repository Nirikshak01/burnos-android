package com.burnos.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class BurnOsPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val ink: Color,
    val mutedInk: Color,
    val border: Color,
    val borderWidth: Dp,
    val hardShadowOffset: Dp,
    val accent: Color,
    val onAccent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val codeBackground: Color,
    val codeInk: Color,
)

val LightBurnOsPalette = BurnOsPalette(
    isDark = false,
    background = Color(0xFFFAF6EE),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF3EDE0),
    ink = Color(0xFF111111),
    mutedInk = Color(0xFF5A564F),
    border = Color(0xFF111111),
    borderWidth = 1.5.dp,
    hardShadowOffset = 3.dp,
    accent = Color(0xFFF2542D),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF1E7E5A),
    warning = Color(0xFFC47717),
    error = Color(0xFFD92D20),
    codeBackground = Color(0xFF161618),
    codeInk = Color(0xFFF3EDE0),
)

val DarkBurnOsPalette = BurnOsPalette(
    isDark = true,
    background = Color(0xFF0E0E10),
    surface = Color(0xFF1A1A1E),
    surfaceVariant = Color(0xFF232329),
    ink = Color(0xFFF4F3EE),
    mutedInk = Color(0xFFA0A0A8),
    border = Color(0xFF2E2E36),
    borderWidth = 1.dp,
    hardShadowOffset = 0.dp,
    accent = Color(0xFFFF3B30),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF34C759),
    warning = Color(0xFFFF9F0A),
    error = Color(0xFFFF453A),
    codeBackground = Color(0xFF09090B),
    codeInk = Color(0xFFE4E4E7),
)

val LocalBurnOsPalette = staticCompositionLocalOf { LightBurnOsPalette }

@Composable
fun BurnOsTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = if (darkMode) DarkBurnOsPalette else LightBurnOsPalette
    val colorScheme = if (darkMode) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.mutedInk,
            outline = palette.border,
            error = palette.error,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.mutedInk,
            outline = palette.border,
            error = palette.error,
        )
    }

    CompositionLocalProvider(LocalBurnOsPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
