package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.each
import assertk.assertions.isBetween
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isLessThan
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isZero
import kotlin.test.Test

class SpectrogramTest {

    @Test
    fun `silence is dark with no loudest pitch`() {
        val column = spectrumColumn(FloatArray(DOPPLER_BLOCK_SIZE))

        assertThat(column.levels.size).isEqualTo(SPECTROGRAM_ROWS)
        assertThat(column.levels).each { it.isZero() }
        assertThat(column.loudest).isNull()
    }

    @Test
    fun `the doppler tone lights its own row and nothing far from it`() {
        val column = spectrumColumn(atVolume(dopplerTone(), 0.1f))
        val toneRow = (DOPPLER_CARRIER_HZ / HIGHEST_PITCH_HZ * SPECTROGRAM_ROWS).toInt()

        assertThat(column.levels[toneRow]).isGreaterThan(0.8f)
        assertThat(column.levels[toneRow - 10]).isLessThan(0.1f)
        assertThat(column.loudest?.hertz).isNotNull().isCloseTo(DOPPLER_CARRIER_HZ, 12.0)
    }

    @Test
    fun `rumble under 50 Hz is never named the loudest pitch`() {
        val rumble = tone(frequencyHz = 30.0, durationSeconds = 0.2).copyOf(DOPPLER_BLOCK_SIZE)
        val voice = atVolume(tone(frequencyHz = 300.0, durationSeconds = 0.2).copyOf(DOPPLER_BLOCK_SIZE), 0.05f)
        val column = spectrumColumn(FloatArray(DOPPLER_BLOCK_SIZE) { rumble[it] + voice[it] })

        assertThat(column.loudest?.hertz).isNotNull().isCloseTo(300.0, 12.0)
    }

    @Test
    fun `a low hum sits near the bottom`() {
        val hum = tone(frequencyHz = 1_000.0, durationSeconds = 0.2).copyOf(DOPPLER_BLOCK_SIZE)
        val column = spectrumColumn(atVolume(hum, 0.1f))
        val loudestRow = column.levels.indices.maxBy { column.levels[it] }

        assertThat(loudestRow).isEqualTo(5)
        assertThat(column.loudest?.hertz).isNotNull().isCloseTo(1_000.0, 12.0)
    }

    @Test
    fun `heights follow pitch up to the nyquist limit`() {
        assertThat(spectrogramHeightFor(0.0)).isEqualTo(0f)
        assertThat(spectrogramHeightFor(12_000.0)).isEqualTo(0.5f)
        assertThat(spectrogramHeightFor(30_000.0)).isEqualTo(1f)
    }

    @Test
    fun `the band holds Wave's tone and every data tone`() {
        val toneHz = spectrumColumn(dopplerTone()).loudest?.hertz
        val dataHz = listOf(slotFor(symbol = 0, nibble = 0), slotFor(symbol = 1, nibble = 15))
            .map { it * SAMPLE_RATE.toDouble() / SYMBOL_SIZE }

        assertThat(toneHz).isNotNull().isBetween(NIMBAT_BAND_LOW_HZ, NIMBAT_BAND_HIGH_HZ)
        assertThat(dataHz).each { it.isBetween(NIMBAT_BAND_LOW_HZ, NIMBAT_BAND_HIGH_HZ) }
    }
}
