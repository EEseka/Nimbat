package com.eeseka.nimbat.core.domain.audio

import com.eeseka.nimbat.sound.BreathReading
import kotlinx.coroutines.flow.Flow

interface BreathSensor {
    /** Plays the Doppler tone and follows breathing in its echo while collected; fails with [AudioErrorException]. */
    fun readings(): Flow<BreathReading>
}
