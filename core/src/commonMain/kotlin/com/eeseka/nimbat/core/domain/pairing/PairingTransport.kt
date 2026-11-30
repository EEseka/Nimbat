package com.eeseka.nimbat.core.domain.pairing

import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.pairing.model.JoinProgress
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import kotlinx.coroutines.flow.Flow

interface PairingTransport {
    /**
     * Sends [code] and this device's [name] by sound, trying again when no answer comes, and completes with the
     * outcome; fails with [AudioErrorException].
     */
    fun join(code: Int, name: String): Flow<JoinProgress>

    /**
     * Answers guests sending [code] while collected and emits each new guest's name; fails with
     * [AudioErrorException].
     */
    fun host(code: Int, feature: PartnerFeature, name: String): Flow<String>
}
