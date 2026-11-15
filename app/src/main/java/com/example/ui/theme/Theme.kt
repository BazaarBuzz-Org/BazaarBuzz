package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BazaarLightColorScheme = lightColorScheme(
    primary = BazaarOlive,
    onPrimary = BazaarCream,
    primaryContainer = BazaarYellow,
    onPrimaryContainer = BazaarOlive,
    secondary = BazaarSage,
    onSecondary = BazaarOlive,
    secondaryContainer = BazaarSage,
    onSecondaryContainer = BazaarOlive,
    tertiary = BazaarBlue,
    onTertiary = Color.White,
    tertiaryContainer = BazaarBlueSoft,
    onTertiaryContainer = BazaarBlueDeep,
    background = BazaarCream,
    onBackground = BazaarOlive,
    surface = BazaarCreamSurface,
    onSurface = BazaarOlive,
    surfaceVariant = BazaarCreamVariant,
    onSurfaceVariant = BazaarOliveMuted,
    outline = BazaarCreamBorder,
    outlineVariant = BazaarSageDeep,
    error = StatusErrorFg,
    onError = Color.White,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusErrorFg
)

private val BazaarDarkColorScheme = darkColorScheme(
    primary = BazaarYellow,
    onPrimary = BazaarOlive,
    primaryContainer = BazaarOliveSoft,
    onPrimaryContainer = BazaarYellow,
    secondary = BazaarSage,
    onSecondary = BazaarOlive,
    secondaryContainer = BazaarDarkSurfaceVariant,
    onSecondaryContainer = BazaarSage,
    tertiary = BazaarBlueSoft,
    onTertiary = BazaarBlueDeep,
    tertiaryContainer = BazaarBlue,
    onTertiaryContainer = Color.White,
    background = BazaarDarkBg,
    onBackground = BazaarDarkText,
    surface = BazaarDarkSurface,
    onSurface = BazaarDarkText,
    surfaceVariant = BazaarDarkSurfaceVariant,
    onSurfaceVariant = BazaarDarkTextMuted,
    outline = BazaarOliveSoft,
    outlineVariant = BazaarOliveMuted
)

@Composable
fun BazaarBuzzTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BazaarDarkColorScheme else BazaarLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BazaarTypography,
        shapes = BazaarShapes,
        content = content
    )
}
