package com.eeseka.nimbat.core.designSystem.components.modalsAndOverlays

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties

internal actual fun fullScreenDialogProperties(): DialogProperties {
    return DialogProperties(
        dismissOnBackPress = true,
        dismissOnClickOutside = false,
        usePlatformDefaultWidth = false,
        usePlatformInsets = false
    )
}

@Composable
internal actual fun LightSystemBarIcons() = Unit
