package com.eeseka.nimbat.core.domain.audio

import com.eeseka.nimbat.sound.LoudnessReading
import kotlinx.coroutines.flow.Flow

interface LoudnessSensor {
    /** Hears how loud another device's Doppler tone arrives while collected; fails with [AudioErrorException]. */
    fun readings(): Flow<LoudnessReading>

    /** Plays the Doppler tone for another device to follow while collected; fails with [AudioErrorException]. */
    fun beacon(): Flow<Nothing>
}
