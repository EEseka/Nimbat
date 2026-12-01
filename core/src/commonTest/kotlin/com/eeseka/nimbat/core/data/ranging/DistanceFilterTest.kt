package com.eeseka.nimbat.core.data.ranging

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import kotlin.test.Test

class DistanceFilterTest {

    private val filter = DistanceFilter()

    @Test
    fun `the first reading is shown`() {
        filter.add(1.10)

        assertThat(filter.meters).isEqualTo(1.10)
    }

    @Test
    fun `still devices keep one shown distance`() {
        listOf(1.10, 1.12, 1.08, 1.13, 1.09, 1.11).forEach { filter.add(it) }

        assertThat(filter.meters).isEqualTo(1.10)
    }

    @Test
    fun `a single bounce is dropped`() {
        listOf(1.10, 1.10).forEach { filter.add(it) }

        val kept = filter.add(3.32)
        filter.add(1.10)

        assertThat(kept).isEmpty()
        assertThat(filter.meters).isEqualTo(1.10)
    }

    @Test
    fun `a move confirmed by the next reading is shown`() {
        listOf(1.10, 1.10).forEach { filter.add(it) }

        filter.add(2.20)
        val kept = filter.add(2.21)

        assertThat(kept).containsExactly(2.20, 2.21)
        assertThat(filter.meters).isEqualTo(2.20)
    }

    @Test
    fun `a change past the noise is shown`() {
        listOf(1.10, 1.10, 1.20, 1.20).forEach { filter.add(it) }

        assertThat(filter.meters).isEqualTo(1.20)
    }
}
