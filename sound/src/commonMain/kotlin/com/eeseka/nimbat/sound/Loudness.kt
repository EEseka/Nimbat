package com.eeseka.nimbat.sound

/** A hand's sway makes single readings jump far more than a step changes the level. */
private val SMOOTHING_READINGS = readingsFor(seconds = 2.0)

/** The other device starts its tone a few seconds after joining, so silence before then isn't a loss. */
private val FIRST_TONE_GRACE_READINGS = readingsFor(seconds = 15.0)

/** [levelDb] is null until the tone has been heard at least once. */
data class LoudnessReading(val levelDb: Double?, val isHeard: Boolean)

/** Follows how loud another device's [dopplerTone] arrives: the median of its last two seconds of clear readings. */
class LoudnessDetector {
    private val recent = ArrayDeque<Double>()
    private val toneWatch = ToneWatch()
    private var hasHeardTone = false
    private var readingsBeforeTone = 0

    fun read(tone: ToneLevel): LoudnessReading {
        val isToneClear = tone.clarityDb >= TONE_CLEAR_DB
        val isWatchHearing = toneWatch.isHeardAfter(isToneClear = isToneClear)
        if (isWatchHearing && isToneClear) hasHeardTone = true
        if (!hasHeardTone) readingsBeforeTone = readingsBeforeTone.saturatingIncrement()
        val isHeard = isWatchHearing || (!hasHeardTone && readingsBeforeTone < FIRST_TONE_GRACE_READINGS)
        if (isToneClear) {
            recent += tone.levelDb
            while (recent.size > SMOOTHING_READINGS) recent.removeFirst()
        }
        val levelDb = if (recent.isEmpty()) null else median(recent)
        return LoudnessReading(levelDb = levelDb, isHeard = isHeard)
    }
}
