package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlin.test.Test

class LoudnessTest {
    private companion object {
        const val CLEAR_DB = 35.0
        const val HISS_DB = 5.0
    }

    private val detector = LoudnessDetector()

    @Test
    fun `a single jumpy reading doesn't move the level`() {
        repeat(20) { detector.read(ToneLevel(levelDb = -10.0, clarityDb = CLEAR_DB)) }
        detector.read(ToneLevel(levelDb = -40.0, clarityDb = CLEAR_DB))
        val reading = detector.read(ToneLevel(levelDb = -10.0, clarityDb = CLEAR_DB))

        assertThat(reading.levelDb).isEqualTo(-10.0)
    }

    @Test
    fun `a lasting change is followed within two seconds`() {
        repeat(readingsFor(seconds = 2.0)) { detector.read(ToneLevel(levelDb = -10.0, clarityDb = CLEAR_DB)) }
        repeat(readingsFor(seconds = 2.0) - 1) { detector.read(ToneLevel(levelDb = -20.0, clarityDb = CLEAR_DB)) }
        val reading = detector.read(ToneLevel(levelDb = -20.0, clarityDb = CLEAR_DB))

        assertThat(reading.levelDb).isEqualTo(-20.0)
    }

    @Test
    fun `a second of hiss loses the tone and hiss never sets the level`() {
        repeat(10) { detector.read(ToneLevel(levelDb = -10.0, clarityDb = CLEAR_DB)) }
        val readings = List(readingsFor(seconds = 1.0)) {
            detector.read(ToneLevel(levelDb = -60.0, clarityDb = HISS_DB))
        }

        assertThat(readings.last().isHeard).isFalse()
        assertThat(readings.last().levelDb).isEqualTo(-10.0)
    }

    @Test
    fun `silence before the tone first starts isn't a loss until the grace runs out`() {
        val early = List(readingsFor(seconds = 14.0)) { detector.read(ToneLevel(levelDb = -60.0, clarityDb = HISS_DB)) }
        val late = List(readingsFor(seconds = 2.0)) { detector.read(ToneLevel(levelDb = -60.0, clarityDb = HISS_DB)) }

        assertThat(early.all { it.isHeard && it.levelDb == null }).isTrue()
        assertThat(late.last().isHeard).isFalse()
    }

    @Test
    fun `a clear tone is heard`() {
        val reading = detector.read(ToneLevel(levelDb = -10.0, clarityDb = CLEAR_DB))

        assertThat(reading.isHeard).isTrue()
    }
}
