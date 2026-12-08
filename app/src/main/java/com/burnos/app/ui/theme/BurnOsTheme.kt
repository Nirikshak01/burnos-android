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
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 26.sp,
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
        fontSize = 14.5.sp,
        lineHeight = 21.sp,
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
        letterSpacing = 0.7.sp,
    ),
)

object BurnOsLayout {
    val PageHorizontalPadding: Dp = 16.dp
    val MaxReadableWidth: Dp = 640.dp
    val SectionSpacing: Dp = 16.dp
    val CardPadding: Dp = 16.dp
    val InnerSpacing: Dp = 10.dp
    val CardRadius: Dp = 18.dp
    val InnerRadius: Dp = 12.dp
    val PillRadius: Dp = 999.dp
}

@Immutable
data class BurnOsPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassHighlight: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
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
    background = Color(0xFFF6F6F8),
    surface = Color(0xEBFFFFFF),
    surfaceVariant = Color(0xCCECEEF2),
    glassSurface = Color(0xDBFFFFFF),
    glassSurfaceElevated = Color(0xF0FFFFFF),
    glassHighlight = Color(0xB3FFFFFF),
    shimmerBase = Color(0xFFE6E7EB),
    shimmerHighlight = Color(0xFFF4F5F7),
    ink = Color(0xFF111113),
    mutedInk = Color(0xFF63636B),
    border = Color(0xFFE1E2E7),
    borderWidth = 1.dp,
    primaryAction = Color(0xFF111113),
    onPrimaryAction = Color(0xFFFFFFFF),
    softShadowColor = Color(0x16000000),
    success = Color(0xFF16794B),
    warning = Color(0xFFB45309),
    error = Color(0xFFC62828),
    codeBackground = Color(0xFF141418),
    codeInk = Color(0xFFF4F4F5),
)

val DarkBurnOsPalette = BurnOsPalette(
    isDark = true,
    background = Color(0xFF0B0B0E),
    surface = Color(0xD916161B),
    surfaceVariant = Color(0xD9212128),
    glassSurface = Color(0xCC17171C),
    glassSurfaceElevated = Color(0xE61E1E24),
    glassHighlight = Color(0x1CFFFFFF),
    shimmerBase = Color(0xFF1E1E24),
    shimmerHighlight = Color(0xFF2B2B34),
    ink = Color(0xFFF4F4F6),
    mutedInk = Color(0xFF9A9AA5),
    border = Color(0xFF2A2A33),
    borderWidth = 1.dp,
    primaryAction = Color(0xFFF4F4F6),
    onPrimaryAction = Color(0xFF111113),
    softShadowColor = Color(0x40000000),
    success = Color(0xFF34C759),
    warning = Color(0xFFFF9F0A),
    error = Color(0xFFFF453A),
    codeBackground = Color(0xFF08080A),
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
