package com.eeseka.nimbat.join.presentation

import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature

sealed interface JoinEvent {
    data object Connected : JoinEvent
    data class NavigateToFeature(val feature: PartnerFeature, val hostName: String) : JoinEvent
    data object NotConnected : JoinEvent
    data object OpenMicrophoneSettings : JoinEvent
}
