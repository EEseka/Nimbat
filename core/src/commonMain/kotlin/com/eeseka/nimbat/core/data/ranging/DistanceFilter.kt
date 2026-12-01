package com.eeseka.nimbat.core.data.ranging

import com.eeseka.nimbat.sound.median
import kotlin.math.abs

class DistanceFilter {

    private companion object {
        const val READINGS_SMOOTHED = 3

        /** Further than this from the shown distance is a bounce, unless the next reading agrees. */
        const val JUMP_METERS = 0.3

        /** Just under one shown step, so jitter can't flip the digit. */
        const val STEADY_METERS = 0.08
    }

    private val recent = ArrayDeque<Double>()
    private var suspectedJump: Double? = null

    var meters: Double? = null
        private set

    /** The readings kept: none for a suspected bounce, two once the next reading confirms a move. */
    fun add(reading: Double): List<Double> {
        val shown = meters
        val jump = suspectedJump
        suspectedJump = null
        val kept = when {
            shown == null || abs(reading - shown) <= JUMP_METERS -> listOf(reading)
            jump != null && abs(reading - jump) <= JUMP_METERS -> listOf(jump, reading)
            else -> {
                suspectedJump = reading
                return emptyList()
            }
        }
        recent += kept
        while (recent.size > READINGS_SMOOTHED) recent.removeFirst()
        val middle = median(recent)
        if (shown == null || abs(middle - shown) > STEADY_METERS) meters = middle
        return kept
    }
}
