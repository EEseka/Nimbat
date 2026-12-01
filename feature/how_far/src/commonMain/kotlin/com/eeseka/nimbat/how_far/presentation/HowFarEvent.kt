package com.eeseka.nimbat.how_far.presentation

import com.eeseka.nimbat.core.presentation.util.UiText

sealed interface HowFarEvent {
    data object GuestConnected : HowFarEvent
    data object ContactLost : HowFarEvent
    data class Error(val message: UiText) : HowFarEvent
    data object OpenMicrophoneSettings : HowFarEvent
}
