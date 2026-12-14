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
    primary = MaroonPrimary,
    onPrimary = Color.White,
    primaryContainer = MaroonLightContainer,
    onPrimaryContainer = DeepMaroon,
    secondary = SaffronPrimary,
    onSecondary = Color.White,
    secondaryContainer = SaffronLightContainer,
    onSecondaryContainer = SaffronDarkContainer,
    tertiary = WarmGold,
    onTertiary = WarmTextPrimary,
    background = CreamBackground,
    onBackground = WarmTextPrimary,
    surface = CreamSurface,
    onSurface = WarmTextPrimary,
    surfaceVariant = ParchmentCard,
    onSurfaceVariant = WarmTextSecondary,
    outline = WarmOutline,
    error = ErrorCrimson,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSaffron,
    onPrimary = DarkWineBackground,
    primaryContainer = DeepMaroon,
    onPrimaryContainer = DarkCreamText,
    secondary = DarkMaroonPrimary,
    onSecondary = DarkWineBackground,
    secondaryContainer = SaffronDarkContainer,
    onSecondaryContainer = SaffronLightContainer,
    tertiary = WarmGoldSoft,
    onTertiary = DarkWineBackground,
    background = DarkWineBackground,
    onBackground = DarkCreamText,
    surface = DarkWineSurface,
    onSurface = DarkCreamText,
    surfaceVariant = DarkWineCard,
    onSurfaceVariant = DarkWarmSecondaryText,
    outline = DarkOutline,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val NevtaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun NevtaDiaryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NevtaTypography,
        shapes = NevtaShapes,
        content = content
    )
}
