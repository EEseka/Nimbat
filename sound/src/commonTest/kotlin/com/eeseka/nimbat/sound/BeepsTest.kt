package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import assertk.assertions.isLessThan
import kotlin.math.abs
import kotlin.test.Test

class BeepsTest {

    @Test
    fun `a tick is short`() {
        assertThat(tickBeep().size).isEqualTo(sampleCountFor(0.04))
    }

    @Test
    fun `the spotted beep is three notes long`() {
        assertThat(spottedBeep().size).isEqualTo(sampleCountFor(0.08) * 3 + sampleCountFor(0.04) * 2)
    }

    @Test
    fun `a hearing beep plays at full volume like Nimbat's own tones`() {
        val beep = hearingBeep(frequencyHz = 12_000.0)

        assertThat(beep.size).isEqualTo(sampleCountFor(HEARING_BEEP_SECONDS))
        assertThat(beep.maxOf { abs(it) }).isCloseTo(1f, 0.01f)
    }

    @Test
    fun `a hearing beep starts and ends gently so it can't tick`() {
        val beep = hearingBeep(frequencyHz = 20_000.0)
        val firstTenMs = sampleCountFor(0.01)

        assertThat((0 until firstTenMs).maxOf { abs(beep[it]) }).isLessThan(0.1f)
        assertThat((beep.size - firstTenMs until beep.size).maxOf { abs(beep[it]) }).isLessThan(0.1f)
    }
}
