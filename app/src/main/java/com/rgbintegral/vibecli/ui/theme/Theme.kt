package com.rgbintegral.vibecli.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RgbVibeCliColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = PrimaryAccent,
    onSecondary = OnPrimary,
    secondaryContainer = PrimaryContainer,
    onSecondaryContainer = OnPrimaryContainer,
    tertiary = StatusNetwork,
    onTertiary = OnPrimary,
    tertiaryContainer = StatusNetworkContainer,
    onTertiaryContainer = OnStatusNetworkContainer,
    background = Surface,
    onBackground = OnSurface,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = OnSurfaceVariant,
    surfaceContainerLowest = Surface,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHighest,
    outline = Outline,
    outlineVariant = OutlineVariant,
    error = StatusDanger,
    onError = OnPrimary,
    errorContainer = StatusDangerContainer,
    onErrorContainer = OnStatusDangerContainer
)

/**
 * Radios del sistema de diseño: sm 6dp, por defecto 8dp, md 12dp, lg 16dp.
 * El radio `full` (9999px) no es un slot de [Shapes] y se aplica por componente
 * con `RoundedCornerShape(percent = 50)` donde el diseño lo pide (píldoras).
 */
private val RgbVibeCliShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

/**
 * Tema oscuro único de RGB VIBE CLI (no hay esquema claro).
 */
@Composable
fun RgbVibeCliTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RgbVibeCliColorScheme,
        typography = RgbVibeCliTypography,
        shapes = RgbVibeCliShapes,
        content = content
    )
}
