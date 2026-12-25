package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CreateEditDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color(0xFFF4F6FA),
    primaryContainer = Color(0xFF182942),
    onPrimaryContainer = Color(0xFFD0E2FC),
    secondary = CyanLaser,
    onSecondary = OnAccentInk,
    secondaryContainer = Color(0xFF142D34),
    onSecondaryContainer = CyanAccentText,
    tertiary = VioletEffect,
    onTertiary = Color(0xFFF4F6FA),
    tertiaryContainer = Color(0xFF251F3D),
    onTertiaryContainer = Color(0xFFDFD7FA),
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
    surfaceContainerHighest = Color(0xFF2B303D),
    outline = StudioBorder,
    outlineVariant = Color(0xFF20242E),
    error = RoseTrim,
    onError = Color(0xFFF8F9FB)
)

@Composable
fun RaistarTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CreateEditDarkColorScheme,
        typography = RaistarTypography,
        content = content
    )
}
