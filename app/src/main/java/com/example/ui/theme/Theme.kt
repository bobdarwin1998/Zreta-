package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZretaDarkColorScheme = darkColorScheme(
    primary = PlasmaCyan,
    onPrimary = MarsVoid,
    primaryContainer = PlasmaCyanDark,
    onPrimaryContainer = TextOffWhite,
    secondary = MarsOchre,
    onSecondary = MarsVoid,
    secondaryContainer = MarsRust,
    onSecondaryContainer = TextOffWhite,
    tertiary = SanctuaryEmerald,
    onTertiary = MarsVoid,
    tertiaryContainer = SanctuaryEmeraldDark,
    onTertiaryContainer = TextOffWhite,
    background = MarsVoid,
    onBackground = TextOffWhite,
    surface = MarsNightSurface,
    onSurface = TextOffWhite,
    surfaceVariant = MarsPanelDark,
    onSurfaceVariant = MarsTextMuted,
    surfaceContainerHigh = MarsPanelElevated,
    outline = MarsBorderRust,
    error = CoreDangerRed,
    onError = TextOffWhite,
    errorContainer = CoreDangerDark,
    onErrorContainer = TextOffWhite
)

private val RetroShapes = Shapes(
    small = CutCornerShape(4.dp),
    medium = CutCornerShape(6.dp),
    large = CutCornerShape(10.dp),
    extraLarge = CutCornerShape(12.dp)
)

@Composable
fun ZretaMarsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ZretaDarkColorScheme,
        typography = ZretaTypography,
        shapes = RetroShapes,
        content = content
    )
}
