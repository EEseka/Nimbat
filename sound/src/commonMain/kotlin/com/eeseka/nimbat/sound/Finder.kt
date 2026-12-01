package com.eeseka.nimbat.sound

import kotlin.math.abs
import kotlin.math.sqrt

/** Catches a direct sound at a third of its echo. */
const val ARRIVAL_BAR = 0.3f

/** [twin] is the same chirp a quarter cycle ahead. */
class ChirpTemplate(startHz: Double, endHz: Double, durationSeconds: Double) {
    internal val wave = chirp(startHz, endHz, durationSeconds)
    internal val twin = chirpTwin(startHz, endHz, durationSeconds)

    /** A live search asks for the same size every step. */
    private var tones: Pair<Spectrum, Spectrum>? = null

    internal fun tonesAt(n: Int): Pair<Spectrum, Spectrum> =
        tones?.takeIf { it.first.n == n } ?: (Spectrum(wave, n) to Spectrum(twin, n)).also { tones = it }
}

/** [clarityDb] is how far the spike stands above the typical score. */
data class Hit(val sample: Int, val clarityDb: Double)

/** Scores every position once, so [find] can be called again further on. */
class Finder internal constructor(recording: Spectrum, template: ChirpTemplate) {

    constructor(recording: FloatArray, template: ChirpTemplate) : this(Spectrum(recording), template)

    private val tones = template.tonesAt(recording.n)

    /** Wiggles + and − at the chirp's frequency. */
    private val raw = crossCorrelate(recording, tones.first)

    /** √(raw² + twin²): [raw] without the wiggle. */
    private val outline: FloatArray = crossCorrelate(recording, tones.second).let { twin ->
        FloatArray(raw.size) { sqrt(raw[it] * raw[it] + twin[it] * twin[it]) }
    }

    /** The first spike reaching [bar] × the biggest; clarity is judged against every score from [from] on. */
    fun find(from: Int = 0, bar: Float = ARRIVAL_BAR, until: Int = Int.MAX_VALUE): Hit? {
        require(bar > 0f && bar <= 1f) { "bar must be between 0 and 1, was $bar" }
        val range = positions(from, until)
        val top = firstSpikeTop(range, bar) ?: return null
        return Hit(sample = pinToWiggle(top), clarityDb = clarityDb(top, range.first))
    }

    internal fun peakBetween(from: Int, until: Int): Int? = positions(from, until).maxByOrNull { outline[it] }

    internal fun heightBetween(from: Int, until: Int): Float =
        positions(from, until).maxOfOrNull { outline[it] } ?: 0f

    private fun positions(from: Int, until: Int): IntRange =
        from.coerceAtLeast(0) until until.coerceAtMost(outline.size)

    private fun firstSpikeTop(range: IntRange, bar: Float): Int? {
        if (range.isEmpty()) return null
        val biggest = range.maxOf { outline[it] }
        if (biggest == 0f) return null
        val threshold = bar * biggest

        var i = range.first { outline[it] >= threshold }
        var top = i
        while (i <= range.last && outline[i] >= threshold) {
            if (outline[i] > outline[top]) top = i
            i++
        }
        return top
    }

    /** A wiggle repeats about every 2.5 samples, so ±2 holds one; abs() as a mic can flip the wave. */
    private fun pinToWiggle(top: Int): Int =
        (maxOf(0, top - 2)..minOf(raw.lastIndex, top + 2)).maxBy { abs(raw[it]) }

    /** Over the median score; infinite over silence. */
    private fun clarityDb(top: Int, start: Int): Double {
        val sorted = outline.copyOfRange(start, outline.size).apply { sort() }
        val typical = sorted[sorted.size / 2]
        if (typical == 0f) return Double.POSITIVE_INFINITY
        return decibels((outline[top] / typical).toDouble())
    }
}
