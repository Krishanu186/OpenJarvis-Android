package edu.stanford.openjarvis.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.data.model.FontSizeMode
import edu.stanford.openjarvis.android.data.model.ThemeMode

/**
 * Exact OpenJarvis design tokens mirrored from `frontend/src/index.css`.
 */
@Immutable
data class OpenJarvisColors(
    val isDark: Boolean,
    val bg: Color,
    val bgSecondary: Color,
    val bgTertiary: Color,
    val surface: Color,
    val sidebar: Color,
    val border: Color,
    val borderSubtle: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textInverse: Color,
    val accent: Color,
    val accentHover: Color,
    val accentSubtle: Color,
    val accentGlow: Color,
    val amber: Color,
    val amberSubtle: Color,
    val purple: Color,
    val purpleSubtle: Color,
    val success: Color,
    val successSubtle: Color,
    val warning: Color,
    val warningSubtle: Color,
    val error: Color,
    val errorSubtle: Color,
    val codeBg: Color,
    val inputBg: Color,
    val inputBorder: Color,
    val userBubble: Color,
    val userBubbleText: Color,
    val onAccent: Color,
    val disabledBg: Color,
    // Syntax highlight colors
    val synKeyword: Color,
    val synString: Color,
    val synComment: Color,
    val synNumber: Color,
    val synFunction: Color,
)

val LightOpenJarvisColors = OpenJarvisColors(
    isDark = false,
    bg = Color(0xFFF9F9F9),
    bgSecondary = Color(0xFFF4F4F5),
    bgTertiary = Color(0xFFE4E4E7),
    surface = Color(0xFFFFFFFF),
    sidebar = Color(0xF0FAFAFA),
    border = Color(0x14000000),
    borderSubtle = Color(0x0A000000),
    text = Color(0xFF09090B),
    textSecondary = Color(0xFF71717A),
    textTertiary = Color(0xFFA1A1AA),
    textInverse = Color(0xFFFAFAFA),
    accent = Color(0xFF0891B2),
    accentHover = Color(0xFF0E7490),
    accentSubtle = Color(0x140891B2),
    accentGlow = Color(0x400891B2),
    amber = Color(0xFFF59E0B),
    amberSubtle = Color(0x1AF59E0B),
    purple = Color(0xFF8B5CF6),
    purpleSubtle = Color(0x1A8B5CF6),
    success = Color(0xFF16A34A),
    successSubtle = Color(0x1A16A34A),
    warning = Color(0xFFCA8A04),
    warningSubtle = Color(0x1ACA8A04),
    error = Color(0xFFDC2626),
    errorSubtle = Color(0x14DC2626),
    codeBg = Color(0xFFF4F4F5),
    inputBg = Color(0xFFFFFFFF),
    inputBorder = Color(0xFFD4D4D8),
    userBubble = Color(0xFF0891B2),
    userBubbleText = Color(0xFFFFFFFF),
    onAccent = Color(0xFFFFFFFF),
    disabledBg = Color(0xFFE4E4E7),
    synKeyword = Color(0xFF7C3AED),
    synString = Color(0xFF059669),
    synComment = Color(0xFFA1A1AA),
    synNumber = Color(0xFFD97706),
    synFunction = Color(0xFF2563EB),
)

val DarkOpenJarvisColors = OpenJarvisColors(
    isDark = true,
    bg = Color(0xFF0A0A0B),
    bgSecondary = Color(0xFF121214),
    bgTertiary = Color(0xFF18181B),
    surface = Color(0xFF121214),
    sidebar = Color(0xEB0C0C0E),
    border = Color(0x17FFFFFF),
    borderSubtle = Color(0x0DFFFFFF),
    text = Color(0xFFEDEDEF),
    textSecondary = Color(0xFF8D8D93),
    textTertiary = Color(0xFF5C5C63),
    textInverse = Color(0xFF0A0A0B),
    accent = Color(0xFF22D3EE),
    accentHover = Color(0xFF67E8F9),
    accentSubtle = Color(0x1A22D3EE),
    accentGlow = Color(0x4D22D3EE),
    amber = Color(0xFFF5A524),
    amberSubtle = Color(0x1FF5A524),
    purple = Color(0xFFB794FF),
    purpleSubtle = Color(0x1FB794FF),
    success = Color(0xFF3DDC97),
    successSubtle = Color(0x1F3DDC97),
    warning = Color(0xFFF5A524),
    warningSubtle = Color(0x1FF5A524),
    error = Color(0xFFFF6B6B),
    errorSubtle = Color(0x1FFF6B6B),
    codeBg = Color(0xFF0C121A),
    inputBg = Color(0xFF0C121A),
    inputBorder = Color(0x2E4FD1FF),
    userBubble = Color(0x244FD1FF),
    userBubbleText = Color(0xFFE6F1FF),
    onAccent = Color(0xFF070B11),
    disabledBg = Color(0xFF121A24),
    synKeyword = Color(0xFFA78BFA),
    synString = Color(0xFF34D399),
    synComment = Color(0xFFA1A1AA),
    synNumber = Color(0xFFFBBF24),
    synFunction = Color(0xFF60A5FA),
)

val LocalOpenJarvisColors = staticCompositionLocalOf { DarkOpenJarvisColors }

object OpenJarvisTheme {
    val colors: OpenJarvisColors
        @Composable get() = LocalOpenJarvisColors.current
}

private fun buildTypography(scale: Float): Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = (28f * scale).sp,
        lineHeight = (34f * scale).sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = (20f * scale).sp,
        lineHeight = (26f * scale).sp,
        letterSpacing = (-0.25).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = (16f * scale).sp,
        lineHeight = (22f * scale).sp,
        letterSpacing = (-0.15).sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = (14f * scale).sp,
        lineHeight = (20f * scale).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = (15f * scale).sp,
        lineHeight = (23f * scale).sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * scale).sp,
        lineHeight = (21f * scale).sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scale).sp,
        lineHeight = (17f * scale).sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * scale).sp,
        lineHeight = (15f * scale).sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = (10f * scale).sp,
        lineHeight = (14f * scale).sp,
    ),
)

@Composable
fun OpenJarvisTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    fontSizeMode: FontSizeMode = FontSizeMode.DEFAULT,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val ojColors = if (isDark) DarkOpenJarvisColors else LightOpenJarvisColors
    val scale = when (fontSizeMode) {
        FontSizeMode.SMALL -> 0.9f
        FontSizeMode.DEFAULT -> 1.0f
        FontSizeMode.LARGE -> 1.12f
    }

    val materialScheme = if (isDark) {
        darkColorScheme(
            primary = ojColors.accent,
            onPrimary = ojColors.onAccent,
            secondary = ojColors.purple,
            onSecondary = ojColors.textInverse,
            background = ojColors.bg,
            onBackground = ojColors.text,
            surface = ojColors.surface,
            onSurface = ojColors.text,
            surfaceVariant = ojColors.bgSecondary,
            onSurfaceVariant = ojColors.textSecondary,
            outline = ojColors.border,
            error = ojColors.error,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = ojColors.accent,
            onPrimary = ojColors.onAccent,
            secondary = ojColors.purple,
            onSecondary = Color.White,
            background = ojColors.bg,
            onBackground = ojColors.text,
            surface = ojColors.surface,
            onSurface = ojColors.text,
            surfaceVariant = ojColors.bgSecondary,
            onSurfaceVariant = ojColors.textSecondary,
            outline = ojColors.border,
            error = ojColors.error,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(LocalOpenJarvisColors provides ojColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = buildTypography(scale),
            content = content,
        )
    }
}
