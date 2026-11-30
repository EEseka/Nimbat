package com.eeseka.nimbat.core.domain.pairing.model

sealed interface JoinProgress {
    data class Sending(val attempt: Int) : JoinProgress

    data class Listening(val attempt: Int) : JoinProgress

    data class Connected(val hostName: String, val feature: PartnerFeature) : JoinProgress
    data object Full : JoinProgress
    data object NoAnswer : JoinProgress
}
