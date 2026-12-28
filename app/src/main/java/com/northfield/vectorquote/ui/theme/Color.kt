package com.northfield.vectorquote.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val BlueprintLightBackground = Color(0xFFF3F6F9)
val BlueprintLightSurfaceContainer = Color(0xFFE6ECF2)
val BlueprintLightSurfaceHigh = Color(0xFFD9E3ED)
val BlueprintLightOnSurface = Color(0xFF101923)
val BlueprintLightOnSurfaceVariant = Color(0xFF435263)
val BlueprintLightPrimary = Color(0xFF005BB5)
val BlueprintLightOnPrimary = Color(0xFFFFFFFF)
val BlueprintLightPrimaryContainer = Color(0xFFD4E6FA)
val BlueprintLightOnPrimaryContainer = Color(0xFF002752)
val BlueprintLightSecondary = Color(0xFF9A4300)
val BlueprintLightOnSecondary = Color(0xFFFFFFFF)
val BlueprintLightSecondaryContainer = Color(0xFFFFDFC4)
val BlueprintLightOnSecondaryContainer = Color(0xFF331400)
val BlueprintLightTertiary = Color(0xFF0D6E6E)
val BlueprintLightOnTertiary = Color(0xFFFFFFFF)
val BlueprintLightError = Color(0xFFB91C1C)
val BlueprintLightOutline = Color(0xFF7B8CA0)

val BlueprintDarkBackground = Color(0xFF0F1419)
val BlueprintDarkSurfaceContainer = Color(0xFF17202A)
val BlueprintDarkSurfaceHigh = Color(0xFF202B38)
val BlueprintDarkOnSurface = Color(0xFFEDF2F7)
val BlueprintDarkOnSurfaceVariant = Color(0xFF9FB0C3)
val BlueprintDarkPrimary = Color(0xFF58A6FF)
val BlueprintDarkOnPrimary = Color(0xFF061A30)
val BlueprintDarkPrimaryContainer = Color(0xFF0E3563)
val BlueprintDarkOnPrimaryContainer = Color(0xFFD4E6FA)
val BlueprintDarkSecondary = Color(0xFFE67E22)
val BlueprintDarkOnSecondary = Color(0xFF1F0F00)
val BlueprintDarkSecondaryContainer = Color(0xFF542800)
val BlueprintDarkOnSecondaryContainer = Color(0xFFFFDFC4)
val BlueprintDarkTertiary = Color(0xFF2DD4BF)
val BlueprintDarkOnTertiary = Color(0xFF032622)
val BlueprintDarkError = Color(0xFFF87171)
val BlueprintDarkOutline = Color(0xFF4A5B6E)

val LightBlueprintColors = lightColorScheme(
    primary = BlueprintLightPrimary,
    onPrimary = BlueprintLightOnPrimary,
    primaryContainer = BlueprintLightPrimaryContainer,
    onPrimaryContainer = BlueprintLightOnPrimaryContainer,
    secondary = BlueprintLightSecondary,
    onSecondary = BlueprintLightOnSecondary,
    secondaryContainer = BlueprintLightSecondaryContainer,
    onSecondaryContainer = BlueprintLightOnSecondaryContainer,
    tertiary = BlueprintLightTertiary,
    onTertiary = BlueprintLightOnTertiary,
    background = BlueprintLightBackground,
    onBackground = BlueprintLightOnSurface,
    surface = BlueprintLightBackground,
    onSurface = BlueprintLightOnSurface,
    surfaceVariant = BlueprintLightSurfaceContainer,
    onSurfaceVariant = BlueprintLightOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = BlueprintLightSurfaceContainer,
    surfaceContainer = BlueprintLightSurfaceContainer,
    surfaceContainerHigh = BlueprintLightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFCDE0EE),
    outline = BlueprintLightOutline,
    outlineVariant = Color(0xFFC4CFD9),
    error = BlueprintLightError,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

val DarkBlueprintColors = darkColorScheme(
    primary = BlueprintDarkPrimary,
    onPrimary = BlueprintDarkOnPrimary,
    primaryContainer = BlueprintDarkPrimaryContainer,
    onPrimaryContainer = BlueprintDarkOnPrimaryContainer,
    secondary = BlueprintDarkSecondary,
    onSecondary = BlueprintDarkOnSecondary,
    secondaryContainer = BlueprintDarkSecondaryContainer,
    onSecondaryContainer = BlueprintDarkOnSecondaryContainer,
    tertiary = BlueprintDarkTertiary,
    onTertiary = BlueprintDarkOnTertiary,
    background = BlueprintDarkBackground,
    onBackground = BlueprintDarkOnSurface,
    surface = BlueprintDarkBackground,
    onSurface = BlueprintDarkOnSurface,
    surfaceVariant = BlueprintDarkSurfaceContainer,
    onSurfaceVariant = BlueprintDarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0A0E12),
    surfaceContainerLow = BlueprintDarkSurfaceContainer,
    surfaceContainer = BlueprintDarkSurfaceContainer,
    surfaceContainerHigh = BlueprintDarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF293647),
    outline = BlueprintDarkOutline,
    outlineVariant = Color(0xFF2D3947),
    error = BlueprintDarkError,
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
)
