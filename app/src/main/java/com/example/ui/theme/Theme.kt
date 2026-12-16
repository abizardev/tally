package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TallyLightColorScheme = lightColorScheme(
    primary = TallySignalOrange,
    onPrimary = TallyInkOnDark,
    primaryContainer = TallySignalOrangeSoft,
    onPrimaryContainer = TallySignalOrange,
    secondary = TallyCardDark,
    onSecondary = TallyInkOnDark,
    secondaryContainer = TallyCardMuted,
    onSecondaryContainer = TallyInkPrimary,
    tertiary = TallyEmerald,
    onTertiary = TallyInkOnDark,
    background = TallyCanvasBg,
    onBackground = TallyInkPrimary,
    surface = TallyCardLight,
    onSurface = TallyInkPrimary,
    surfaceVariant = TallyCardSoft,
    onSurfaceVariant = TallyInkSecondary,
    outline = TallyBorderLight,
    error = TallyRose,
    onError = TallyInkOnDark
)

val TallyShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TallyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TallyLightColorScheme,
        typography = TallyTypography,
        shapes = TallyShapes,
        content = content
    )
}
