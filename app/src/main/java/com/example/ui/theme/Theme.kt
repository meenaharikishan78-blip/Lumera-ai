package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class LumeraExtras(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassBorder: Color,
    val subtleBorder: Color,
    val glowBlue: Color,
    val glowViolet: Color,
    val glowGold: Color,
    val success: Color,
    val userBubble: Color,
    val codeBackground: Color,
    val codeHeader: Color,
    val mutedText: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
)

private val DarkExtras = LumeraExtras(
    isDark = true,
    glassSurface = Color(0xCC111827),
    glassBorder = Color(0xFF283552),
    subtleBorder = Color(0xFF1A2338),
    glowBlue = CosmicBlue,
    glowViolet = CosmicViolet,
    glowGold = CosmicGold,
    success = CosmicEmerald,
    userBubble = Color(0xFF1A2744),
    codeBackground = Color(0xFF090D16),
    codeHeader = Color(0xFF141B2D),
    mutedText = TextTertiaryDark,
    shimmerBase = Color(0xFF131A2A),
    shimmerHighlight = Color(0xFF24304D),
)

private val LightExtras = LumeraExtras(
    isDark = false,
    glassSurface = Color(0xE6FFFFFF),
    glassBorder = Color(0xFFD0D9EB),
    subtleBorder = Color(0xFFE6ECF6),
    glowBlue = CosmicBlueLight,
    glowViolet = CosmicVioletLight,
    glowGold = CosmicGoldLight,
    success = CosmicEmeraldLight,
    userBubble = Color(0xFFE6EEFF),
    codeBackground = Color(0xFF0F172A),
    codeHeader = Color(0xFF1E293B),
    mutedText = TextTertiaryLight,
    shimmerBase = Color(0xFFE5EAF4),
    shimmerHighlight = Color(0xFFF3F6FC),
)

val LocalLumeraExtras = staticCompositionLocalOf { DarkExtras }

private val DarkColorScheme = darkColorScheme(
    primary = CosmicBlue,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF182C54),
    onPrimaryContainer = Color(0xFFDAE6FF),
    secondary = CosmicViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2B1C54),
    onSecondaryContainer = Color(0xFFE9DDFF),
    tertiary = CosmicGold,
    onTertiary = Color(0xFF1C1400),
    tertiaryContainer = Color(0xFF3A2B0A),
    onTertiaryContainer = Color(0xFFFFE7AD),
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF222D45),
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderSubtle,
    error = CosmicRose,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF3D111C),
    onErrorContainer = Color(0xFFFFD6DF),
)

private val LightColorScheme = lightColorScheme(
    primary = CosmicBlueLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF102A6B),
    secondary = CosmicVioletLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF321378),
    tertiary = CosmicGoldLight,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF5A2A00),
    background = DaylightVoid,
    onBackground = TextPrimaryLight,
    surface = DaylightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = DaylightSurfaceElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = DaylightSurfaceElevated,
    surfaceContainerHigh = DaylightSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD8E0F0),
    outline = DaylightBorder,
    outlineVariant = DaylightBorderSubtle,
    error = CosmicRoseLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF7A0D25),
)

private val LumeraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LumeraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extras = if (darkTheme) DarkExtras else LightExtras

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalLumeraExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LumeraTypography,
            shapes = LumeraShapes,
            content = content,
        )
    }
}

object LumeraDesign {
    val extras: LumeraExtras
        @Composable get() = LocalLumeraExtras.current
}
