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
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftBg,
    onPrimaryContainer = EmeraldDark,
    secondary = GoldAction,
    onSecondary = OnGold,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = MarketOrange,
    onTertiary = Color.White,
    tertiaryContainer = MarketOrangeSoft,
    onTertiaryContainer = MarketOrangeDark,
    error = CoralAlert,
    onError = Color.White,
    errorContainer = CoralSoft,
    onErrorContainer = CoralAlert,
    background = NeutralBg,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = EmeraldTintCard,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = Color(0xFF331800),
    primaryContainer = Color(0xFF5C2D00),
    onPrimaryContainer = Color(0xFFFFE0A6),
    secondary = GoldAction,
    onSecondary = OnGold,
    secondaryContainer = Color(0xFF4F3800),
    onSecondaryContainer = GoldSoft,
    tertiary = MarketOrange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF592000),
    onTertiaryContainer = MarketOrangeSoft,
    error = CoralAlert,
    onError = Color.White,
    errorContainer = Color(0xFF4A1911),
    onErrorContainer = CoralSoft,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF523C1E),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PulsePayTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
