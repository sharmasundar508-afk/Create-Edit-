package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CreateEditLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9F7FA),
    onPrimaryContainer = Color(0xFF004F59),
    secondary = CyanLaser,
    onSecondary = OnAccentInk,
    secondaryContainer = Color(0xFFE0F7FA),
    onSecondaryContainer = CyanAccentText,
    tertiary = VioletEffect,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    background = StudioObsidian,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioElevated,
    surfaceContainerHigh = StudioCard,
    surfaceContainerHighest = Color(0xFFDDE1E7),
    outline = StudioBorder,
    outlineVariant = Color(0xFFE8EBEF),
    error = RoseTrim,
    onError = Color(0xFFFFFFFF)
)

@Composable
fun RaistarTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CreateEditLightColorScheme,
        typography = RaistarTypography,
        content = content
    )
}
