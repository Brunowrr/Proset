package com.proset.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val InkColors = darkColorScheme(
    primary = VoltLime,
    onPrimary = Ink,
    primaryContainer = VoltLimeDim,
    onPrimaryContainer = Ink,
    secondary = RestBlue,
    onSecondary = Ink,
    background = Ink,
    onBackground = Mist,
    surface = Graphite,
    onSurface = Mist,
    surfaceVariant = Slate,
    onSurfaceVariant = MistMuted,
    outline = Color(0xFF3A4048),
    error = Danger,
    onError = Color.White
)

/** Preto puro #000000: pixels apagados em AMOLED, menos bateria com a tela ligada. */
private val OledColors = darkColorScheme(
    primary = VoltLime,
    onPrimary = OledBlack,
    primaryContainer = VoltLimeDim,
    onPrimaryContainer = OledBlack,
    secondary = RestBlue,
    onSecondary = OledBlack,
    background = OledBlack,
    onBackground = Mist,
    surface = OledPanel,
    onSurface = Mist,
    surfaceVariant = OledRaised,
    onSurfaceVariant = MistMuted,
    surfaceTint = VoltLime,
    surfaceBright = OledRaised,
    surfaceDim = OledBlack,
    surfaceContainer = OledPanel,
    surfaceContainerHigh = OledRaised,
    surfaceContainerHighest = OledRaised,
    surfaceContainerLow = OledPanel,
    surfaceContainerLowest = OledBlack,
    outline = Color(0x26C8F542),
    error = Danger,
    onError = Color.White
)

@Composable
fun ProSetTheme(
    oledBlack: Boolean = true,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            WindowCompat.getInsetsController((view.context as Activity).window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }
    MaterialTheme(
        colorScheme = if (oledBlack) OledColors else InkColors,
        typography = ProSetTypography,
        content = content
    )
}
