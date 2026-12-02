package com.eeseka.nimbat.beam.presentation

import com.eeseka.nimbat.core.presentation.permissions.PermissionState

sealed interface BeamAction {
    data class OnOpened(val hostName: String?) : BeamAction
    data object OnScreenStarted : BeamAction
    data object OnScreenStopped : BeamAction

    data class OnMicrophonePermissionChecked(val state: PermissionState) : BeamAction
    data object OnAllowMicrophoneClick : BeamAction
    data class OnMicrophonePermissionResolved(val state: PermissionState) : BeamAction

    data object OnTryAgainClick : BeamAction

    data object OnSendClick : BeamAction
    data class OnSendAgainClick(val noteId: Long) : BeamAction
}
