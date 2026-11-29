package com.eeseka.nimbat.breathe.presentation

import com.eeseka.nimbat.core.presentation.permissions.PermissionState

sealed interface BreatheAction {
    data object OnScreenStopped : BreatheAction

    data class OnMicrophonePermissionChecked(val state: PermissionState) : BreatheAction
    data object OnAllowMicrophoneClick : BreatheAction
    data class OnMicrophonePermissionResolved(val state: PermissionState) : BreatheAction

    data object OnStartClick : BreatheAction
    data object OnStopClick : BreatheAction

    data object OnClearMeasuresClick : BreatheAction
    data object OnClearMeasuresConfirmed : BreatheAction
    data object OnClearMeasuresDismissed : BreatheAction
}
