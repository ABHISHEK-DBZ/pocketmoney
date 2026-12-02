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

/**
 * Quiet Confidence color tokens across Dark and Light themes.
 * Backward-compatible token aliases are preserved for existing callers.
 */
@Immutable
data class PocketPilotColors(
    val midnightBackground: Color,
    val deepSurface: Color,
    val elevatedSurface: Color,
    val secondarySurface: Color,
    val cardBorder: Color,
    val emeraldAccent: Color,
    val darkBrand: Color,
    val emeraldContainer: Color,
    val subtleHighlight: Color,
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
    midnightBackground = Color(0xFF0C1410),
    deepSurface = Color(0xFF121C17),
    elevatedSurface = Color(0xFF19251F),
    secondarySurface = Color(0xFF202F27),
    cardBorder = Color(0xFF2B3B32),
    emeraldAccent = Color(0xFF58D39B),
    darkBrand = Color(0xFF176B4A),
    emeraldContainer = Color(0xFF173F2F),
    subtleHighlight = Color(0xFFD5EC91),
    incomeGreen = Color(0xFF58D39B),
    expenseCoral = Color(0xFFD65F62),
    warningAmber = Color(0xFFC98A35),
    infoBlue = Color(0xFF5483B9),
    textPrimary = Color(0xFFF1F5F1),
    textSecondary = Color(0xFFB1BDB4),
    textMuted = Color(0xFF839187),
    isDark = true,
)

private val LightPocketColors = PocketPilotColors(
    midnightBackground = Color(0xFFF5F7F4),
    deepSurface = Color(0xFFFFFFFF),
    elevatedSurface = Color(0xFFEEF2EE),
    secondarySurface = Color(0xFFEEF2EE),
    cardBorder = Color(0xFFDDE5DE),
    emeraldAccent = Color(0xFF176B4A),
    darkBrand = Color(0xFF104B36),
    emeraldContainer = Color(0xFFDCEFE4),
    subtleHighlight = Color(0xFFD5EC91),
    incomeGreen = Color(0xFF16875C),
    expenseCoral = Color(0xFFD65F62),
    warningAmber = Color(0xFFC98A35),
    infoBlue = Color(0xFF5483B9),
    textPrimary = Color(0xFF17241D),
    textSecondary = Color(0xFF65746B),
    textMuted = Color(0xFF849189),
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

@Immutable
data class PocketPilotRadii(
    val smallControl: Dp = 8.dp,
    val input: Dp = 12.dp,
    val card: Dp = 16.dp,
    val featureCard: Dp = 22.dp,
)

@Immutable
data class PocketPilotNumericTypography(
    val display: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    val title: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = "tnum",
    ),
    val body: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    val label: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
)

@Immutable
data class PocketPilotMotionTokens(
    val reducedMotion: Boolean = false,
) {
    val buttonPressMs: Int get() = if (reducedMotion) 0 else 130
    val stateTransitionMs: Int get() = if (reducedMotion) 0 else 170
    val screenTransitionMs: Int get() = if (reducedMotion) 0 else 220
    val chartIntroMs: Int get() = if (reducedMotion) 0 else 270
    val progressMs: Int get() = if (reducedMotion) 0 else 320
}

val LocalPocketColors = staticCompositionLocalOf { DarkPocketColors }
val LocalPocketSpacing = staticCompositionLocalOf { PocketPilotSpacing() }
val LocalPocketRadii = staticCompositionLocalOf { PocketPilotRadii() }
val LocalPocketNumericTypography = staticCompositionLocalOf { PocketPilotNumericTypography() }
val LocalPocketMotion = staticCompositionLocalOf { PocketPilotMotionTokens() }

object PocketPilotThemeTokens {
    val colors: PocketPilotColors
        @Composable get() = LocalPocketColors.current

    val spacing: PocketPilotSpacing
        @Composable get() = LocalPocketSpacing.current

    val radii: PocketPilotRadii
        @Composable get() = LocalPocketRadii.current

    val numeric: PocketPilotNumericTypography
        @Composable get() = LocalPocketNumericTypography.current

    val motion: PocketPilotMotionTokens
        @Composable get() = LocalPocketMotion.current
}

private val DarkMaterialScheme = darkColorScheme(
    primary = DarkPocketColors.emeraldAccent,
    onPrimary = Color(0xFF062519),
    primaryContainer = DarkPocketColors.emeraldContainer,
    onPrimaryContainer = Color(0xFFDCEFE4),
    secondary = DarkPocketColors.infoBlue,
    onSecondary = Color(0xFF0B1C30),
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
    onPrimaryContainer = LightPocketColors.darkBrand,
    secondary = LightPocketColors.infoBlue,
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
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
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
        lineHeight = 19.sp,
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
        lineHeight = 15.sp,
    ),
)

private val PocketShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun PocketPilotTheme(
    darkTheme: Boolean = false,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val pocketColors = if (darkTheme) DarkPocketColors else LightPocketColors
    val materialScheme = if (darkTheme) DarkMaterialScheme else LightMaterialScheme

    CompositionLocalProvider(
        LocalPocketColors provides pocketColors,
        LocalPocketSpacing provides PocketPilotSpacing(),
        LocalPocketRadii provides PocketPilotRadii(),
        LocalPocketNumericTypography provides PocketPilotNumericTypography(),
        LocalPocketMotion provides PocketPilotMotionTokens(reducedMotion = reducedMotion),
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = PocketTypography,
            shapes = PocketShapes,
            content = content,
        )
    }
}
