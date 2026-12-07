package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BlueprintLightColors = lightColorScheme(
    primary = BlueprintWhitePrimary,
    onPrimary = OnBlueprintWhitePrimary,
    primaryContainer = BlueprintSteelWash,
    onPrimaryContainer = OnBlueprintSteelWash,
    secondary = CyanChalkSecondary,
    onSecondary = OnCyanChalkSecondary,
    secondaryContainer = CyanWashContainer,
    onSecondaryContainer = OnCyanWashContainer,
    tertiary = IceBlueTertiary,
    onTertiary = OnIceBlueTertiary,
    tertiaryContainer = IceBlueWash,
    onTertiaryContainer = OnIceBlueWash,
    background = BlueprintNavyBg,
    onBackground = DraftingWhiteInk,
    surface = BlueprintSheetSurface,
    onSurface = DraftingWhiteInk,
    surfaceVariant = BlueprintPanelVariant,
    onSurfaceVariant = MutedDraftingBlue,
    outline = WhiteInkOutline,
    outlineVariant = BlueprintGridRule,
    error = BlueprintAlertCoral,
    onError = OnBlueprintAlertCoral,
    errorContainer = BlueprintAlertContainer,
    onErrorContainer = OnBlueprintAlertContainer
)

private val BlueprintDarkColors = darkColorScheme(
    primary = BlueprintWhitePrimary,
    onPrimary = OnBlueprintWhitePrimary,
    primaryContainer = BlueprintSteelWash,
    onPrimaryContainer = OnBlueprintSteelWash,
    secondary = CyanChalkSecondary,
    onSecondary = OnCyanChalkSecondary,
    secondaryContainer = CyanWashContainer,
    onSecondaryContainer = OnCyanWashContainer,
    tertiary = IceBlueTertiary,
    onTertiary = OnIceBlueTertiary,
    tertiaryContainer = IceBlueWash,
    onTertiaryContainer = OnIceBlueWash,
    background = MidnightBlueprintBg,
    onBackground = DraftingWhiteInk,
    surface = MidnightBlueprintSheet,
    onSurface = DraftingWhiteInk,
    surfaceVariant = MidnightBlueprintVariant,
    onSurfaceVariant = MutedDraftingBlue,
    outline = WhiteInkOutline,
    outlineVariant = MidnightGridRule,
    error = BlueprintAlertCoral,
    onError = OnBlueprintAlertCoral,
    errorContainer = BlueprintAlertContainer,
    onErrorContainer = OnBlueprintAlertContainer
)

private val SketchShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun TrebuchetLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BlueprintDarkColors else BlueprintLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TrebuchetTypography,
        shapes = SketchShapes,
        content = content
    )
}
