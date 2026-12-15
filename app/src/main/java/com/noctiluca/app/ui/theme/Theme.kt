package com.noctiluca.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DeepSpaceColorScheme = darkColorScheme(
    primary = AuroraTeal,
    onPrimary = DeepSpaceBg,
    primaryContainer = AuroraTealDark,
    onPrimaryContainer = AuroraTeal,
    secondary = NebulaViolet,
    onSecondary = DeepSpaceBg,
    secondaryContainer = NebulaVioletDark,
    onSecondaryContainer = NebulaViolet,
    tertiary = SolarAmber,
    onTertiary = DeepSpaceBg,
    tertiaryContainer = SolarAmberDark,
    onTertiaryContainer = SolarAmber,
    background = DeepSpaceBg,
    onBackground = StarWhite,
    surface = CosmicSurface,
    onSurface = StarWhite,
    surfaceVariant = CosmicCard,
    onSurfaceVariant = StarMuted,
    surfaceContainer = CosmicCard,
    surfaceContainerHigh = CosmicCardElevated,
    outline = CosmicOutline,
    error = StormCoral,
    onError = DeepSpaceBg,
    errorContainer = StormCoralDark,
    onErrorContainer = StormCoral
)

private val NightVisionColorScheme = darkColorScheme(
    primary = NightVisionPrimary,
    onPrimary = NightVisionBg,
    primaryContainer = NightVisionCard,
    onPrimaryContainer = NightVisionText,
    secondary = NightVisionSecondary,
    onSecondary = NightVisionBg,
    secondaryContainer = NightVisionCard,
    onSecondaryContainer = NightVisionText,
    tertiary = NightVisionPrimary,
    onTertiary = NightVisionBg,
    background = NightVisionBg,
    onBackground = NightVisionText,
    surface = NightVisionSurface,
    onSurface = NightVisionText,
    surfaceVariant = NightVisionCard,
    onSurfaceVariant = NightVisionMuted,
    surfaceContainer = NightVisionCard,
    surfaceContainerHigh = NightVisionCard,
    outline = NightVisionOutline,
    error = NightVisionPrimary,
    onError = NightVisionBg,
    errorContainer = NightVisionCard,
    onErrorContainer = NightVisionText
)

@Composable
fun NoctilucaTheme(
    nightVisionEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (nightVisionEnabled) NightVisionColorScheme else DeepSpaceColorScheme
    MaterialTheme(
        colorScheme = colors,
        typography = NoctilucaTypography,
        content = content
    )
}
