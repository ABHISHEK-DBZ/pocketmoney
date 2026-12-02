package com.pocketpilot.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class PocketPilotColors(
    val midnightBackground: Color,
    val deepSurface: Color,
    val elevatedSurface: Color,
    val cardBorder: Color,
    val emeraldAccent: Color,
    val emeraldContainer: Color,
    val incomeGreen: Color,
    val expenseCoral: Color,
    val warningAmber: Color,
    val infoBlue: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val isDark: Boolean,
)

private val DarkPocketColors = PocketPilotColors(
    midnightBackground = Color(0xFF070D19),
    deepSurface = Color(0xFF0F1A2E),
    elevatedSurface = Color(0xFF16243F),
    cardBorder = Color(0xFF233554),
    emeraldAccent = Color(0xFF10B981),
    emeraldContainer = Color(0xFF064E3B),
    incomeGreen = Color(0xFF34D399),
    expenseCoral = Color(0xFFFB7185),
    warningAmber = Color(0xFFFBBF24),
    infoBlue = Color(0xFF38BDF8),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    isDark = true,
)

private val LightPocketColors = PocketPilotColors(
    midnightBackground = Color(0xFFF4F7FB),
    deepSurface = Color(0xFFFFFFFF),
    elevatedSurface = Color(0xFFEBF0F7),
    cardBorder = Color(0xFFD8E1EE),
    emeraldAccent = Color(0xFF059669),
    emeraldContainer = Color(0xFFD1FAE5),
    incomeGreen = Color(0xFF059669),
    expenseCoral = Color(0xFFE11D48),
    warningAmber = Color(0xFFD97706),
    infoBlue = Color(0xFF0284C7),
    textPrimary = Color(0xFF0B1528),
    textSecondary = Color(0xFF334155),
    textMuted = Color(0xFF64748B),
    isDark = false,
)

@Immutable
data class PocketPilotSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
)

val LocalPocketColors = staticCompositionLocalOf { DarkPocketColors }
val LocalPocketSpacing = staticCompositionLocalOf { PocketPilotSpacing() }

object PocketPilotThemeTokens {
    val colors: PocketPilotColors
        @Composable get() = LocalPocketColors.current

    val spacing: PocketPilotSpacing
        @Composable get() = LocalPocketSpacing.current
}

private val DarkMaterialScheme = darkColorScheme(
    primary = DarkPocketColors.emeraldAccent,
    onPrimary = Color(0xFF032219),
    primaryContainer = DarkPocketColors.emeraldContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF062033),
    background = DarkPocketColors.midnightBackground,
    onBackground = DarkPocketColors.textPrimary,
    surface = DarkPocketColors.deepSurface,
    onSurface = DarkPocketColors.textPrimary,
    surfaceVariant = DarkPocketColors.elevatedSurface,
    onSurfaceVariant = DarkPocketColors.textSecondary,
    outline = DarkPocketColors.cardBorder,
    error = DarkPocketColors.expenseCoral,
    onError = Color(0xFF2B0610),
)

private val LightMaterialScheme = lightColorScheme(
    primary = LightPocketColors.emeraldAccent,
    onPrimary = Color.White,
    primaryContainer = LightPocketColors.emeraldContainer,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    background = LightPocketColors.midnightBackground,
    onBackground = LightPocketColors.textPrimary,
    surface = LightPocketColors.deepSurface,
    onSurface = LightPocketColors.textPrimary,
    surfaceVariant = LightPocketColors.elevatedSurface,
    onSurfaceVariant = LightPocketColors.textSecondary,
    outline = LightPocketColors.cardBorder,
    error = LightPocketColors.expenseCoral,
    onError = Color.White,
)

private val PocketTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

private val PocketShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun PocketPilotTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val pocketColors = if (darkTheme) DarkPocketColors else LightPocketColors
    val materialScheme = if (darkTheme) DarkMaterialScheme else LightMaterialScheme

    CompositionLocalProvider(
        LocalPocketColors provides pocketColors,
        LocalPocketSpacing provides PocketPilotSpacing(),
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = PocketTypography,
            shapes = PocketShapes,
            content = content,
        )
    }
}
