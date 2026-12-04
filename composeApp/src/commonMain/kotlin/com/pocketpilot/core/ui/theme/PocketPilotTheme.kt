package com.pocketpilot.core.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System"),
}

/**
 * Modern Fintech color tokens for PocketPilot AI:
 * - Dark: Midnight Emerald & Obsidian Charcoal with crisp emerald-mint accents.
 * - Light: Pure Snow White & Crisp Mint-Slate with rich forest-emerald accents.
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
    val secondaryGreen: Color,
    val emeraldContainer: Color,
    val mutedSage: Color,
    val subtleHighlight: Color,
    val incomeGreen: Color,
    val expenseCoral: Color,
    val warningAmber: Color,
    val errorRed: Color,
    val infoBlue: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val isDark: Boolean,
)

private val LightPocketColors = PocketPilotColors(
    midnightBackground = Color(0xFFF5F3EB),
    deepSurface = Color(0xFFFFFFFF),
    elevatedSurface = Color(0xFFE4E9DF),
    secondarySurface = Color(0xFFD9E0D3),
    cardBorder = Color(0xFFE7E6DE),
    emeraldAccent = Color(0xFF183B2D),
    darkBrand = Color(0xFF10271F),
    secondaryGreen = Color(0xFF285945),
    emeraldContainer = Color(0xFFE4E9DF),
    mutedSage = Color(0xFFE4E9DF),
    subtleHighlight = Color(0xFFB5C982),
    incomeGreen = Color(0xFF186A42),
    expenseCoral = Color(0xFFC94A4A),
    warningAmber = Color(0xFFC68216),
    errorRed = Color(0xFFB83232),
    infoBlue = Color(0xFF2A629A),
    textPrimary = Color(0xFF202820),
    textSecondary = Color(0xFF4D544D),
    textMuted = Color(0xFF747B73),
    isDark = false,
)

private val WebLightPocketColors = PocketPilotColors(
    midnightBackground = Color(0xFFF7F8FC),
    deepSurface = Color(0xFFFFFFFF),
    elevatedSurface = Color(0xFFF1F2F9),
    secondarySurface = Color(0xFFE9ECF5),
    cardBorder = Color(0xFFE5E7F0),
    emeraldAccent = Color(0xFF5B46F6),
    darkBrand = Color(0xFF1E1B4B),
    secondaryGreen = Color(0xFF16A34A),
    emeraldContainer = Color(0xFFEFEDFF),
    mutedSage = Color(0xFFF0FDF4),
    subtleHighlight = Color(0xFFC7E84B),
    incomeGreen = Color(0xFF16A34A),
    expenseCoral = Color(0xFFE04F54),
    warningAmber = Color(0xFFD98A1A),
    errorRed = Color(0xFFC93636),
    infoBlue = Color(0xFF3B82F6),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF6B7280),
    isDark = false,
)

private val DarkPocketColors = PocketPilotColors(
    midnightBackground = Color(0xFF0B1511),
    deepSurface = Color(0xFF10271F),
    elevatedSurface = Color(0xFF183B2D),
    secondarySurface = Color(0xFF214A39),
    cardBorder = Color(0xFF274A3B),
    emeraldAccent = Color(0xFFB5C982),
    darkBrand = Color(0xFF10271F),
    secondaryGreen = Color(0xFF8FB36B),
    emeraldContainer = Color(0xFF183B2D),
    mutedSage = Color(0xFF1C3B2E),
    subtleHighlight = Color(0xFFB5C982),
    incomeGreen = Color(0xFF7ED49E),
    expenseCoral = Color(0xFFE97A7A),
    warningAmber = Color(0xFFE8B454),
    errorRed = Color(0xFFE86868),
    infoBlue = Color(0xFF5EA8FF),
    textPrimary = Color(0xFFF5FAF7),
    textSecondary = Color(0xFFAFC2B7),
    textMuted = Color(0xFF6E8478),
    isDark = true,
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
    val featureCard: Dp = 20.dp,
)

@Immutable
data class PocketPilotNumericTypography(
    val display: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
    ),
    val title: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
    ),
    val body: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum",
    ),
    val label: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontFeatureSettings = "tnum",
    ),
)

@Immutable
data class PocketPilotMotionTokens(
    val reducedMotion: Boolean = false,
) {
    val buttonPressMs: Int get() = if (reducedMotion) 0 else 120
    val stateTransitionMs: Int get() = if (reducedMotion) 0 else 180
    val screenTransitionMs: Int get() = if (reducedMotion) 0 else 220
    val chartIntroMs: Int get() = if (reducedMotion) 0 else 300
    val progressMs: Int get() = if (reducedMotion) 0 else 340
    val themeTransitionMs: Int get() = if (reducedMotion) 0 else 360
}

val LocalPocketColors = compositionLocalOf { DarkPocketColors }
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

private val PocketTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.7).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.45).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.25).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 21.sp,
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
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun PocketPilotTheme(
    darkTheme: Boolean = true,
    reducedMotion: Boolean = false,
    useWebSaaSPalette: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = when {
        darkTheme -> DarkPocketColors
        useWebSaaSPalette -> WebLightPocketColors
        else -> LightPocketColors
    }

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.emeraldAccent,
            onPrimary = Color(0xFF062114),
            primaryContainer = palette.emeraldContainer,
            onPrimaryContainer = Color(0xFFE4F6EC),
            secondary = palette.secondaryGreen,
            onSecondary = Color(0xFF061B12),
            secondaryContainer = palette.emeraldContainer,
            onSecondaryContainer = palette.emeraldAccent,
            background = palette.midnightBackground,
            onBackground = palette.textPrimary,
            surface = palette.deepSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.elevatedSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.cardBorder,
            error = palette.errorRed,
            onError = Color(0xFF2B0610),
        )
    } else {
        lightColorScheme(
            primary = palette.emeraldAccent,
            onPrimary = Color.White,
            primaryContainer = palette.emeraldContainer,
            onPrimaryContainer = palette.darkBrand,
            secondary = palette.secondaryGreen,
            onSecondary = Color.White,
            secondaryContainer = palette.emeraldContainer,
            onSecondaryContainer = palette.emeraldAccent,
            background = palette.midnightBackground,
            onBackground = palette.textPrimary,
            surface = palette.deepSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.elevatedSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.cardBorder,
            error = palette.errorRed,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(
        LocalPocketColors provides palette,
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
