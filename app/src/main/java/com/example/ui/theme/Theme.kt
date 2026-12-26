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
    primary = AzahCharcoal,
    onPrimary = Color.White,
    primaryContainer = AzahLimeSoft,
    onPrimaryContainer = AzahCharcoal,
    secondary = AzahLimeDark,
    onSecondary = Color.White,
    secondaryContainer = AzahLimeSoft,
    onSecondaryContainer = AzahCharcoal,
    tertiary = AzahInfoBlue,
    onTertiary = Color.White,
    tertiaryContainer = AzahInfoBlueContainer,
    onTertiaryContainer = Color(0xFF073B59),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = AzahCrimson,
    onError = Color.White,
    errorContainer = AzahCrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = AzahLime,
    onPrimary = AzahCharcoal,
    primaryContainer = Color(0xFF1A3810),
    onPrimaryContainer = AzahLime,
    secondary = AzahLime,
    onSecondary = AzahCharcoal,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = AzahLime,
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val AzahShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AzahAdminTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AzahTypography,
        shapes = AzahShapes,
        content = content
    )
}
