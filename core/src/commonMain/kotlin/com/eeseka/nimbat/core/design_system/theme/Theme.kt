package com.eeseka.nimbat.core.design_system.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

val ColorScheme.extended: ExtendedColors
    @ReadOnlyComposable
    @Composable
    get() = LocalExtendedColors.current

@Immutable
data class ExtendedColors(
    val neutralSurface: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val success: Color,
    val onSuccess: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val skyContainer: Color,
    val onSkyContainer: Color,
    val coralContainer: Color,
    val onCoralContainer: Color,
    val amberContainer: Color,
    val onAmberContainer: Color,
    val yellowContainer: Color,
    val onYellowContainer: Color,
    val greenContainer: Color,
    val onGreenContainer: Color,
    val tealContainer: Color,
    val onTealContainer: Color,
    val indigoContainer: Color,
    val onIndigoContainer: Color,
    val limeContainer: Color,
    val onLimeContainer: Color
)

val LightExtendedColors = ExtendedColors(
    neutralSurface = neutralSurfaceLight,
    successContainer = successContainerLight,
    onSuccessContainer = onSuccessContainerLight,
    success = successLight,
    onSuccess = onSuccessLight,
    warningContainer = warningContainerLight,
    onWarningContainer = onWarningContainerLight,
    skyContainer = skyContainerLight,
    onSkyContainer = onSkyContainerLight,
    coralContainer = coralContainerLight,
    onCoralContainer = onCoralContainerLight,
    amberContainer = amberContainerLight,
    onAmberContainer = onAmberContainerLight,
    yellowContainer = yellowContainerLight,
    onYellowContainer = onYellowContainerLight,
    greenContainer = greenContainerLight,
    onGreenContainer = onGreenContainerLight,
    tealContainer = tealContainerLight,
    onTealContainer = onTealContainerLight,
    indigoContainer = indigoContainerLight,
    onIndigoContainer = onIndigoContainerLight,
    limeContainer = limeContainerLight,
    onLimeContainer = onLimeContainerLight
)

val DarkExtendedColors = ExtendedColors(
    neutralSurface = neutralSurfaceDark,
    successContainer = successContainerDark,
    onSuccessContainer = onSuccessContainerDark,
    success = successDark,
    onSuccess = onSuccessDark,
    warningContainer = warningContainerDark,
    onWarningContainer = onWarningContainerDark,
    skyContainer = skyContainerDark,
    onSkyContainer = onSkyContainerDark,
    coralContainer = coralContainerDark,
    onCoralContainer = onCoralContainerDark,
    amberContainer = amberContainerDark,
    onAmberContainer = onAmberContainerDark,
    yellowContainer = yellowContainerDark,
    onYellowContainer = onYellowContainerDark,
    greenContainer = greenContainerDark,
    onGreenContainer = onGreenContainerDark,
    tealContainer = tealContainerDark,
    onTealContainer = onTealContainerDark,
    indigoContainer = indigoContainerDark,
    onIndigoContainer = onIndigoContainerDark,
    limeContainer = limeContainerDark,
    onLimeContainer = onLimeContainerDark
)

val LightScheme = lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight,
    scrim = scrimLight,
    inverseSurface = inverseSurfaceLight,
    inverseOnSurface = inverseOnSurfaceLight,
    inversePrimary = inversePrimaryLight,
    surfaceDim = surfaceDimLight,
    surfaceBright = surfaceBrightLight,
    surfaceContainerLowest = surfaceContainerLowestLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceContainer = surfaceContainerLight,
    surfaceContainerHigh = surfaceContainerHighLight,
    surfaceContainerHighest = surfaceContainerHighestLight
)

val DarkScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    inversePrimary = inversePrimaryDark,
    surfaceDim = surfaceDimDark,
    surfaceBright = surfaceBrightDark,
    surfaceContainerLowest = surfaceContainerLowestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark
)

val PureBlackScheme = DarkScheme.copy(
    background = backgroundPureBlack,
    surface = surfacePureBlack,
    surfaceDim = surfaceDimPureBlack,
    surfaceBright = surfaceBrightPureBlack,
    surfaceContainerLowest = surfaceContainerLowestPureBlack,
    surfaceContainerLow = surfaceContainerLowPureBlack,
    surfaceContainer = surfaceContainerPureBlack,
    surfaceContainerHigh = surfaceContainerHighPureBlack,
    surfaceContainerHighest = surfaceContainerHighestPureBlack
)
