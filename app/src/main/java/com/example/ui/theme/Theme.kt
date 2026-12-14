package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CharcoalInk,
    onPrimary = WarmCreamSurface,
    primaryContainer = PastelPink,
    onPrimaryContainer = CharcoalInk,
    secondary = PastelOlive,
    onSecondary = CharcoalInk,
    secondaryContainer = PastelYellow,
    onSecondaryContainer = CharcoalInk,
    tertiary = PastelBlue,
    onTertiary = CharcoalInk,
    tertiaryContainer = PastelPinkSoft,
    onTertiaryContainer = CharcoalInk,
    background = WarmCreamBg,
    onBackground = CharcoalInk,
    surface = WarmCreamBg,
    onSurface = CharcoalInk,
    surfaceVariant = WarmCreamLow,
    onSurfaceVariant = CharcoalMuted,
    surfaceContainerLowest = WarmCreamSurface,
    surfaceContainerLow = WarmCreamLow,
    surfaceContainer = WarmCreamLow,
    surfaceContainerHigh = WarmCreamHigh,
    outline = CharcoalSubtle,
    outlineVariant = WarmHairline,
    error = SeverityLevel5,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = PastelPink,
    onPrimary = CharcoalInk,
    primaryContainer = DarkWarmHigh,
    onPrimaryContainer = DarkWarmText,
    secondary = PastelOlive,
    onSecondary = CharcoalInk,
    secondaryContainer = DarkWarmLow,
    onSecondaryContainer = PastelYellow,
    tertiary = PastelBlue,
    onTertiary = CharcoalInk,
    tertiaryContainer = DarkWarmHigh,
    onTertiaryContainer = PastelPink,
    background = DarkWarmBg,
    onBackground = DarkWarmText,
    surface = DarkWarmBg,
    onSurface = DarkWarmText,
    surfaceVariant = DarkWarmLow,
    onSurfaceVariant = DarkWarmMuted,
    surfaceContainerLowest = DarkWarmSurface,
    surfaceContainerLow = DarkWarmLow,
    surfaceContainer = DarkWarmLow,
    surfaceContainerHigh = DarkWarmHigh,
    outline = DarkWarmOutline,
    outlineVariant = DarkWarmOutline,
    error = SeverityLevel5,
    onError = Color.White
)

val AlerDiaShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun AlerDiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AlerDiaTypography,
        shapes = AlerDiaShapes,
        content = content
    )
}
