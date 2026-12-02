package com.eeseka.nimbat.beam.presentation

import com.eeseka.nimbat.core.presentation.util.UiText

sealed interface BeamEvent {
    data object GuestConnected : BeamEvent
    data object NoteIncoming : BeamEvent
    data object NoteReceived : BeamEvent
    data object NoteDelivered : BeamEvent
    data object NoteUnanswered : BeamEvent
    data class PartnerMayHaveLeft(val partnerName: String) : BeamEvent
    data class Error(val message: UiText) : BeamEvent
    data object OpenMicrophoneSettings : BeamEvent
}
