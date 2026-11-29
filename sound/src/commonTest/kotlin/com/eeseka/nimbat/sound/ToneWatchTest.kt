package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlin.test.Test

class ToneWatchTest {
    private companion object {
        const val READINGS_PER_SECOND = 23
    }

    @Test
    fun `a click of one or two readings never loses the tone`() {
        val watch = ToneWatch()

        val heard = List(READINGS_PER_SECOND * 3) { i -> watch.isHeardAfter(isToneClear = i % 10 > 1) }

        assertThat(heard.all { it }).isTrue()
    }

    @Test
    fun `a covered speaker loses the tone within a second`() {
        val watch = ToneWatch()
        repeat(READINGS_PER_SECOND) { watch.isHeardAfter(isToneClear = true) }

        val heard = List(READINGS_PER_SECOND) { watch.isHeardAfter(isToneClear = false) }

        assertThat(heard.last()).isFalse()
    }

    @Test
    fun `a lost tone comes back once the second is mostly clear again`() {
        val watch = ToneWatch()
        repeat(READINGS_PER_SECOND) { watch.isHeardAfter(isToneClear = false) }

        val heard = List(READINGS_PER_SECOND) { watch.isHeardAfter(isToneClear = true) }

        assertThat(heard.last()).isTrue()
    }

    @Test
    fun `a tone hovering at the pass mark does not flicker once lost`() {
        val watch = ToneWatch()
        repeat(READINGS_PER_SECOND) { watch.isHeardAfter(isToneClear = false) }

        val heard = List(READINGS_PER_SECOND * 3) { i -> watch.isHeardAfter(isToneClear = i % 2 == 0) }

        assertThat(heard.none { it }).isTrue()
    }
}
