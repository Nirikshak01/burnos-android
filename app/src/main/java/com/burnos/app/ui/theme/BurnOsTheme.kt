package com.burnos.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.R

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_medium, FontWeight.SemiBold),
    Font(R.font.inter_medium, FontWeight.Bold),
    Font(R.font.inter_medium, FontWeight.ExtraBold),
)

val BurnOsTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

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
    val primaryAction: Color,
    val onPrimaryAction: Color,
    val softShadowColor: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val codeBackground: Color,
    val codeInk: Color,
)

val LightBurnOsPalette = BurnOsPalette(
    isDark = false,
    background = Color(0xFFFCFCFC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF4F4F5),
    ink = Color(0xFF111111),
    mutedInk = Color(0xFF6B6B6B),
    border = Color(0xFFE8E8E8),
    borderWidth = 1.dp,
    primaryAction = Color(0xFF111111),
    onPrimaryAction = Color(0xFFFFFFFF),
    softShadowColor = Color(0x14000000),
    success = Color(0xFF16794B),
    warning = Color(0xFFB45309),
    error = Color(0xFFC62828),
    codeBackground = Color(0xFF141416),
    codeInk = Color(0xFFF4F4F5),
)

val DarkBurnOsPalette = BurnOsPalette(
    isDark = true,
    background = Color(0xFF0E0E10),
    surface = Color(0xFF17171A),
    surfaceVariant = Color(0xFF222226),
    ink = Color(0xFFF4F4F6),
    mutedInk = Color(0xFF9A9AA2),
    border = Color(0xFF2A2A30),
    borderWidth = 1.dp,
    primaryAction = Color(0xFFF4F4F6),
    onPrimaryAction = Color(0xFF111111),
    softShadowColor = Color(0x33000000),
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
            primary = palette.primaryAction,
            onPrimary = palette.onPrimaryAction,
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
            primary = palette.primaryAction,
            onPrimary = palette.onPrimaryAction,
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
            typography = BurnOsTypography,
            content = content,
        )
    }
}
