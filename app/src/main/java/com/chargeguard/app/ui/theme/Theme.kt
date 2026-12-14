package com.chargeguard.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AmoledBlack = Color(0xFF000000)
val AmoledSurface = Color(0xFF0D0D0D)
val AmoledSurfaceVariant = Color(0xFF171717)
val ChargeGreen = Color(0xFF00E676)
val ChargeBlue = Color(0xFF40C4FF)
val OverheatRed = Color(0xFFFF5252)
val WarningAmber = Color(0xFFFFB300)
val TextPrimary = Color(0xFFF5F5F5)
val TextSecondary = Color(0xFF9E9E9E)

private val AmoledColorScheme = darkColorScheme(
    primary = ChargeGreen,
    onPrimary = AmoledBlack,
    secondary = ChargeBlue,
    onSecondary = AmoledBlack,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = AmoledSurface,
    onSurface = TextPrimary,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    error = OverheatRed,
    onError = AmoledBlack
)

@Composable
fun ChargeGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AmoledColorScheme,
        content = content
    )
}
