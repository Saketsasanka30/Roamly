package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RoamlyDarkColorScheme = darkColorScheme(
    primary = RoamlyAlabaster,
    onPrimary = RoamlyInk,
    primaryContainer = RoamlyChampagne,
    onPrimaryContainer = RoamlyInk,
    secondary = RoamlyChampagne,
    onSecondary = RoamlyInk,
    secondaryContainer = RoamlyPill,
    onSecondaryContainer = RoamlyChampagne,
    tertiary = RoamlySlate,
    onTertiary = RoamlyAlabaster,
    background = RoamlyObsidian,
    onBackground = TextPrimaryDark,
    surface = RoamlyObsidian,
    onSurface = TextPrimaryDark,
    surfaceDim = RoamlyDeepBlack,
    surfaceBright = RoamlyPill,
    surfaceVariant = RoamlyPill,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = RoamlyDeepBlack,
    surfaceContainerLow = Color(0xFF181816),
    surfaceContainer = RoamlySurface,
    surfaceContainerHigh = RoamlyPill,
    surfaceContainerHighest = RoamlyPillMuted,
    outline = ColorTokens.OutlineDark,
    outlineVariant = ColorTokens.OutlineVariantDark,
    error = RoamlyCoral,
    onError = RoamlyInk
)

private val RoamlyLightColorScheme = lightColorScheme(
    primary = RoamlyInk,
    onPrimary = RoamlyLightSurface,
    primaryContainer = RoamlyChampagneMuted,
    onPrimaryContainer = RoamlyLightSurface,
    secondary = RoamlyChampagneMuted,
    onSecondary = RoamlyLightSurface,
    secondaryContainer = RoamlyLightSurfaceHigh,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = RoamlySlate,
    onTertiary = RoamlyLightSurface,
    background = RoamlyAlabaster,
    onBackground = TextPrimaryLight,
    surface = RoamlyAlabaster,
    onSurface = TextPrimaryLight,
    surfaceDim = Color(0xFFE5E2D9),
    surfaceBright = RoamlyLightSurface,
    surfaceVariant = RoamlyLightSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = RoamlyAlabaster,
    surfaceContainerLow = Color(0xFFF7F5F0),
    surfaceContainer = RoamlyLightSurface,
    surfaceContainerHigh = RoamlyLightSurfaceHigh,
    surfaceContainerHighest = RoamlyLightSurfaceHighest,
    outline = ColorTokens.OutlineLight,
    outlineVariant = ColorTokens.OutlineVariantLight,
    error = RoamlyCoralDark,
    onError = RoamlyLightSurface
)

private object ColorTokens {
    val OutlineDark = Color(0xFF3A3A36)
    val OutlineVariantDark = Color(0xFF2B2B28)
    val OutlineLight = Color(0xFFCCC8BE)
    val OutlineVariantLight = Color(0xFFE0DDD4)
}

// Crisp Material 3 architectural corner radii
val RoamlyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun RoamlyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RoamlyDarkColorScheme else RoamlyLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = RoamlyTypography,
        shapes = RoamlyShapes,
        content = content
    )
}
