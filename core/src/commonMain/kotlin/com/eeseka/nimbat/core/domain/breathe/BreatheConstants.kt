package com.eeseka.nimbat.core.domain.breathe

import com.eeseka.nimbat.sound.DOPPLER_HOP
import com.eeseka.nimbat.sound.SAMPLE_RATE

object BreatheConstants {
    const val CHEST_TRACE_LEVELS = 12 * SAMPLE_RATE / DOPPLER_HOP // The last 12 s
}
