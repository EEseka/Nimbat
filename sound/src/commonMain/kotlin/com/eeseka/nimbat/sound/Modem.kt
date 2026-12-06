package com.eeseka.nimbat.sound

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val SYMBOL_SIZE = 2_048 // ≈ 43 ms, one tone carrying 4 bits

private const val CHECK_BYTES = 16 // Repairs up to 8 wrong bytes

/** A Reed–Solomon codeword's 255 bytes, less the 2 CRC and the check bytes. */
const val MAX_MESSAGE_BYTES = 255 - 2 - CHECK_BYTES

/** Few, since every byte adds 85 ms to each ranging round. */
internal const val TAIL_BYTES = 2

private const val TAIL_CHECK_BYTES = 6 // Repairs up to 3 wrong bytes

internal const val TAIL_SIZE = (TAIL_BYTES + TAIL_CHECK_BYTES) * 2 * SYMBOL_SIZE

/** Longer and shallower than the ranging chirps, so the two are never confused. */
val MESSAGE_START = ChirpTemplate(NIMBAT_BAND_LOW_HZ, NIMBAT_BAND_HIGH_HZ, 0.2)

/** Low, since a false start that passes still fails the sync. */
const val MIN_START_CLARITY_DB = 12.0

/** Lets the start chirp's echoes die down. */
private const val GAP_SIZE = SYMBOL_SIZE

private const val TONES_PER_BANK = 16

/** ≈ 17,508 Hz, the first slot above 17.5 kHz. Tones sit on FFT slots, so each fits whole cycles in a symbol. */
private const val FIRST_SLOT = 747

private const val SLOT_STEP = 2 // ≈ 47 Hz, so 32 tones fit in 17.5–19.0 kHz

private const val TONES_FADE_SIZE = 960 // 20 ms

private const val GLIDE_SIZE = 480 // 10 ms

/** A chirp not followed by these is a false start. */
private val SYNC = byteArrayOf(0x5A, 0xC3.toByte())

/** Out of 4: one may be misheard, while noise passes about once in 1,000. */
private const val SYNC_NIBBLES_NEEDED = 3

/** Each half is decided by majority, so one misheard copy can't lose the message. */
private const val LENGTH_COPIES = 3

private const val HEADER_SYMBOLS = (2 + LENGTH_COPIES) * 2

/** [endsAt] is the sample just after it, where to look next. */
sealed interface Reception {
    val endsAt: Int

    class Message(val bytes: ByteArray, override val endsAt: Int) : Reception

    data class Garbled(override val endsAt: Int) : Reception
}

/** The start chirp, a gap, then two tones per byte of sync, length × 3, bytes, CRC and check bytes. */
fun transmit(bytes: ByteArray): FloatArray {
    require(bytes.size <= MAX_MESSAGE_BYTES) { "at most $MAX_MESSAGE_BYTES bytes, was ${bytes.size}" }
    val chirp = MESSAGE_START.wave
    val tones = tones(frame(bytes).toNibbles())
    val samples = FloatArray(chirp.size + GAP_SIZE + tones.size)
    chirp.copyInto(samples)
    tones.copyInto(samples, destinationOffset = chirp.size + GAP_SIZE)
    return samples
}

fun messageSamples(byteCount: Int): Int {
    val framedBytes = SYNC.size + LENGTH_COPIES + byteCount + 2 + CHECK_BYTES
    return MESSAGE_START.wave.size + GAP_SIZE + framedBytes * 2 * SYMBOL_SIZE
}

/** No start chirp, sync or length: a chirp pair marks where it starts. */
internal fun tail(bytes: ByteArray): FloatArray {
    require(bytes.size == TAIL_BYTES) { "a tail carries $TAIL_BYTES bytes, was ${bytes.size}" }
    return tones(reedSolomonEncode(bytes, TAIL_CHECK_BYTES).toNibbles())
}

internal fun readTail(recording: FloatArray, start: Int): ByteArray? {
    require(start >= 0 && start + TAIL_SIZE <= recording.size) { "the tail must lie inside the recording" }
    val heard = readNibbles(recording, start, TAIL_SIZE / SYMBOL_SIZE)
        .toBytes(fromSymbol = 0, count = TAIL_BYTES + TAIL_CHECK_BYTES)
    return reedSolomonDecode(heard, TAIL_CHECK_BYTES)?.copyOfRange(0, TAIL_BYTES)
}

/**
 * Banks alternate, so a short echo lands in the bank not being read.
 * Each tone slides into the next and only the run's ends fade: a jump or a dip every symbol is a burst people hear.
 */
private fun tones(nibbles: List<Int>): FloatArray {
    val frequencies = nibbles.mapIndexed { symbol, nibble ->
        slotFor(symbol, nibble).toDouble() * SAMPLE_RATE / SYMBOL_SIZE
    }
    val samples = FloatArray(frequencies.size * SYMBOL_SIZE)
    var angle = 0.0
    for (n in samples.indices) {
        samples[n] = sin(angle).toFloat()
        angle = (angle + 2 * PI * frequencyAt(frequencies, n) / SAMPLE_RATE) % (2 * PI)
    }
    fadeEdges(samples = samples, fadeSamples = TONES_FADE_SIZE)
    return samples
}

/** Centred on each boundary between symbols, along the Hann curve. */
private fun frequencyAt(frequencies: List<Double>, n: Int): Double {
    val symbol = n / SYMBOL_SIZE
    val intoSymbol = n % SYMBOL_SIZE
    val halfGlide = GLIDE_SIZE / 2
    return when {
        symbol > 0 && intoSymbol < halfGlide ->
            glide(frequencies[symbol - 1], frequencies[symbol], step = intoSymbol + halfGlide)
        symbol < frequencies.lastIndex && intoSymbol >= SYMBOL_SIZE - halfGlide ->
            glide(frequencies[symbol], frequencies[symbol + 1], step = intoSymbol - (SYMBOL_SIZE - halfGlide))
        else -> frequencies[symbol]
    }
}

private fun glide(fromHz: Double, toHz: Double, step: Int): Double =
    fromHz + (toHz - fromHz) * (0.5 - 0.5 * cos(PI * step / GLIDE_SIZE))

/** Positions count samples since it started listening. */
class MessageListener {
    private companion object {
        /** 1 s, plus a chirp shared with the last window. */
        val WINDOW = SAMPLE_RATE + MESSAGE_START.wave.size
    }

    private var samples = FloatArray(4 * SAMPLE_RATE)
    private var size = 0

    /** Samples dropped from the front of [samples] so far. */
    private var dropped = 0
    private var searchFrom = 0
    private val candidates = ArrayDeque<Int>()

    val isHearingMessage: Boolean
        get() = candidates.isNotEmpty()

    /** Past the sync and length: a rustle or a hand moving near the mic can pass for a start chirp, never this. */
    var isReceivingMessage = false
        private set

    fun hear(block: FloatArray): List<Reception> {
        append(block)
        val heard = mutableListOf<Reception>()
        isReceivingMessage = false
        while (candidates.isNotEmpty() || findInWindow()) {
            val start = candidates.first()
            when (val attempt = decodeFrom(samples, size, start - dropped)) {
                is Attempt.NeedsMore -> {
                    isReceivingMessage = attempt.isHeaderHeard
                    break
                }
                Attempt.FalseStart -> {
                    candidates.removeFirst()
                    if (candidates.isEmpty()) searchFrom = start + SYMBOL_SIZE
                }
                is Attempt.Done -> {
                    val reception = attempt.reception
                    val endsAt = reception.endsAt + dropped
                    heard += when (reception) {
                        is Reception.Message -> Reception.Message(reception.bytes, endsAt)
                        is Reception.Garbled -> Reception.Garbled(endsAt)
                    }
                    candidates.clear()
                    searchFrom = endsAt
                }
            }
        }
        dropBefore(candidates.firstOrNull() ?: searchFrom)
        return heard
    }

    /** False when out of audio. */
    private fun findInWindow(): Boolean {
        while (searchFrom - dropped + WINDOW <= size) {
            val from = searchFrom - dropped
            val starts = startsIn(samples.copyOfRange(from, from + WINDOW))
            if (starts.isNotEmpty()) {
                starts.forEach { candidates.addLast(searchFrom + it) }
                return true
            }
            searchFrom += WINDOW - MESSAGE_START.wave.size + 1
        }
        return false
    }

    private fun append(block: FloatArray) {
        if (size + block.size > samples.size) samples = samples.copyOf(maxOf(samples.size * 2, size + block.size))
        block.copyInto(samples, destinationOffset = size)
        size += block.size
    }

    private fun dropBefore(position: Int) {
        val count = (position - dropped).coerceIn(0, size)
        if (count < SAMPLE_RATE) return
        samples.copyInto(samples, destinationOffset = 0, startIndex = count, endIndex = size)
        size -= count
        dropped += count
    }
}

private sealed interface Attempt {
    data class NeedsMore(val isHeaderHeard: Boolean) : Attempt
    data object FalseStart : Attempt
    data class Done(val reception: Reception) : Attempt
}

/** Reads only the first [available] samples. */
private fun decodeFrom(recording: FloatArray, available: Int, start: Int): Attempt {
    val dataStart = start + MESSAGE_START.wave.size + GAP_SIZE
    fun symbolEnd(symbols: Int) = dataStart + symbols * SYMBOL_SIZE

    if (symbolEnd(HEADER_SYMBOLS) > available) return Attempt.NeedsMore(isHeaderHeard = false)
    if (!hasSync(recording, dataStart)) return Attempt.FalseStart
    val headerEnd = symbolEnd(HEADER_SYMBOLS)
    val length = readLength(recording, dataStart) ?: return Attempt.Done(Reception.Garbled(headerEnd))
    if (length > MAX_MESSAGE_BYTES) return Attempt.Done(Reception.Garbled(headerEnd))

    val protectedSize = length + 2 + CHECK_BYTES
    val endsAt = symbolEnd(HEADER_SYMBOLS + protectedSize * 2)
    if (endsAt > available) return Attempt.NeedsMore(isHeaderHeard = true)

    val heard = readNibbles(recording, dataStart, HEADER_SYMBOLS + protectedSize * 2)
        .toBytes(fromSymbol = HEADER_SYMBOLS, count = protectedSize)
    val repaired = reedSolomonDecode(heard, CHECK_BYTES) ?: return Attempt.Done(Reception.Garbled(endsAt))
    val message = repaired.copyOfRange(0, length)
    val sentCheck = ((repaired[length].toInt() and 0xFF) shl 8) or (repaired[length + 1].toInt() and 0xFF)
    val reception = if (crc16(byteArrayOf(length.toByte()) + message) == sentCheck) {
        Reception.Message(bytes = message, endsAt = endsAt)
    } else {
        Reception.Garbled(endsAt)
    }
    return Attempt.Done(reception)
}

/** CRC-16/CCITT: confirms a Reed–Solomon repair found the message that was sent. */
fun crc16(bytes: ByteArray): Int {
    var crc = 0xFFFF
    for (byte in bytes) {
        crc = crc xor ((byte.toInt() and 0xFF) shl 8)
        repeat(8) {
            crc = if ((crc and 0x8000) != 0) (crc shl 1) xor 0x1021 else crc shl 1
        }
        crc = crc and 0xFFFF
    }
    return crc
}

/** Sync, length copies, then the protected part. */
internal fun frame(bytes: ByteArray): ByteArray {
    val length = bytes.size.toByte()
    val check = crc16(byteArrayOf(length) + bytes)
    val protected = reedSolomonEncode(bytes + byteArrayOf((check shr 8).toByte(), check.toByte()), CHECK_BYTES)
    return SYNC + ByteArray(LENGTH_COPIES) { length } + protected
}

/** Lower bank for even symbols, upper for odd. */
internal fun slotFor(symbol: Int, nibble: Int): Int {
    val bank = symbol % 2
    return FIRST_SLOT + (bank * TONES_PER_BANK + nibble) * SLOT_STEP
}

/** First arrival and strongest, as an echo can outweigh the direct sound; the sync tells which. */
private fun startsIn(window: FloatArray): List<Int> {
    val finder = Finder(window, MESSAGE_START)
    val strongest = finder.find(bar = 1f) ?: return emptyList()
    if (strongest.clarityDb < MIN_START_CLARITY_DB) return emptyList()
    val first = finder.find() ?: return listOf(strongest.sample)
    return listOf(first.sample, strongest.sample).distinct()
}

private fun hasSync(recording: FloatArray, dataStart: Int): Boolean {
    val matches = SYNC.toNibbles().withIndex().count { (symbol, nibble) ->
        readNibble(recording, dataStart, symbol) == nibble
    }
    return matches >= SYNC_NIBBLES_NEEDED
}

private fun readLength(recording: FloatArray, dataStart: Int): Int? {
    val firstCopy = SYNC.size * 2
    fun majority(half: Int): Int? = List(LENGTH_COPIES) { copy ->
        readNibble(recording, dataStart, firstCopy + copy * 2 + half)
    }.groupingBy { it }.eachCount().entries.firstOrNull { it.value >= 2 }?.key

    val high = majority(0) ?: return null
    val low = majority(1) ?: return null
    return (high shl 4) or low
}

/** Takes out the room's echo, which lands two symbols later in the same bank. */
private fun readNibbles(recording: FloatArray, dataStart: Int, count: Int): IntArray {
    val powers = Array(count) { tonePowers(recording, dataStart, it) }
    val plain = IntArray(count) { symbol -> powers[symbol].indices.maxBy { powers[symbol][it] } }
    val echoShares = (2 until count)
        .filter { plain[it] != plain[it - 2] }
        .map { powers[it][plain[it - 2]] / powers[it - 2][plain[it - 2]] }
        .sorted()
    val echoShare = echoShares.getOrNull(echoShares.size / 2)?.coerceIn(0.0, 1.0) ?: return plain

    val decided = plain.copyOf()
    for (symbol in 2 until count) {
        val echoed = decided[symbol - 2]
        val echo = echoShare * powers[symbol - 2][echoed]
        decided[symbol] = powers[symbol].indices.maxBy { nibble ->
            powers[symbol][nibble] - if (nibble == echoed) echo else 0.0
        }
    }
    return decided
}

private fun ByteArray.toNibbles(): List<Int> = flatMap { byte ->
    val value = byte.toInt() and 0xFF
    listOf(value shr 4, value and 0xF)
}

private fun IntArray.toBytes(fromSymbol: Int, count: Int): ByteArray = ByteArray(count) {
    val symbol = fromSymbol + 2 * it
    ((this[symbol] shl 4) or this[symbol + 1]).toByte()
}

private fun readNibble(recording: FloatArray, dataStart: Int, symbol: Int): Int {
    val powers = tonePowers(recording, dataStart, symbol)
    return powers.indices.maxBy { powers[it] }
}

private fun tonePowers(recording: FloatArray, dataStart: Int, symbol: Int): DoubleArray {
    val offset = dataStart + symbol * SYMBOL_SIZE
    val re = DoubleArray(SYMBOL_SIZE) { recording[offset + it].toDouble() }
    val im = DoubleArray(SYMBOL_SIZE)
    fft(re, im)
    return DoubleArray(TONES_PER_BANK) { nibble ->
        val slot = slotFor(symbol, nibble)
        re[slot] * re[slot] + im[slot] * im[slot]
    }
}
