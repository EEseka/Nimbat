package com.eeseka.nimbat.home.presentation.placeholder

import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.home.presentation.model.HomeFeature

sealed interface FeaturePlaceholderAction {
    data class OnOpened(val feature: HomeFeature, val hostName: String?) : FeaturePlaceholderAction
    data object OnScreenStarted : FeaturePlaceholderAction
    data object OnScreenStopped : FeaturePlaceholderAction
    data class OnMicrophonePermissionChecked(val state: PermissionState) : FeaturePlaceholderAction
    data object OnAllowMicrophoneClick : FeaturePlaceholderAction
    data class OnMicrophonePermissionResolved(val state: PermissionState) : FeaturePlaceholderAction
}
