package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun buildDarkColorScheme(
    palette: ThemePalette,
    fontColor: FontColorOption
): ColorScheme = darkColorScheme(
    primary = palette.primaryDark,
    onPrimary = Color(0xFF2B1104),
    primaryContainer = palette.primaryDark.copy(alpha = 0.22f),
    onPrimaryContainer = Color(0xFFFFE5D6),
    secondary = palette.secondaryDark,
    onSecondary = Color(0xFF062614),
    secondaryContainer = palette.secondaryDark.copy(alpha = 0.22f),
    onSecondaryContainer = Color(0xFFD5F5E3),
    tertiary = palette.tertiaryDark,
    onTertiary = Color(0xFF2E1E00),
    tertiaryContainer = palette.tertiaryDark.copy(alpha = 0.22f),
    onTertiaryContainer = Color(0xFFFDE9B2),
    error = Color(0xFFF07167),
    onError = Color(0xFF3B0905),
    errorContainer = ChiliContainerDark,
    onErrorContainer = Color(0xFFFEC8C2),
    background = ObsidianBg,
    onBackground = fontColor.onSurfaceDark,
    surface = SlateSurface,
    onSurface = fontColor.onSurfaceDark,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = fontColor.onSurfaceVariantDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceElevated,
    surfaceContainerHigh = SlateSurfaceHighest,
    surfaceContainerHighest = Color(0xFF433328),
    outline = SlateOutline,
    outlineVariant = SlateOutlineVariant
)

private fun buildLightColorScheme(
    palette: ThemePalette,
    fontColor: FontColorOption
): ColorScheme = lightColorScheme(
    primary = palette.primaryLight,
    onPrimary = Color.White,
    primaryContainer = palette.primaryLight.copy(alpha = 0.14f),
    onPrimaryContainer = palette.primaryLight,
    secondary = palette.secondaryLight,
    onSecondary = Color.White,
    secondaryContainer = palette.secondaryLight.copy(alpha = 0.14f),
    onSecondaryContainer = palette.secondaryLight,
    tertiary = palette.tertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = palette.tertiaryLight.copy(alpha = 0.16f),
    onTertiaryContainer = palette.tertiaryLight,
    error = ChiliCrimson,
    onError = Color.White,
    errorContainer = ChiliContainerLight,
    onErrorContainer = Color(0xFF6E170F),
    background = LimestoneBg,
    onBackground = fontColor.onSurfaceLight,
    surface = PorcelainSurface,
    onSurface = fontColor.onSurfaceLight,
    surfaceVariant = PorcelainSurfaceVariant,
    onSurfaceVariant = fontColor.onSurfaceVariantLight,
    surfaceContainerLowest = PorcelainSurface,
    surfaceContainerLow = Color(0xFFFFF7EC),
    surfaceContainer = PorcelainSurfaceVariant,
    surfaceContainerHigh = Color(0xFFEDE0CE),
    surfaceContainerHighest = Color(0xFFE4D3BC),
    outline = StoneOutline,
    outlineVariant = Color(0xFFEDE0CE)
)

val KitchenShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KitchenOSTheme(
    settings: AppearanceSettings = AppearanceSettings(),
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = darkTheme ?: when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = remember(useDark, settings.palette, settings.fontColor) {
        if (useDark) {
            buildDarkColorScheme(settings.palette, settings.fontColor)
        } else {
            buildLightColorScheme(settings.palette, settings.fontColor)
        }
    }

    val typography = remember(settings.fontOption, settings.fontScale) {
        createKitchenTypography(settings.fontOption, settings.fontScale)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = KitchenShapes,
        content = content
    )
}
