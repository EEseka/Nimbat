package com.eeseka.nimbat.core.designSystem.components.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppHaptic {
    Success,
    Warning,
    Error,
    Selection,
    ImpactLight,
    ImpactMedium,
    ImpactHeavy
}

// The Settings haptics switch, provided once in App.kt
val LocalHapticsEnabled = staticCompositionLocalOf { true }

@Composable
expect fun rememberAppHaptic(): (AppHaptic) -> Unit
