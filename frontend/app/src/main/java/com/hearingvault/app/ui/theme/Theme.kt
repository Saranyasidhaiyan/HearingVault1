package com.hearingvault.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = PureWhite,
    primaryContainer = LightBlueSoft,
    onPrimaryContainer = OnLightBlueContainer,
    secondary = SkyBlue,
    onSecondary = PureWhite,
    secondaryContainer = LightBlueContainer,
    onSecondaryContainer = NavyPrimary,
    tertiary = LightBlueAccent,
    onTertiary = PureWhite,
    background = IceBackground,
    onBackground = NavyTextPrimary,
    surface = PureWhite,
    onSurface = NavyTextPrimary,
    surfaceVariant = SoftBlueSurfaceVariant,
    onSurfaceVariant = SlateTextSecondary,
    outline = HairlineBorder,
    outlineVariant = Color(0xFFE3EDF6),
    error = RightEarRed,
    onError = PureWhite,
)

private val DarkColors = darkColorScheme(
    primary = LightBlueAccent,
    onPrimary = DarkNavyBackground,
    primaryContainer = DarkBlueContainer,
    onPrimaryContainer = LightBlueSoft,
    secondary = Color(0xFF8EC5FA),
    onSecondary = DarkNavyBackground,
    secondaryContainer = Color(0xFF1A3A63),
    onSecondaryContainer = LightBlueSoft,
    background = DarkNavyBackground,
    onBackground = DarkTextPrimary,
    surface = DarkNavySurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkNavySurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkNavyOutline,
    outlineVariant = Color(0xFF1F3859),
    error = Color(0xFFF87171),
    onError = Color(0xFF3F0A0A),
)

@Composable
fun HearingVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = HearingVaultTypography,
        content = content,
    )
}
