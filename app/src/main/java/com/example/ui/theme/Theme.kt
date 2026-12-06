package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = BlueprintSlate,
    onPrimary = OnBlueprintSlate,
    primaryContainer = BlueprintSlateContainer,
    onPrimaryContainer = OnBlueprintSlateContainer,
    secondary = BrassAmber,
    onSecondary = OnBrassAmber,
    secondaryContainer = BrassAmberContainer,
    onSecondaryContainer = OnBrassAmberContainer,
    tertiary = PatinaGreen,
    onTertiary = OnPatinaGreen,
    tertiaryContainer = PatinaGreenContainer,
    onTertiaryContainer = OnPatinaGreenContainer,
    background = VellumBackground,
    onBackground = InkOnVellum,
    surface = VellumSurface,
    onSurface = InkOnVellum,
    surfaceVariant = VellumSurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = DraftingOutline,
    outlineVariant = DraftingOutlineVariant,
    error = SiegeCrimson,
    onError = OnSiegeCrimson,
    errorContainer = SiegeCrimsonContainer,
    onErrorContainer = OnSiegeCrimsonContainer
)

private val DarkColors = darkColorScheme(
    primary = MidnightCyan,
    onPrimary = OnMidnightCyan,
    primaryContainer = MidnightCyanContainer,
    onPrimaryContainer = OnMidnightCyanContainer,
    secondary = BurnishedGold,
    onSecondary = OnBurnishedGold,
    secondaryContainer = BurnishedGoldContainer,
    onSecondaryContainer = OnBurnishedGoldContainer,
    tertiary = MintVerdigris,
    onTertiary = OnMintVerdigris,
    tertiaryContainer = MintVerdigrisContainer,
    onTertiaryContainer = OnMintVerdigrisContainer,
    background = MidnightBackground,
    onBackground = IvoryOnMidnight,
    surface = MidnightSurface,
    onSurface = IvoryOnMidnight,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MutedIvory,
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineVariant,
    error = CrimsonLight,
    onError = OnCrimsonLight,
    errorContainer = CrimsonDarkContainer,
    onErrorContainer = OnCrimsonDarkContainer
)

private val TrebuchetShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TrebuchetLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TrebuchetTypography,
        shapes = TrebuchetShapes,
        content = content
    )
}
