package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode

private val VibesDarkColorScheme = darkColorScheme(
    primary = ElectricVioletLight,
    onPrimary = MidnightNavy,
    primaryContainer = VioletContainerDark,
    onPrimaryContainer = TextLightPrimary,
    secondary = LuminousCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = LuminousCyan,
    tertiary = CoralPulse,
    onTertiary = PureWhite,
    background = MidnightNavy,
    onBackground = TextLightPrimary,
    surface = DeepIndigoSurface,
    onSurface = TextLightPrimary,
    surfaceVariant = ElevatedIndigo,
    onSurfaceVariant = TextLightSecondary,
    outline = BorderIndigo,
    outlineVariant = BorderIndigo.copy(alpha = 0.6f),
)

private val VibesLightColorScheme = lightColorScheme(
    primary = ElectricViolet,
    onPrimary = PureWhite,
    primaryContainer = VioletContainerLight,
    onPrimaryContainer = ElectricVioletDark,
    secondary = LuminousCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = CyanContainerLight,
    onSecondaryContainer = MidnightNavy,
    tertiary = CoralPulse,
    onTertiary = PureWhite,
    background = CloudBackground,
    onBackground = TextDarkPrimary,
    surface = PureWhite,
    onSurface = TextDarkPrimary,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = TextDarkSecondary,
    outline = SlateBorder,
    outlineVariant = SlateBorder.copy(alpha = 0.7f),
)

val VibesShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun VibesTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    val colorScheme = if (useDarkTheme) VibesDarkColorScheme else VibesLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VibesTypography,
        shapes = VibesShapes,
        content = content,
    )
}
