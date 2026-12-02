package com.eeseka.nimbat.find_it.presentation.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class HeatColorTest {

    private val stops = listOf(0f to Color.Blue, 0.5f to Color.Magenta, 1f to Color.Red)

    @Test
    fun `no heat is the coldest colour`() {
        assertThat(heatColor(0f, stops)).isEqualTo(Color.Blue)
    }

    @Test
    fun `full heat is the hottest colour`() {
        assertThat(heatColor(1f, stops)).isEqualTo(Color.Red)
    }

    @Test
    fun `between two stops the colours blend`() {
        assertThat(heatColor(0.25f, stops)).isEqualTo(lerp(Color.Blue, Color.Magenta, 0.5f))
    }
}
