package com.eeseka.nimbat.sound

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Slide-multiply-add at every position, done with the FFT: the same answer as sliding, far less work. */
internal fun crossCorrelate(recording: FloatArray, template: FloatArray): FloatArray {
    if (template.isEmpty() || recording.size < template.size) return FloatArray(0)
    val spectrum = Spectrum(recording)
    return crossCorrelate(spectrum, Spectrum(template, n = spectrum.n))
}

/** The FFT treats samples as a loop; [n] of at least the recording keeps scores clear of the wrap. */
internal class Spectrum(samples: FloatArray, val n: Int = nextPowerOfTwo(samples.size)) {
    val sampleCount = samples.size
    val re = DoubleArray(n) { if (it < samples.size) samples[it].toDouble() else 0.0 }
    val im = DoubleArray(n)

    init {
        fft(re, im)
    }
}

internal fun crossCorrelate(recording: Spectrum, template: Spectrum): FloatArray {
    require(recording.n == template.n) { "both must be unmixed at the same size" }
    val positions = recording.sampleCount - template.sampleCount + 1
    if (positions <= 0) return FloatArray(0)
    val n = recording.n
    val re = DoubleArray(n)
    val im = DoubleArray(n)

    // Flipped, or the template would slide backwards
    for (k in 0 until n) {
        re[k] = recording.re[k] * template.re[k] + recording.im[k] * template.im[k]
        im[k] = recording.im[k] * template.re[k] - recording.re[k] * template.im[k]
    }

    fft(re, im, inverse = true)
    return FloatArray(positions) { (re[it] / n).toFloat() }
}

/** In place; [inverse] leaves every value n times too big. */
internal fun fft(re: DoubleArray, im: DoubleArray, inverse: Boolean = false) {
    val n = re.size
    require(im.size == n) { "re and im must be the same size" }
    require(n > 0 && n and (n - 1) == 0) { "FFT size must be a power of two, was $n" }
    if (n == 1) return

    reorderByReversedBits(re, im)

    var size = 2
    while (size <= n) {
        val half = size / 2
        val stepAngle = (if (inverse) 2.0 else -2.0) * PI / size
        val cosTable = DoubleArray(half) { cos(stepAngle * it) }
        val sinTable = DoubleArray(half) { sin(stepAngle * it) }
        for (start in 0 until n step size) {
            for (k in 0 until half) {
                val a = start + k
                val b = a + half
                val turnedRe = re[b] * cosTable[k] - im[b] * sinTable[k]
                val turnedIm = re[b] * sinTable[k] + im[b] * cosTable[k]
                re[b] = re[a] - turnedRe
                im[b] = im[a] - turnedIm
                re[a] += turnedRe
                im[a] += turnedIm
            }
        }
        size *= 2
    }
}

/** 001 ↔ 100: lines up what the FFT combines. */
private fun reorderByReversedBits(re: DoubleArray, im: DoubleArray) {
    val bits = re.size.countTrailingZeroBits()
    for (i in re.indices) {
        val j = reverseBits(i, bits)
        if (i < j) {
            re[i] = re[j].also { re[j] = re[i] }
            im[i] = im[j].also { im[j] = im[i] }
        }
    }
}

private fun reverseBits(value: Int, bits: Int): Int {
    var remaining = value
    var reversed = 0
    repeat(bits) {
        reversed = (reversed shl 1) or (remaining and 1)
        remaining = remaining shr 1
    }
    return reversed
}

internal fun nextPowerOfTwo(atLeast: Int): Int {
    var n = 1
    while (n < atLeast) n *= 2
    return n
}
