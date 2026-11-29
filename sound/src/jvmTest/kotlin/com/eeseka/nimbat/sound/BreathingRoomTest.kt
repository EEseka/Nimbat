package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.each
import assertk.assertions.isBetween
import assertk.assertions.isEmpty
import assertk.assertions.isNotNull
import assertk.assertions.isTrue
import kotlin.test.Test

/**
 * Real recordings of someone breathing in front of the device, with their breaths counted or paced:
 * - laptop on a desk: walking off and back, a minute of normal breathing (30), deep and quick breathing, arms moving
 *   and talking, with breath-holds between
 * - phone flat on a desk: two timed minutes (34 and 33), each after an arm wave and a breath-hold
 * - phone on a chair beside a fan, the person on the floor: a minute of 43 that only the echo's loudness shows
 * - phone on a desk beside a fan, breathing paced by a voice: one minute at 12 breaths, then one at 30
 */
class BreathingRoomTest {
    private companion object {
        const val READINGS_PER_SECOND = SAMPLE_RATE.toDouble() / DOPPLER_HOP

        const val LAPTOP = "/breathe-laptop.csv"
        const val LAPTOP_NORMAL_MINUTE_END = 110.0
        val LAPTOP_EMPTY_ROOM = 12.0..27.0
        val LAPTOP_STILL = listOf(LAPTOP_EMPTY_ROOM, 161.0..173.0, 203.0..213.0)
        val LAPTOP_ARMS = 214.0..230.0

        const val PHONE = "/breathe-phone.csv"
        const val PHONE_FIRST_MINUTE_END = 115.2
        const val PHONE_SECOND_MINUTE_END = 268.1
        val PHONE_STILL = listOf(42.0..52.0, 195.0..205.0)
        val PHONE_ARM_WAVES = listOf(22.5..26.0, 175.0..178.0)

        const val PHONE_CHAIR = "/breathe-phone-chair.csv"
        const val PHONE_CHAIR_COUNT = 43.0
        val PHONE_CHAIR_LAST_HALF_MINUTE = 54.7..84.7

        const val PHONE_PACED = "/breathe-phone-paced.csv"

        /** Each paced minute's second half, stopping short of a hand reaching out between them. */
        val PACED_SLOW_HALF_MINUTE = 50.0..80.0
        val PACED_QUICK_HALF_MINUTE = 112.7..142.7
    }

    @Test
    fun `a minute of normal breathing on the laptop reads within two of the count`() {
        val reading = readingAt(LAPTOP, LAPTOP_NORMAL_MINUTE_END)

        assertThat(reading.breathsPerMinute).isNotNull().isBetween(28.0, 32.0)
    }

    @Test
    fun `both timed minutes on the phone read within two of the count`() {
        assertThat(readingAt(PHONE, PHONE_FIRST_MINUTE_END).breathsPerMinute).isNotNull().isBetween(32.0, 36.0)
        assertThat(readingAt(PHONE, PHONE_SECOND_MINUTE_END).breathsPerMinute).isNotNull().isBetween(31.0, 35.0)
    }

    @Test
    fun `beside a fan the phone on a chair reads within a tenth of the count for the last half minute`() {
        assertThat(ratesDuring(PHONE_CHAIR, PHONE_CHAIR_LAST_HALF_MINUTE))
            .each { it.isNotNull().isBetween(PHONE_CHAIR_COUNT * 0.9, PHONE_CHAIR_COUNT * 1.1) }
    }

    @Test
    fun `breathing paced at 12 and then 30 a minute reads each pace and never twice it`() {
        assertThat(ratesDuring(PHONE_PACED, PACED_SLOW_HALF_MINUTE)).each { it.isNotNull().isBetween(10.8, 13.2) }
        assertThat(ratesDuring(PHONE_PACED, PACED_QUICK_HALF_MINUTE)).each { it.isNotNull().isBetween(27.0, 33.0) }
    }

    @Test
    fun `an empty room finds no breathing`() {
        val rates = measuring(LAPTOP)
            .filter { (second, _) -> second in LAPTOP_EMPTY_ROOM }
            .mapNotNull { (_, reading) -> reading.breathsPerMinute }

        assertThat(rates).isEmpty()
    }

    @Test
    fun `sitting still or holding a breath never counts as moving`() {
        assertThat(movingSeconds(LAPTOP, LAPTOP_STILL)).isEmpty()
        assertThat(movingSeconds(PHONE, PHONE_STILL)).isEmpty()
    }

    @Test
    fun `moving the arms counts as moving`() {
        assertThat(movingSeconds(LAPTOP, listOf(LAPTOP_ARMS)).isNotEmpty()).isTrue()
        PHONE_ARM_WAVES.forEach { wave ->
            assertThat(movingSeconds(PHONE, listOf(wave)).isNotEmpty()).isTrue()
        }
    }

    private fun readingAt(recording: String, second: Double): BreathReading.Measuring =
        measuring(recording).last { (at, _) -> at <= second }.second

    private fun ratesDuring(recording: String, stretch: ClosedFloatingPointRange<Double>): List<Double?> =
        measuring(recording)
            .filter { (second, _) -> second in stretch }
            .map { (_, reading) -> reading.breathsPerMinute }

    private fun movingSeconds(recording: String, stretches: List<ClosedFloatingPointRange<Double>>): List<Double> =
        measuring(recording)
            .filter { (second, reading) -> reading.isMoving && stretches.any { second in it } }
            .map { (second, _) -> second }

    private fun measuring(recording: String): List<Pair<Double, BreathReading.Measuring>> {
        val detector = BreathingDetector()
        return readings(recording).mapIndexedNotNull { index, (motion, echo) ->
            (detector.read(motion, echo) as? BreathReading.Measuring)?.let { index / READINGS_PER_SECOND to it }
        }
    }

    private fun readings(recording: String): List<Pair<Motion, ToneEcho>> =
        checkNotNull(javaClass.getResource(recording)).readText()
            .lines()
            .drop(1)
            .filter { it.isNotBlank() }
            .map { line ->
                val (real, imaginary, towardDb, awayDb, clarity) = line.split(",").map { it.toDouble() }
                Motion(towardDb, awayDb, speedMetersPerSecond = 0.0, toneClarityDb = clarity) to
                    ToneEcho(real, imaginary)
            }
}
