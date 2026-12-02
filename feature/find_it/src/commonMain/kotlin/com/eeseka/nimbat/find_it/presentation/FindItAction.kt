package com.eeseka.nimbat.find_it.presentation

import com.eeseka.nimbat.core.presentation.permissions.PermissionState

sealed interface FindItAction {
    data class OnOpened(val hostName: String?) : FindItAction
    data object OnScreenStarted : FindItAction
    data object OnScreenStopped : FindItAction

    data class OnMicrophonePermissionChecked(val state: PermissionState) : FindItAction
    data object OnAllowMicrophoneClick : FindItAction
    data class OnMicrophonePermissionResolved(val state: PermissionState) : FindItAction

    data object OnTryAgainClick : FindItAction

    data object OnStartClick : FindItAction
    data object OnGotItClick : FindItAction
    data object OnGiveUpClick : FindItAction
    data object OnDoneClick : FindItAction
    data object OnBeepClick : FindItAction
}
