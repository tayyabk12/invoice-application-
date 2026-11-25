package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoSoftSurface,
    onPrimaryContainer = IndigoPrimaryDark,
    secondary = IndigoHeaderBand,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E8FA),
    onSecondaryContainer = SlateInk,
    tertiary = EmeraldPaid,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldPaidBg,
    onTertiaryContainer = EmeraldPaid,
    background = PaperCanvas,
    onBackground = SlateInk,
    surface = PaperWhite,
    onSurface = SlateInk,
    surfaceVariant = Color(0xFFEEF1F9),
    onSurfaceVariant = SlateMuted,
    outline = DividerHairline,
    outlineVariant = IndigoSoftBorder,
    error = CrimsonUnpaid,
    onError = Color.White,
    errorContainer = CrimsonUnpaidBg,
    onErrorContainer = CrimsonUnpaid
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkIndigoPrimary,
    onPrimary = Color(0xFF101530),
    primaryContainer = Color(0xFF28315E),
    onPrimaryContainer = Color(0xFFE0E5FF),
    secondary = DarkIndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF052E16),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF333A56),
    outlineVariant = Color(0xFF2A3048),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
