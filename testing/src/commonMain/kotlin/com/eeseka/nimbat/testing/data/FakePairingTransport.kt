package com.eeseka.nimbat.testing.data

import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.pairing.PairingTransport
import com.eeseka.nimbat.core.domain.pairing.model.JoinProgress
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakePairingTransport : PairingTransport {
    // What each join hands over; without an outcome at the end it then waits, like a host taking its time
    var joinProgress: List<JoinProgress> = listOf(JoinProgress.Sending(attempt = 1))
    var guestNames: List<String> = emptyList() // Who connects to every host
    var error: AudioError? = null
    var isSounding = false // Joining or hosting right now
        private set
    var joinedCodes: List<Int> = emptyList()
        private set
    var lastJoinName: String? = null
        private set
    var hostedCode: Int? = null
        private set
    var hostedFeature: PartnerFeature? = null
        private set

    override fun join(code: Int, name: String): Flow<JoinProgress> = flow {
        joinedCodes = joinedCodes + code
        lastJoinName = name
        sounding {
            joinProgress.forEach { emit(it) }
            if (joinProgress.lastOrNull()?.isOutcome() != true) awaitCancellation()
        }
    }

    override fun host(code: Int, feature: PartnerFeature, name: String): Flow<String> = flow {
        hostedCode = code
        hostedFeature = feature
        sounding {
            guestNames.forEach { emit(it) }
            awaitCancellation()
        }
    }

    private suspend fun sounding(block: suspend () -> Unit) {
        error?.let { throw AudioErrorException(it) }
        isSounding = true
        try {
            block()
        } finally {
            isSounding = false
        }
    }

    private fun JoinProgress.isOutcome(): Boolean =
        this is JoinProgress.Connected || this is JoinProgress.Full || this is JoinProgress.NoAnswer
}
