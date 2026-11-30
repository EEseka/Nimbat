package com.eeseka.nimbat.sound

/**
 * Samples per symbol: 2,048 ≈ 43 ms. Each symbol is one tone carrying 4 bits, so a byte takes two symbols
 * and the modem sends about 11.7 bytes a second.
 */
const val SYMBOL_SIZE = 2_048

/**
 * Check bytes added to every message: they repair up to 8 wrong bytes. Phone-to-laptop messages at 1 m measured
 * up to 7 wrong bytes after the echo is taken out.
 */
private const val CHECK_BYTES = 16

/** The most bytes one message can carry: a Reed–Solomon codeword holds 255, less the 2 CRC and the check bytes. */
const val MAX_MESSAGE_BYTES = 255 - 2 - CHECK_BYTES

/**
 * The chirp that announces a message. Four times longer and a third as steep as the ranging chirps, so the two
 * are never confused, and long enough to stand out when it arrives faint.
 */
val MESSAGE_START = ChirpTemplate(17_500.0, 19_500.0, 0.2)

/**
 * A laptop's chirp reached a phone 1 m away at 16–21 dB and noise alone reaches 14, so the bar sits low:
 * a false start that passes still fails the sync bytes.
 */
const val MIN_START_CLARITY_DB = 12.0

/** Silence between the start chirp and the first symbol, so the chirp's echoes die down first. */
private const val GAP_SIZE = SYMBOL_SIZE

private const val TONES_PER_BANK = 16

/**
 * The lowest tone's FFT slot: 750 × 23.4 Hz ≈ 17,578 Hz, above hearing. Tones sit exactly on slots, so each fits
 * whole cycles in a symbol and the FFT sees one clean tone.
 */
private const val FIRST_SLOT = 750

/**
 * Slots between neighbouring tones: 2 ≈ 47 Hz, so all 32 tones fit in 17.6–19.0 kHz. Phones and laptops play and
 * hear that range well; measured at 1 m, they lose 10–25 dB above 19 kHz.
 */
private const val SLOT_STEP = 2

/** Each symbol fades in and out over 240 samples (5 ms); a sudden jump to the next tone ticks audibly. */
private const val SYMBOL_FADE_SIZE = 240

/** Two fixed bytes right after the gap. A chirp not followed by them is a false start, skipped at once. */
private val SYNC = byteArrayOf(0x5A, 0xC3.toByte())

/** Sync nibbles that must match out of 4: one may be misheard, while noise passes only about once in 1,000. */
private const val SYNC_NIBBLES_NEEDED = 3

/** The length is sent 3 times and each half is decided by majority, so one misheard copy can't lose the message. */
private const val LENGTH_COPIES = 3

/** Symbols before the protected part: 2 sync bytes and the length copies, 2 symbols each. */
private const val HEADER_SYMBOLS = (2 + LENGTH_COPIES) * 2

/**
 * What a recording held after a start chirp: a [Message] that came through (repaired if needed), or something
 * [Garbled] beyond repair. [endsAt] is the sample just after it, where to look next.
 */
sealed interface Reception {
    val endsAt: Int

    class Message(val bytes: ByteArray, override val endsAt: Int) : Reception

    data class Garbled(override val endsAt: Int) : Reception
}

/**
 * The start chirp, a gap, then two tones per byte of sync, length × 3, bytes, CRC and check bytes. Banks alternate
 * per symbol, so a short echo lands where the listener isn't looking; [readNibbles] takes out longer ones.
 */
fun transmit(bytes: ByteArray): FloatArray {
    require(bytes.size <= MAX_MESSAGE_BYTES) { "at most $MAX_MESSAGE_BYTES bytes, was ${bytes.size}" }
    val nibbles = frame(bytes).toNibbles()
    val chirp = MESSAGE_START.wave
    val dataStart = chirp.size + GAP_SIZE
    val samples = FloatArray(dataStart + nibbles.size * SYMBOL_SIZE)
    chirp.copyInto(samples)

    nibbles.forEachIndexed { symbol, nibble ->
        val tone = loopingTone(cycles = slotFor(symbol, nibble), sampleCount = SYMBOL_SIZE)
        fadeEdges(samples = tone, fadeSamples = SYMBOL_FADE_SIZE)
        tone.copyInto(samples, destinationOffset = dataStart + symbol * SYMBOL_SIZE)
    }
    return samples
}

/**
 * Hears messages in a live mic stream, searching each sample once and keeping only the audio still needed.
 * Positions in what it returns count samples since it started listening.
 */
class MessageListener {
    private companion object {
        /** New audio searched for a start chirp at a time: 1 s, plus a chirp's length shared with the last window. */
        val WINDOW = SAMPLE_RATE + MESSAGE_START.wave.size
    }

    private var samples = FloatArray(4 * SAMPLE_RATE)
    private var size = 0

    /** How many samples were dropped from the front of [samples] so far. */
    private var dropped = 0
    private var searchFrom = 0
    private val candidates = ArrayDeque<Int>()

    /** A start chirp was heard and the rest of its message is still coming in. */
    val isHearingMessage: Boolean
        get() = candidates.isNotEmpty()

    fun hear(block: FloatArray): List<Reception> {
        append(block)
        val heard = mutableListOf<Reception>()
        while (candidates.isNotEmpty() || findInWindow()) {
            val start = candidates.first()
            when (val attempt = decodeFrom(samples, size, start - dropped)) {
                Attempt.NeedsMore -> break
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

    /** Searches full windows until one holds a clear chirp, queuing where it may start; false when out of audio. */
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

/** How far decoding a message from one start chirp got. */
private sealed interface Attempt {
    /** The recording ends before the message does. */
    data object NeedsMore : Attempt

    /** The chirp isn't followed by the sync bytes. */
    data object FalseStart : Attempt

    data class Done(val reception: Reception) : Attempt
}

/** Decodes the message whose start chirp begins at [start], reading only the first [available] samples. */
private fun decodeFrom(recording: FloatArray, available: Int, start: Int): Attempt {
    val dataStart = start + MESSAGE_START.wave.size + GAP_SIZE
    fun symbolEnd(symbols: Int) = dataStart + symbols * SYMBOL_SIZE

    if (symbolEnd(HEADER_SYMBOLS) > available) return Attempt.NeedsMore
    if (!hasSync(recording, dataStart)) return Attempt.FalseStart
    val headerEnd = symbolEnd(HEADER_SYMBOLS)
    val length = readLength(recording, dataStart) ?: return Attempt.Done(Reception.Garbled(headerEnd))
    if (length > MAX_MESSAGE_BYTES) return Attempt.Done(Reception.Garbled(headerEnd))

    val protectedSize = length + 2 + CHECK_BYTES
    val endsAt = symbolEnd(HEADER_SYMBOLS + protectedSize * 2)
    if (endsAt > available) return Attempt.NeedsMore

    val nibbles = readNibbles(recording, dataStart, HEADER_SYMBOLS + protectedSize * 2)
    val heard = ByteArray(protectedSize) {
        val symbol = HEADER_SYMBOLS + 2 * it
        ((nibbles[symbol] shl 4) or nibbles[symbol + 1]).toByte()
    }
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

/** CRC-16/CCITT of [bytes]; confirms a Reed–Solomon repair found the message that was sent. */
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

/** The bytes sent after the gap for [bytes]: sync, length copies, then the protected part. */
internal fun frame(bytes: ByteArray): ByteArray {
    val length = bytes.size.toByte()
    val check = crc16(byteArrayOf(length) + bytes)
    val protected = reedSolomonEncode(bytes + byteArrayOf((check shr 8).toByte(), check.toByte()), CHECK_BYTES)
    return SYNC + ByteArray(LENGTH_COPIES) { length } + protected
}

/** The FFT slot of the tone for [nibble] in symbol number [symbol]: lower bank for even symbols, upper for odd. */
internal fun slotFor(symbol: Int, nibble: Int): Int {
    val bank = symbol % 2
    return FIRST_SLOT + (bank * TONES_PER_BANK + nibble) * SLOT_STEP
}

/**
 * Where a clear chirp in [window] may start: the first arrival, then the strongest. An echo can outweigh the
 * direct sound, and the sync bytes tell which one the symbols line up with.
 */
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

/** The length the copies agree on, half by half, or null when all three disagree. */
private fun readLength(recording: FloatArray, dataStart: Int): Int? {
    val firstCopy = SYNC.size * 2
    fun majority(half: Int): Int? = List(LENGTH_COPIES) { copy ->
        readNibble(recording, dataStart, firstCopy + copy * 2 + half)
    }.groupingBy { it }.eachCount().entries.firstOrNull { it.value >= 2 }?.key

    val high = majority(0) ?: return null
    val low = majority(1) ?: return null
    return (high shl 4) or low
}

/**
 * The first [count] symbols' nibbles. A room echoes each tone back two symbols later, into the same bank, so this
 * measures that echo's typical share and subtracts it from the tone decided two back before picking the loudest.
 */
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

/** Splits each byte into two 4-bit values (nibbles), high first: 0x4B → 4, 11. */
private fun ByteArray.toNibbles(): List<Int> = flatMap { byte ->
    val value = byte.toInt() and 0xFF
    listOf(value shr 4, value and 0xF)
}

/** Which of its bank's 16 tones is loudest in symbol number [symbol]. */
private fun readNibble(recording: FloatArray, dataStart: Int, symbol: Int): Int {
    val powers = tonePowers(recording, dataStart, symbol)
    return powers.indices.maxBy { powers[it] }
}

/** Unmixes symbol number [symbol] and returns the power of each of its bank's 16 tones. */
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
