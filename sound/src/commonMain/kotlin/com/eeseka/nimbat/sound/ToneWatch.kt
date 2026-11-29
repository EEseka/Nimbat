package com.eeseka.nimbat.sound

private val TONE_WATCH_READINGS = readingsFor(seconds = 1.0)

/** A click drowns one or two readings; a hand over the speaker drowns them all. */
private val LOST_AFTER_MISSES = TONE_WATCH_READINGS / 2

/** Well under [LOST_AFTER_MISSES], so a tone hovering at the pass mark in a noisy room can't flicker. */
private val FOUND_UNDER_MISSES = TONE_WATCH_READINGS / 4

/** Judges the tone heard or lost over the last second, not one reading at a time. */
internal class ToneWatch {
    private val recentMisses = ArrayDeque<Boolean>()
    private var isLost = false

    fun isHeardAfter(isToneClear: Boolean): Boolean {
        recentMisses.addLast(!isToneClear)
        if (recentMisses.size > TONE_WATCH_READINGS) recentMisses.removeFirst()
        val misses = recentMisses.count { it }
        isLost = if (isLost) misses > FOUND_UNDER_MISSES else misses >= LOST_AFTER_MISSES
        return !isLost
    }
}
