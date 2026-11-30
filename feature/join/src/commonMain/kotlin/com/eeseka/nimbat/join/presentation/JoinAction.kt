package com.eeseka.nimbat.join.presentation

import com.eeseka.nimbat.core.presentation.permissions.PermissionState

sealed interface JoinAction {
    data object OnSheetStarted : JoinAction
    data object OnSheetStopped : JoinAction
    data class OnMicrophonePermissionChecked(val state: PermissionState) : JoinAction
    data object OnAllowMicrophoneClick : JoinAction
    data class OnMicrophonePermissionResolved(val state: PermissionState) : JoinAction
    data object OnTryAgainClick : JoinAction
}
