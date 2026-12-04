package com.eeseka.nimbat.lab.presentation.spectrogram

import com.eeseka.nimbat.core.presentation.permissions.PermissionState

sealed interface SpectrogramAction {
    data object OnScreenStarted : SpectrogramAction
    data object OnScreenStopped : SpectrogramAction

    data class OnMicrophonePermissionChecked(val state: PermissionState) : SpectrogramAction
    data object OnAllowMicrophoneClick : SpectrogramAction
    data class OnMicrophonePermissionResolved(val state: PermissionState) : SpectrogramAction
    data object OnTryAgainClick : SpectrogramAction

    data object OnToneClick : SpectrogramAction
}
