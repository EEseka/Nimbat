package com.eeseka.nimbat.find_it.presentation

import com.eeseka.nimbat.core.presentation.util.UiText

sealed interface FindItEvent {
    data object GuestConnected : FindItEvent
    data object ToneLost : FindItEvent
    data object GotWarmer : FindItEvent
    data object GotColder : FindItEvent
    data object Spotted : FindItEvent
    data class Error(val message: UiText) : FindItEvent
    data object OpenMicrophoneSettings : FindItEvent
}
