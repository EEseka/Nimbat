package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isEqualTo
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
}
