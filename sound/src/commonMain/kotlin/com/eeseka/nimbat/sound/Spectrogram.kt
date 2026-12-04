package com.eeseka.nimbat.sound

import kotlin.math.ceil
import kotlin.math.sqrt

const val SPECTROGRAM_ROWS = 128

const val SPECTROGRAM_HISTORY_COLUMNS = 256 // ≈ 11 s

/** The highest pitch a recording can hold: half the sample rate (the Nyquist limit). */
const val HIGHEST_PITCH_HZ = SAMPLE_RATE / 2.0

private const val SLOTS_PER_ROW = DOPPLER_BLOCK_SIZE / 2 / SPECTROGRAM_ROWS // 16 slots ≈ 188 Hz

/** Below ≈ 23 Hz is rumble and the mic's own drift, not a pitch anyone made. */
private const val LOWEST_PITCH_SLOT = 2

/** A full-scale tone fills its Hann-faded slot to a quarter of the block. */
private const val FULL_SCALE_AMPLITUDE = DOPPLER_BLOCK_SIZE / 4.0

private const val QUIETEST_DB = -110.0
private const val LOUDEST_DB = -30.0

/** Quieter than this, the loudest slot is just the room's hiss. */
private const val LOUDEST_PITCH_MIN_DB = -70.0

/** Below this, the loudest slot is rumble or the mic's drift leaking up, which would read as 0 kHz. */
private const val LOUDEST_PITCH_MIN_HZ = 50.0

/**
 * One slice of a spectrogram. [levels] runs from the lowest pitch row to the highest, each from 0 (silence) to 1
 * (very loud). [loudest] is the strongest pitch heard, or null when nothing stands out from the hiss.
 */
data class SpectrumColumn(val levels: List<Float>, val loudest: HeardPitch?)

/** [decibels] is how loud, below full scale, so the loudest of several columns can be picked. */
data class HeardPitch(val hertz: Double, val decibels: Double)

fun spectrumColumn(block: FloatArray): SpectrumColumn {
    val (re, im) = hannSpectrum(block)
    val power = DoubleArray(DOPPLER_BLOCK_SIZE / 2) {
        if (it < LOWEST_PITCH_SLOT) 0.0 else re[it] * re[it] + im[it] * im[it]
    }

    // The loudest slot of each row, so a thin tone stays bright instead of being averaged away
    val levels = List(SPECTROGRAM_ROWS) { row ->
        val rowPower = (row * SLOTS_PER_ROW until (row + 1) * SLOTS_PER_ROW).maxOf { power[it] }
        ((fullScaleDb(rowPower) - QUIETEST_DB) / (LOUDEST_DB - QUIETEST_DB)).toFloat().coerceIn(0f, 1f)
    }

    val loudestSlot = (ceil(LOUDEST_PITCH_MIN_HZ / SLOT_HZ).toInt() until power.size).maxBy { power[it] }
    val loudest = HeardPitch(hertz = loudestSlot * SLOT_HZ, decibels = fullScaleDb(power[loudestSlot]))
        .takeIf { it.decibels >= LOUDEST_PITCH_MIN_DB }

    return SpectrumColumn(levels = levels, loudest = loudest)
}

fun spectrogramHeightFor(frequencyHz: Double): Float = (frequencyHz / HIGHEST_PITCH_HZ).toFloat().coerceIn(0f, 1f)

private fun fullScaleDb(power: Double): Double =
    decibels(sqrt(power.coerceAtLeast(SILENT_POWER)) / FULL_SCALE_AMPLITUDE)
