package com.eeseka.nimbat.core.domain.ranging

import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.ranging.model.RangingUpdate
import kotlinx.coroutines.flow.Flow

interface RangingTransport {
    /** Measures the distance to the guest round after round while collected; fails with [AudioErrorException]. */
    fun lead(): Flow<RangingUpdate>

    /** Answers the host's rounds while collected, emitting the host's distance; fails with [AudioErrorException]. */
    fun follow(): Flow<RangingUpdate>
}
