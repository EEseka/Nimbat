package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isBetween
import assertk.assertions.isCloseTo
import assertk.assertions.isFalse
import assertk.assertions.isGreaterThan
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test

class BreathingTest {
    private companion object {
        const val STILL_DB = -60.0
        const val READINGS_PER_SECOND = SAMPLE_RATE.toDouble() / DOPPLER_HOP

        /** The direct path and still echoes, far louder than the chest. */
        const val STILL_ECHO = 1.0
        const val STILL_ANGLE = 0.4
        const val CHEST_ECHO = 0.05

        /** About 0.4 mm of chest travel each way. */
        const val BREATH_TURN = 0.3

        /** Moving air from a fan turns the whole echo, ten times further than the chest turns it. */
        const val FAN_TURN = 0.15
        const val FAN_SWAYS_PER_MINUTE = 12.0
    }

    @Test
    fun `a still room calibrates first and then measures`() {
        val stream = BreathStream(breathsPerMinute = 15.0)
        val detector = BreathingDetector()

        val readings = List(READINGS_PER_SECOND.toInt() * 3) { stream.read(detector) }

        assertThat(readings.first()).isInstanceOf<BreathReading.Calibrating>()
        assertThat(readings.last()).isInstanceOf<BreathReading.Measuring>()
    }

    @Test
    fun `steady breathing at 15 a minute reads 15`() {
        val reading = BreathStream(breathsPerMinute = 15.0).readFor(seconds = 45.0)

        assertThat(reading.breathsPerMinute).isNotNull().isCloseTo(15.0, 1.0)
        assertThat(reading.isRhythmUnclear).isFalse()
    }

    @Test
    fun `quick breathing at 40 a minute reads 40`() {
        val reading = BreathStream(breathsPerMinute = 40.0).readFor(seconds = 45.0)

        assertThat(reading.breathsPerMinute).isNotNull().isCloseTo(40.0, 1.0)
    }

    @Test
    fun `a fan swaying the whole echo does not outscore quicker breaths`() {
        val reading = BreathStream(breathsPerMinute = 40.0, fanTurn = FAN_TURN).readFor(seconds = 45.0)

        assertThat(reading.breathsPerMinute).isNotNull().isCloseTo(40.0, 1.0)
    }

    @Test
    fun `no rate shows before twenty seconds of breathing`() {
        val reading = BreathStream(breathsPerMinute = 15.0).readFor(seconds = 15.0)

        assertThat(reading.breathsPerMinute).isNull()
        assertThat(reading.isRhythmUnclear).isFalse()
    }

    @Test
    fun `a chest too faint to follow says so instead of guessing`() {
        val reading = BreathStream(breathsPerMinute = 15.0, chestEcho = 0.0).readFor(seconds = 45.0)

        assertThat(reading.breathsPerMinute).isNull()
        assertThat(reading.isRhythmUnclear).isTrue()
    }

    @Test
    fun `no breathing at all draws a nearly flat line and finds no rhythm`() {
        val reading = BreathStream(breathsPerMinute = null).readFor(seconds = 45.0)

        assertThat(reading.breathsPerMinute).isNull()
        assertThat(reading.chestLevel).isBetween(-0.2f, 0.2f)
    }

    @Test
    fun `a breath held at the top stays up for a few seconds`() {
        val stream = BreathStream(breathsPerMinute = 15.0, holdAfterSeconds = 41.0)
        val detector = BreathingDetector()
        val atHold = stream.readFor(seconds = 41.0, detector = detector)

        val heldFor3Seconds = stream.readFor(seconds = 3.0, detector = detector)

        assertThat(abs(atHold.chestLevel)).isGreaterThan(0.3f)
        assertThat(heldFor3Seconds.chestLevel / atHold.chestLevel).isGreaterThan(0.5f)
    }

    @Test
    fun `the chest level stays between minus one and one`() {
        val stream = BreathStream(breathsPerMinute = 15.0)
        val detector = BreathingDetector()

        val levels = List(READINGS_PER_SECOND.toInt() * 30) { stream.read(detector) }
            .filterIsInstance<BreathReading.Measuring>()
            .map { it.chestLevel }

        assertThat(levels.all { it in -1f..1f }).isTrue()
        assertThat(levels.max()).isCloseTo(levels.min() * -1, 0.3f)
    }

    @Test
    fun `moving clears the rate until the body settles and a new rhythm is heard`() {
        val stream = BreathStream(breathsPerMinute = 15.0)
        val detector = BreathingDetector()
        stream.readFor(seconds = 45.0, detector = detector)

        val moving = stream.readFor(seconds = 1.0, detector = detector, riseDb = 20.0)
        val settling = stream.readFor(seconds = 10.0, detector = detector)
        val settled = stream.readFor(seconds = 30.0, detector = detector)

        assertThat(moving.isMoving).isTrue()
        assertThat(moving.breathsPerMinute).isNull()
        assertThat(settling.isMoving).isFalse()
        assertThat(settling.breathsPerMinute).isNull()
        assertThat(settled.breathsPerMinute).isNotNull().isCloseTo(15.0, 1.0)
    }

    @Test
    fun `one stray reading does not throw the rhythm away`() {
        val stream = BreathStream(breathsPerMinute = 15.0)
        val detector = BreathingDetector()
        stream.readFor(seconds = 45.0, detector = detector)

        val bump = stream.readFor(seconds = 1 / READINGS_PER_SECOND, detector = detector, riseDb = 20.0)
        val after = stream.readFor(seconds = 1.0, detector = detector)

        assertThat(bump.isMoving).isFalse()
        assertThat(after.breathsPerMinute).isNotNull().isCloseTo(15.0, 1.0)
    }

    @Test
    fun `a lost tone counts as moving`() {
        val stream = BreathStream(breathsPerMinute = 15.0)
        val detector = BreathingDetector()
        stream.readFor(seconds = 30.0, detector = detector)

        val reading = stream.readFor(seconds = 1.0, detector = detector, toneClarityDb = 5.0)

        assertThat(reading.isToneClear).isFalse()
        assertThat(reading.isMoving).isTrue()
        assertThat(reading.breathsPerMinute).isNull()
    }

    @Test
    fun `the strongest rhythm of a steady swing is its own rate`() {
        val swing = List(READINGS_PER_SECOND.toInt() * 60) { i -> sin(2 * PI * 12.0 / 60 * i / READINGS_PER_SECOND) }

        assertThat(strongestRhythm(swing)?.perMinute).isNotNull().isCloseTo(12.0, 0.5)
    }

    @Test
    fun `a slow drift is not a rhythm`() {
        val drift = List(READINGS_PER_SECOND.toInt() * 60) { i -> i * 0.001 }

        assertThat(strongestRhythm(drift)).isNull()
    }

    @Test
    fun `nothing at all is not a rhythm`() {
        assertThat(strongestRhythm(List(READINGS_PER_SECOND.toInt() * 30) { 0.0 })).isNull()
    }

    /**
     * What a breathing chest in front of the device sends back, reading by reading: a loud still echo plus the
     * chest's small one turning with each breath, a little hiss and, with [fanTurn], a fan's moving air turning the
     * whole echo. A null [breathsPerMinute] holds the breath from the start; [holdAfterSeconds] holds it later.
     * Every other reading starts half a cycle on, as the real ones do.
     */
    private class BreathStream(
        private val breathsPerMinute: Double?,
        private val chestEcho: Double = CHEST_ECHO,
        private val holdAfterSeconds: Double = Double.MAX_VALUE,
        private val fanTurn: Double = 0.0
    ) {
        private val random = Random(seed = 7)
        private var index = 0

        fun read(detector: BreathingDetector, riseDb: Double = 0.0, toneClarityDb: Double = 40.0): BreathReading {
            val seconds = index / READINGS_PER_SECOND
            val breathSeconds = minOf(seconds, holdAfterSeconds)
            val breath = breathsPerMinute?.let { BREATH_TURN * sin(2 * PI * it / 60 * breathSeconds) } ?: 0.0
            val chestAngle = 1.0 + breath
            val fanAngle = fanTurn * sin(2 * PI * FAN_SWAYS_PER_MINUTE / 60 * seconds)
            val sign = if (index % 2 == 0) 1.0 else -1.0
            index++

            val stillReal = STILL_ECHO * cos(STILL_ANGLE) + chestEcho * cos(chestAngle)
            val stillImaginary = STILL_ECHO * sin(STILL_ANGLE) + chestEcho * sin(chestAngle)
            val real = stillReal * cos(fanAngle) - stillImaginary * sin(fanAngle) + hiss()
            val imaginary = stillReal * sin(fanAngle) + stillImaginary * cos(fanAngle) + hiss()
            val motion = Motion(
                towardDb = STILL_DB + riseDb,
                awayDb = STILL_DB + riseDb,
                speedMetersPerSecond = 0.0,
                toneClarityDb = toneClarityDb
            )
            return detector.read(motion, ToneEcho(real = sign * real, imaginary = sign * imaginary))
        }

        /** The last reading after [seconds], fed into [detector]. */
        fun readFor(
            seconds: Double,
            detector: BreathingDetector = BreathingDetector(),
            riseDb: Double = 0.0,
            toneClarityDb: Double = 40.0
        ): BreathReading.Measuring {
            val count = (seconds * READINGS_PER_SECOND).toInt().coerceAtLeast(1)
            val readings = List(count) { read(detector, riseDb, toneClarityDb) }
            return readings.last() as BreathReading.Measuring
        }

        private fun hiss(): Double = random.nextDouble(-1e-4, 1e-4)
    }
}
