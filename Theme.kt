package com.vidsave.downloader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vidsave.downloader.domain.AppThemeMode

data class GlassPalette(
    val isDark: Boolean,
    val canvasBackground: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbHighlight: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorderStart: Color,
    val glassBorderEnd: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentOn: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val divider: Color
)

private val DarkGlassPalette = GlassPalette(
    isDark = true,
    canvasBackground = Color(0xFF0D0E11),      // Matte obsidian from reference images
    orbPrimary = Color(0x408896AB),            // Frosted chrome-silver glow
    orbSecondary = Color(0x33475166),          // Deep slate-metallic orb
    orbHighlight = Color(0x2EDCE5F5),          // Luminous metallic sheen
    glassSurface = Color(0xBD181A20),          // Translucent dark frosted glass
    glassSurfaceElevated = Color(0xD920232B),  // Elevated frosted card
    glassBorderStart = Color(0x40FFFFFF),      // Crisp top-left glass edge
    glassBorderEnd = Color(0x0DFFFFFF),        // Soft bottom-right fade
    textPrimary = Color(0xFFF2F4F8),           // Clean white typography
    textSecondary = Color(0xFFA0A7B5),         // Cool muted gray
    textMuted = Color(0xFF6B7280),
    accent = Color(0xFFE6ECF5),                // Minimalist chrome-white primary action
    accentOn = Color(0xFF0D0E11),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFF87171),
    divider = Color(0x1FFFFFFF)
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    canvasBackground = Color(0xFFF1F3F7),      // Frosted alabaster canvas
    orbPrimary = Color(0x45B4C0D4),            // Soft silver-pearl glow
    orbSecondary = Color(0x38CBD5E1),          // Subtle cool mist orb
    orbHighlight = Color(0x55FFFFFF),          // Pure white highlight
    glassSurface = Color(0xCCFFFFFF),          // Translucent frosted white glass
    glassSurfaceElevated = Color(0xE8FFFFFF),
    glassBorderStart = Color(0x80FFFFFF),
    glassBorderEnd = Color(0x1F0F172A),
    textPrimary = Color(0xFF111318),
    textSecondary = Color(0xFF525A6B),
    textMuted = Color(0xFF7B8496),
    accent = Color(0xFF161922),                // Crisp obsidian primary action
    accentOn = Color(0xFFF8FAFC),
    success = Color(0xFF16A34A),
    warning = Color(0xFFD97706),
    error = Color(0xFFDC2626),
    divider = Color(0x1A0F172A)
)

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

private val VidSaveTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun VidSaveTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val palette = if (isDark) DarkGlassPalette else LightGlassPalette
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentOn,
            background = palette.canvasBackground,
            onBackground = palette.textPrimary,
            surface = palette.glassSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.glassSurfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            error = palette.error
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentOn,
            background = palette.canvasBackground,
            onBackground = palette.textPrimary,
            surface = palette.glassSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.glassSurfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            error = palette.error
        )
    }

    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VidSaveTypography,
            content = content
        )
    }
}
