package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FurinaHydroColorScheme = darkColorScheme(
    primary = HydroCyan,
    onPrimary = AbyssalMidnight,
    primaryContainer = HydroSurfaceElevated,
    onPrimaryContainer = PneumaIce,
    secondary = OusiaIndigo,
    onSecondary = PneumaPearl,
    secondaryContainer = OusiaDeep,
    onSecondaryContainer = PneumaIce,
    tertiary = RoyalGold,
    onTertiary = AbyssalMidnight,
    background = AbyssalMidnight,
    onBackground = TextPrimary,
    surface = FontaineNavy,
    onSurface = TextPrimary,
    surfaceVariant = HydroGlassDark,
    onSurfaceVariant = TextSecondary,
    outline = HydroCardBorder,
    error = WindowCloseRed,
    onError = PneumaPearl
)

@Composable
fun FurinaWinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FurinaHydroColorScheme,
        typography = FurinaTypography,
        content = content
    )
}
