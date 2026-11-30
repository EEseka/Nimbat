package com.eeseka.nimbat.home.presentation.placeholder

import com.eeseka.nimbat.core.presentation.util.UiText

sealed interface FeaturePlaceholderEvent {
    data object GuestConnected : FeaturePlaceholderEvent
    data class Error(val message: UiText) : FeaturePlaceholderEvent
    data object OpenMicrophoneSettings : FeaturePlaceholderEvent
}
