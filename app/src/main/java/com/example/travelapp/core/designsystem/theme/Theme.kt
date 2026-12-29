package com.example.travelapp.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

private val DarkColorScheme = darkColorScheme(
    primary = DarkOcean,
    onPrimary = OnDarkOcean,
    primaryContainer = DarkOceanSoft,
    onPrimaryContainer = OnDarkOceanSoft,
    secondary = DarkCoral,
    onSecondary = OnDarkCoral,
    secondaryContainer = DarkCoralSoft,
    onSecondaryContainer = OnDarkCoralSoft,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkCard,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceMuted,
    onSurfaceVariant = DarkInkMuted,
    outlineVariant = DarkHairline,
    error = DarkDangerRed,
    onError = OnDarkDangerRed,
)

private val LightColorScheme = lightColorScheme(
    primary = OceanTeal,
    onPrimary = OnOceanTeal,
    primaryContainer = OceanSoft,
    onPrimaryContainer = OnOceanSoft,
    secondary = SunsetCoral,
    onSecondary = OnSunsetCoral,
    secondaryContainer = CoralSoft,
    onSecondaryContainer = OnCoralSoft,
    background = CrispCanvas,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkMuted,
    outlineVariant = Hairline,
    error = DangerRed,
    onError = OnDangerRed,
)

object TravelAppTheme {
    val colors: TravelColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTravelColors.current
}

@Composable
fun TravelAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val travelColors = if (darkTheme) DarkTravelColors else LightTravelColors

    CompositionLocalProvider(LocalTravelColors provides travelColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
