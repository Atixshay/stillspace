package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val key: String, val label: String) {
    LIGHT("light", "Warm Oat"),
    DARK("dark", "Night"),
    AUTO("auto", "Auto");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: LIGHT
    }
}

enum class AccentPalette(val label: String, val swatch: Color) {
    DEEP_SAGE("Deep Sage", LightPrimary),
    TERRACOTTA("Terracotta", AccentTerracotta),
    MIST_LAVENDER("Mist Lavender", AccentMistLavender),
    WARM_GOLD("Warm Gold", AccentWarmGold);

    companion object {
        fun fromLabel(label: String?): AccentPalette =
            entries.firstOrNull { it.label == label } ?: DEEP_SAGE
    }
}

@Immutable
data class StillspaceExtendedColors(
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val outlineVariant: Color,
    val isDark: Boolean
)

val LocalStillspaceColors = staticCompositionLocalOf {
    StillspaceExtendedColors(
        surfaceContainerLowest = LightSurfaceContainerLowest,
        surfaceContainerLow = LightSurfaceContainerLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceContainerHigh,
        outlineVariant = LightOutlineVariant,
        isDark = false
    )
}

val StillspaceShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StillspaceTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    accentPalette: AccentPalette = AccentPalette.DEEP_SAGE,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) {
        val primary = when (accentPalette) {
            AccentPalette.DEEP_SAGE -> DarkPrimary
            AccentPalette.TERRACOTTA -> Color(0xFFFFB4A1)
            AccentPalette.MIST_LAVENDER -> Color(0xFFD0C3FF)
            AccentPalette.WARM_GOLD -> Color(0xFFF3C669)
        }
        val onPrimary = when (accentPalette) {
            AccentPalette.DEEP_SAGE -> DarkOnPrimary
            AccentPalette.TERRACOTTA -> Color(0xFF5D1805)
            AccentPalette.MIST_LAVENDER -> Color(0xFF33265A)
            AccentPalette.WARM_GOLD -> Color(0xFF422C00)
        }
        val primaryContainer = when (accentPalette) {
            AccentPalette.DEEP_SAGE -> DarkPrimaryContainer
            AccentPalette.TERRACOTTA -> Color(0xFF7F301B)
            AccentPalette.MIST_LAVENDER -> Color(0xFF52447C)
            AccentPalette.WARM_GOLD -> Color(0xFF6B4C00)
        }
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = DarkOnPrimaryContainer,
            secondary = DarkSecondary,
            onSecondary = DarkOnSecondary,
            secondaryContainer = DarkSecondaryContainer,
            onSecondaryContainer = DarkOnSecondaryContainer,
            tertiary = DarkTertiary,
            onTertiary = DarkOnTertiary,
            tertiaryContainer = DarkTertiaryContainer,
            onTertiaryContainer = DarkOnTertiaryContainer,
            error = DarkError,
            onError = DarkOnError,
            errorContainer = DarkErrorContainer,
            onErrorContainer = DarkOnErrorContainer,
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = DarkOutline,
            outlineVariant = DarkOutlineVariant
        )
    } else {
        val primary = when (accentPalette) {
            AccentPalette.DEEP_SAGE -> LightPrimary
            AccentPalette.TERRACOTTA -> Color(0xFFB35339)
            AccentPalette.MIST_LAVENDER -> Color(0xFF645491)
            AccentPalette.WARM_GOLD -> Color(0xFF96680B)
        }
        val primaryContainer = when (accentPalette) {
            AccentPalette.DEEP_SAGE -> LightPrimaryContainer
            AccentPalette.TERRACOTTA -> Color(0xFF9A442D)
            AccentPalette.MIST_LAVENDER -> Color(0xFF7A6AA8)
            AccentPalette.WARM_GOLD -> Color(0xFFB58017)
        }
        lightColorScheme(
            primary = primary,
            onPrimary = LightOnPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = LightOnPrimaryContainer,
            secondary = LightSecondary,
            onSecondary = LightOnSecondary,
            secondaryContainer = LightSecondaryContainer,
            onSecondaryContainer = LightOnSecondaryContainer,
            tertiary = LightTertiary,
            onTertiary = LightOnTertiary,
            tertiaryContainer = LightTertiaryContainer,
            onTertiaryContainer = LightOnTertiaryContainer,
            error = LightError,
            onError = LightOnError,
            errorContainer = LightErrorContainer,
            onErrorContainer = LightOnErrorContainer,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOutline,
            outlineVariant = LightOutlineVariant
        )
    }

    val extended = if (isDark) {
        StillspaceExtendedColors(
            surfaceContainerLowest = DarkSurfaceContainerLowest,
            surfaceContainerLow = DarkSurfaceContainerLow,
            surfaceContainer = DarkSurfaceContainer,
            surfaceContainerHigh = DarkSurfaceContainerHigh,
            outlineVariant = DarkOutlineVariant,
            isDark = true
        )
    } else {
        StillspaceExtendedColors(
            surfaceContainerLowest = LightSurfaceContainerLowest,
            surfaceContainerLow = LightSurfaceContainerLow,
            surfaceContainer = LightSurfaceContainer,
            surfaceContainerHigh = LightSurfaceContainerHigh,
            outlineVariant = LightOutlineVariant,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalStillspaceColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StillspaceTypography,
            shapes = StillspaceShapes,
            content = content
        )
    }
}
