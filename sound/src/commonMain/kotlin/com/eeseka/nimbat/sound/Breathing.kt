package com.eeseka.nimbat.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

/** 10× the still room's power. Measured: breathing lifts the echoes 4 dB at most, arms and talking 9–33. */
private const val MOVING_DB = 10.0

/** A movement must fill half of this, so one stray reading doesn't throw the rhythm away. */
private val MOVING_WINDOW_READINGS = readingsFor(seconds = 0.5)

/** After moving, the chest's echo takes a moment to settle before it's worth listening to again. */
private val SETTLE_AFTER_MOVING_READINGS = readingsFor(seconds = 2.0)

/** Breathing moves the echo about 0.01 a reading; a bigger jump is a glitch, like a dropped sample. */
private const val MAX_STEP_PER_READING = 0.5

/** Slower than any breath, and slow enough that a held breath stays put for a while before sliding back. */
private const val SWAY_HZ = 0.03

/** Above quick breathing (60 a minute is 1 Hz), below the hiss. */
private const val JITTER_HZ = 1.2

/** How far back the drawn line's height is judged, so shallow and deep breathers both fill it. */
private val LEVEL_READINGS = readingsFor(seconds = 10.0)

/** A steady breath peaks at about 1.4× its average size; this leaves room for a deeper one. */
private const val LEVEL_HEADROOM = 2.5

/** Under the faintest breathing measured (≈ 0.01), over an empty room's hiss (≈ 0.001). */
private const val SMALLEST_BREATH = 0.003

/** Breaths per minute come from the last minute of breathing, the same stretch a person would count. */
private val RHYTHM_READINGS = readingsFor(seconds = 60.0)
private val FIRST_RHYTHM_READINGS = readingsFor(seconds = 20.0)
private val RHYTHM_EVERY_READINGS = readingsFor(seconds = 1.0)

/** By then a chest close enough to follow has shown a clear rhythm. */
private val UNCLEAR_AFTER_READINGS = readingsFor(seconds = 30.0)
private const val UNCLEAR_AFTER_MISSES = 10 // ≈ 10 s, one look a second

/** The drawn line fades between the angle and the loudness over this, instead of jumping. */
private val LINE_SWITCH_READINGS = readingsFor(seconds = 1.0)

private const val SLOWEST_BREATHS_PER_MINUTE = 8.0
private const val FASTEST_BREATHS_PER_MINUTE = 90.0
private const val BREATHS_PER_MINUTE_STEP = 0.25

/** The strongest rhythm must stand this far above the average one, or it's only the room drifting. */
private const val CLEAR_RHYTHM = 6.0

/** How near double the other side's rate one side's must be to count as the same breaths, seen twice. */
private const val TWICE_TOLERANCE = 0.07

sealed interface BreathReading {
    /** Judged over the last second, so a click can't flash a warning. */
    val isToneClear: Boolean

    /** Learning the still room; [progress] runs from 0 to 1. */
    data class Calibrating(val progress: Float, override val isToneClear: Boolean) : BreathReading

    /**
     * [chestLevel] rises and falls with each breath, from −1 to 1, for drawing. [breathsPerMinute] is set while a
     * clear rhythm is heard. [isRhythmUnclear] holds once half a minute of stillness hasn't given one: the chest
     * is too far off or too faint. [isMoving] holds while the body moves too much to follow the chest.
     */
    data class Measuring(
        val chestLevel: Float,
        val breathsPerMinute: Double?,
        val isRhythmUnclear: Boolean,
        val isMoving: Boolean,
        override val isToneClear: Boolean,
    ) : BreathReading
}

/**
 * Follows a breathing chest through the tone's own echo: each breath moves the chest a few mm, turning [ToneEcho] a
 * little and back and making it a little louder and quieter. A fan's moving air turns the whole echo but leaves its
 * loudness, and where the chest sits decides which of the two shows the breath more, so both are followed and the
 * rate comes from the clearer.
 */
class BreathingDetector {
    private val room = StillRoom()
    private val toneWatch = ToneWatch()
    private var isUpsideDown = false

    private val recentActivity = ArrayDeque<Boolean>()
    private var calmReadings = 0

    private val angleLine = BreathLine(wrapsAround = true)
    private val loudnessLine = BreathLine(wrapsAround = false)
    private var isDrawingLoudness = false
    private var loudnessShare = 0.0

    private var readingsSinceRhythm = 0
    private var rhythmMisses = 0
    private var breathsPerMinute: Double? = null

    fun read(motion: Motion, echo: ToneEcho): BreathReading {
        // Readings step half a block, 810.5 of the tone's cycles, so every other one starts half a cycle on
        val sign = if (isUpsideDown) -1.0 else 1.0
        isUpsideDown = !isUpsideDown

        // A tone still fading in isn't a lost one
        val isToneClear = motion.toneClarityDb >= TONE_CLEAR_DB || room.isSettling
        val isToneHeard = toneWatch.isHeardAfter(isToneClear)
        room.learn(motion, isToneClear)?.let { progress ->
            return BreathReading.Calibrating(progress = progress, isToneClear = isToneHeard)
        }

        val isMoving = isMoving(motion, isToneClear)
        calmReadings = if (isMoving) 0 else calmReadings.saturatingIncrement()
        val isSettled = calmReadings >= SETTLE_AFTER_MOVING_READINGS
        angleLine.follow(
            value = if (isToneClear) atan2(sign * echo.imaginary, sign * echo.real) else null,
            isMoving = isMoving,
            isSettled = isSettled
        )
        loudnessLine.follow(
            value = if (isToneClear) ln(hypot(echo.real, echo.imaginary)) else null,
            isMoving = isMoving,
            isSettled = isSettled
        )
        updateRhythm(isSettled)

        val shareStep = 1.0 / LINE_SWITCH_READINGS
        loudnessShare = (loudnessShare + if (isDrawingLoudness) shareStep else -shareStep).coerceIn(0.0, 1.0)
        val chestLevel = angleLine.level() * (1 - loudnessShare) + loudnessLine.level() * loudnessShare

        return BreathReading.Measuring(
            chestLevel = chestLevel.toFloat(),
            breathsPerMinute = breathsPerMinute,
            isRhythmUnclear = breathsPerMinute == null && rhythmMisses >= UNCLEAR_AFTER_MISSES &&
                angleLine.heardReadings >= UNCLEAR_AFTER_READINGS,
            isMoving = isMoving,
            isToneClear = isToneHeard
        )
    }

    /** A lost tone counts as moving too: a hand over the mic or someone picking the device up drowns it. */
    private fun isMoving(motion: Motion, isToneClear: Boolean): Boolean {
        val towardRiseDb = if (isToneClear) room.towardRiseDb(motion) else 0.0
        val awayRiseDb = if (isToneClear) room.awayRiseDb(motion) else 0.0
        if (isToneClear && towardRiseDb < RELEASE_DB && awayRiseDb < RELEASE_DB) {
            room.drift(motion, towardRiseDb, awayRiseDb)
        }

        recentActivity.addLast(!isToneClear || maxOf(towardRiseDb, awayRiseDb) >= MOVING_DB)
        if (recentActivity.size > MOVING_WINDOW_READINGS) recentActivity.removeFirst()
        return recentActivity.count { it } >= MOVING_WINDOW_READINGS / 2
    }

    private fun updateRhythm(isSettled: Boolean) {
        if (!isSettled) {
            readingsSinceRhythm = 0
            rhythmMisses = 0
            breathsPerMinute = null
            return
        }

        readingsSinceRhythm++
        if (angleLine.heardReadings < FIRST_RHYTHM_READINGS || readingsSinceRhythm < RHYTHM_EVERY_READINGS) return
        readingsSinceRhythm = 0

        val angleRhythm = angleLine.rhythm()
        val loudnessRhythm = loudnessLine.rhythm()
        val isLoudnessClearer = loudnessRhythm != null &&
            (angleRhythm == null || loudnessRhythm.clarity > angleRhythm.clarity)
        val (clearer, other) = if (isLoudnessClearer) loudnessRhythm to angleRhythm else angleRhythm to loudnessRhythm
        // The echo gets loudest twice a breath when the chest sweeps it back and forth past its loudest point
        val isTwiceOther = clearer != null && other != null &&
            abs(clearer.perMinute - 2 * other.perMinute) <= TWICE_TOLERANCE * clearer.perMinute
        val rhythm = if (isTwiceOther) other else clearer
        breathsPerMinute = rhythm?.perMinute
        if (rhythm == null) {
            rhythmMisses = rhythmMisses.saturatingIncrement()
        } else {
            rhythmMisses = 0
            isDrawingLoudness = if (isTwiceOther) !isLoudnessClearer else isLoudnessClearer
        }
    }
}

/**
 * The chest as one side of the echo shows it, its angle or its loudness: each small step added up, with the slow
 * sway and the hiss filtered out, into a line that rises and falls with each breath.
 */
private class BreathLine(private val wrapsAround: Boolean) {
    private var lastValue: Double? = null
    private var total = 0.0
    private val sway = LowPass(SWAY_HZ)
    private val jitter = LowPass(JITTER_HZ)
    private val jitterLeft = LowPass(JITTER_HZ)
    private var breath = 0.0
    private var averageSquare = 0.0
    private val recent = ArrayDeque<Double>()

    val heardReadings: Int
        get() = recent.size

    /** [value] is null while the tone is lost. Until [isSettled], the rhythm heard so far is thrown away. */
    fun follow(value: Double?, isMoving: Boolean, isSettled: Boolean) {
        if (value != null) {
            lastValue?.let { last ->
                // An angle carried past half a circle keeps counting smoothly
                val step = if (wrapsAround) (value - last + 3 * PI) % (2 * PI) - PI else value - last
                if (abs(step) <= MAX_STEP_PER_READING) total += step
            }
            lastValue = value
        }

        breath = jitter.next(jitterLeft.next(total - sway.next(total)))
        if (!isMoving) averageSquare += (breath * breath - averageSquare) / LEVEL_READINGS

        if (!isSettled) {
            recent.clear()
            return
        }
        recent.addLast(breath)
        if (recent.size > RHYTHM_READINGS) recent.removeFirst()
    }

    fun level(): Double {
        val typicalBreath = maxOf(sqrt(averageSquare), SMALLEST_BREATH)
        return (breath / (LEVEL_HEADROOM * typicalBreath)).coerceIn(-1.0, 1.0)
    }

    fun rhythm(): Rhythm? {
        // Filtered hiss swings too, just far less than a chest
        val typicalBreath = sqrt(recent.sumOf { it * it } / recent.size)
        return if (typicalBreath >= SMALLEST_BREATH) strongestRhythm(recent) else null
    }
}

/** [clarity] is how many times stronger than the average rhythm this one stands. */
internal data class Rhythm(val perMinute: Double, val clarity: Double)

/**
 * The strongest steady rhythm in [readings], or null if none stands out. Faded at both ends (Hann), so cutting the
 * stretch short doesn't fake a rhythm, then scored at each rate from 8 to 90 a minute, weighted by the rate so the
 * room's slow drift can't outscore quicker breaths. A winner at either end is the room drifting.
 */
internal fun strongestRhythm(readings: Collection<Double>): Rhythm? {
    val count = readings.size
    if (count < 2) return null

    val mean = readings.average()
    val faded = readings.mapIndexed { i, value -> (value - mean) * (0.5 - 0.5 * cos(2 * PI * i / count)) }
    val candidates = generateSequence(SLOWEST_BREATHS_PER_MINUTE) { it + BREATHS_PER_MINUTE_STEP }
        .takeWhile { it <= FASTEST_BREATHS_PER_MINUTE }
        .toList()
    val powers = candidates.map { perMinute -> perMinute * rhythmPower(faded, perMinute) }

    val best = powers.indices.maxBy { powers[it] }
    val isEdge = best == 0 || best == powers.lastIndex
    if (isEdge || powers[best] <= 0) return null
    val clarity = powers[best] / powers.average()
    return if (clarity >= CLEAR_RHYTHM) Rhythm(perMinute = candidates[best], clarity = clarity) else null
}

/** How strongly [samples] swing [perMinute] times a minute: one slot of a slow Fourier transform. */
private fun rhythmPower(samples: List<Double>, perMinute: Double): Double {
    val stepAngle = 2 * PI * perMinute / 60 * secondsFor(readings = 1)
    val stepCos = cos(stepAngle)
    val stepSin = sin(stepAngle)

    // Turn a pointer back by one step per sample instead of calling cos and sin every time
    var pointerRe = 1.0
    var pointerIm = 0.0
    var re = 0.0
    var im = 0.0
    for (sample in samples) {
        re += sample * pointerRe
        im += sample * pointerIm
        val nextRe = pointerRe * stepCos + pointerIm * stepSin
        pointerIm = pointerIm * stepCos - pointerRe * stepSin
        pointerRe = nextRe
    }
    return re * re + im * im
}

/**
 * Smooths readings, letting through only changes slower than [cutoffHz]: each one moves a share of the way. Starts
 * as the plain average of what it has seen, so a slow one isn't stuck near the first reading for seconds.
 */
private class LowPass(cutoffHz: Double) {
    private val share = 1 - exp(-2 * PI * cutoffHz * secondsFor(readings = 1))
    private var value = 0.0
    private var count = 0

    fun next(reading: Double): Double {
        count = count.saturatingIncrement()
        value += (reading - value) * maxOf(share, 1.0 / count)
        return value
    }
}
