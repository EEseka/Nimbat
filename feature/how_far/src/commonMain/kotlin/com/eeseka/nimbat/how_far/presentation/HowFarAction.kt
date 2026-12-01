package com.eeseka.nimbat.how_far.presentation

import com.eeseka.nimbat.core.presentation.permissions.PermissionState

sealed interface HowFarAction {
    data class OnOpened(val hostName: String?) : HowFarAction
    data object OnScreenStarted : HowFarAction
    data object OnScreenStopped : HowFarAction

    data class OnMicrophonePermissionChecked(val state: PermissionState) : HowFarAction
    data object OnAllowMicrophoneClick : HowFarAction
    data class OnMicrophonePermissionResolved(val state: PermissionState) : HowFarAction

    data object OnTryAgainClick : HowFarAction
}
