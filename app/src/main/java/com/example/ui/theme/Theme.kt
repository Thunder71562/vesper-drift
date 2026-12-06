package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VesperColorScheme =
  darkColorScheme(
    primary = LuminousCyan,
    onPrimary = MidnightAbyss,
    primaryContainer = DeepIndigoSurface,
    onPrimaryContainer = AstralIvory,
    secondary = SolarGold,
    onSecondary = MidnightAbyss,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = SolarGold,
    tertiary = EmberCoral,
    onTertiary = AstralIvory,
    background = MidnightAbyss,
    onBackground = AstralIvory,
    surface = DeepIndigoSurface,
    onSurface = AstralIvory,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = MistLavender,
    outline = SubtleOutline,
  )

@Composable
fun VesperDriftTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = VesperColorScheme, typography = Typography, content = content)
}
