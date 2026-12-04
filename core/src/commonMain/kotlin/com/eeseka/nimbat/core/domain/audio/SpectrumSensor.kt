package com.eeseka.nimbat.core.domain.audio

import com.eeseka.nimbat.sound.SpectrumColumn
import kotlinx.coroutines.flow.Flow

interface SpectrumSensor {
    /** Splits what the mic hears into pitches while collected; fails with [AudioErrorException]. */
    fun readings(): Flow<SpectrumColumn>

    /** Plays the Doppler tone while collected, so it shows up in the readings; fails with [AudioErrorException]. */
    fun tone(): Flow<Nothing>
}
