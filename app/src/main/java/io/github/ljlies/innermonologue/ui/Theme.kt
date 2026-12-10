// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// The family's soft palette (TrasportaMi, CheckLater) with a calm teal as the main colour.
private val Light = lightColorScheme(
    primary = Color(0xFF2E6A6E), onPrimary = Color.White,
    primaryContainer = Color(0xFFBCEBEE), onPrimaryContainer = Color(0xFF002022),
    secondary = Color(0xFF6B5C7E), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0DBFF), onSecondaryContainer = Color(0xFF251431),
    tertiary = Color(0xFF8A5A2B), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDCBE), onTertiaryContainer = Color(0xFF2E1500),
    background = Color(0xFFF7FAFA), onBackground = Color(0xFF1A1C1C),
    surface = Color(0xFFF7FAFA), onSurface = Color(0xFF1A1C1C),
    surfaceVariant = Color(0xFFDCE5E5), onSurfaceVariant = Color(0xFF424848),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF1F6F6),
    surfaceContainer = Color(0xFFEBF1F1), surfaceContainerHigh = Color(0xFFE5ECEC),
    surfaceContainerHighest = Color(0xFFDFE7E7),
    outline = Color(0xFF727878), outlineVariant = Color(0xFFC2C8C8),
    error = Color(0xFFB3261E), errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9FD0D3), onPrimary = Color(0xFF003739),
    primaryContainer = Color(0xFF144F53), onPrimaryContainer = Color(0xFFBCEBEE),
    secondary = Color(0xFFD6BFE9), onSecondary = Color(0xFF3B2A4D),
    secondaryContainer = Color(0xFF524264), onSecondaryContainer = Color(0xFFF0DBFF),
    tertiary = Color(0xFFFFB878), onTertiary = Color(0xFF4C2700),
    tertiaryContainer = Color(0xFF6C4316), onTertiaryContainer = Color(0xFFFFDCBE),
    background = Color(0xFF101414), onBackground = Color(0xFFE0E3E3),
    surface = Color(0xFF101414), onSurface = Color(0xFFE0E3E3),
    surfaceVariant = Color(0xFF404848), onSurfaceVariant = Color(0xFFC0C8C8),
    surfaceContainerLowest = Color(0xFF0B0F0F), surfaceContainerLow = Color(0xFF181D1D),
    surfaceContainer = Color(0xFF1C2222), surfaceContainerHigh = Color(0xFF262C2C),
    surfaceContainerHighest = Color(0xFF313737),
    outline = Color(0xFF8A9292), outlineVariant = Color(0xFF404848),
    error = Color(0xFFF2B8B5), errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun InnerMonologueTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, shapes = AppShapes, content = content)
}
