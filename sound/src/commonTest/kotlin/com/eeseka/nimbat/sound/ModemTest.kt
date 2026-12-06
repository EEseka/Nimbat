package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isBetween
import assertk.assertions.isCloseTo
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isInstanceOf
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFailsWith

class ModemTest {
    private companion object {
        const val CHIRP_SIZE = 9_600
        const val DATA_START = CHIRP_SIZE + SYMBOL_SIZE

        /** Sync (2) and length copies (3), 2 symbols each. */
        const val HEADER_SYMBOLS = 10
    }

    private val joinCode = "4821".encodeToByteArray()

    @Test
    fun `crc16 matches the standard check value`() {
        assertThat(crc16("123456789".encodeToByteArray())).isEqualTo(0x29B1)
    }

    @Test
    fun `a tail takes 16 symbols and reads back its bytes`() {
        val bytes = byteArrayOf(-2, 127)
        val sound = tail(bytes)

        assertThat(sound.size).isEqualTo(16 * SYMBOL_SIZE)
        assertThat(readTail(sound, start = 0)?.toList()).isEqualTo(bytes.toList())
    }

    @Test
    fun `a tail with three misheard bytes is repaired`() {
        val bytes = byteArrayOf(10, 20)
        val sound = tail(bytes)
        // Swap three symbols in different bytes for another tone in the same bank
        for (symbol in listOf(0, 7, 14)) {
            val wrong = loopingTone(cycles = slotFor(symbol, (symbol + 5) % 16), sampleCount = SYMBOL_SIZE)
            wrong.copyInto(sound, destinationOffset = symbol * SYMBOL_SIZE)
        }

        assertThat(readTail(sound, start = 0)?.toList()).isEqualTo(bytes.toList())
    }

    @Test
    fun `every tone is above hearing and below where speakers fade`() {
        val lowestHz = slotFor(0, 0).toDouble() * SAMPLE_RATE / SYMBOL_SIZE
        val highestHz = slotFor(1, 15).toDouble() * SAMPLE_RATE / SYMBOL_SIZE

        assertThat(lowestHz).isBetween(17_500.0, 18_000.0)
        assertThat(highestHz).isBetween(18_500.0, 19_100.0)
    }

    @Test
    fun `a 4 byte message takes 54 symbols after the chirp and gap`() {
        // header 10 + (4 bytes + 2 CRC + 16 check bytes) × 2
        assertThat(transmit(joinCode).size).isEqualTo(DATA_START + 54 * SYMBOL_SIZE)
    }

    @Test
    fun `the volume holds steady from one symbol to the next so the speaker can't buzz`() {
        val sound = transmit(joinCode)

        assertThat(sound[DATA_START]).isCloseTo(0f, 0.001f)
        assertThat(sound.last()).isCloseTo(0f, 0.01f)
        (1 until (sound.size - DATA_START) / SYMBOL_SIZE).forEach { boundary ->
            val at = DATA_START + boundary * SYMBOL_SIZE
            assertThat((at - 8 until at + 8).maxOf { abs(sound[it]) }).isGreaterThan(0.9f)
        }
    }

    @Test
    fun `a message comes through unchanged`() {
        val recording = silence(0.3) + transmit(joinCode) + silence(0.3)

        assertThat(receivedBytes(recording)).isEqualTo(joinCode.toList())
    }

    @Test
    fun `a quiet message comes through noise`() {
        val random = Random(3)
        val sound = silence(0.3) + transmit(joinCode).map { it * 0.2f }.toFloatArray() + silence(0.3)
        val recording = FloatArray(sound.size) { sound[it] + (random.nextFloat() * 2 - 1) * 0.1f }

        assertThat(receivedBytes(recording)).isEqualTo(joinCode.toList())
    }

    @Test
    fun `a message comes through a room's echo`() {
        // A wall bounce 10 ms later at 40% loudness
        val sound = silence(0.3) + transmit(joinCode) + silence(0.3)
        val recording = FloatArray(sound.size) { n -> sound[n] + if (n >= 480) 0.4f * sound[n - 480] else 0f }

        assertThat(receivedBytes(recording)).isEqualTo(joinCode.toList())
    }

    @Test
    fun `eight wrong tones in different bytes are repaired`() {
        val lead = silence(0.1)
        val sound = lead + transmit(joinCode) + silence(0.1)
        (0 until 8).forEach { sound.overwriteWithWrongTone(lead.size, HEADER_SYMBOLS + it * 6, joinCode) }

        assertThat(receivedBytes(sound)).isEqualTo(joinCode.toList())
    }

    @Test
    fun `wrong tones in more bytes than the check bytes can repair are caught as garbled`() {
        val lead = silence(0.1)
        val sound = lead + transmit(joinCode) + silence(0.1)
        (0 until 11).forEach { sound.overwriteWithWrongTone(lead.size, HEADER_SYMBOLS + it * 4, joinCode) }

        assertThat(MessageListener().hear(sound).single()).isInstanceOf(Reception.Garbled::class)
    }

    @Test
    fun `an echo louder than faded tones is taken out`() {
        // Every tone comes back 2 symbols and 300 samples later at 60%; 18 tones in different bytes arrive faded to 30%
        val delay = 2 * SYMBOL_SIZE + 300
        val message = "Emma's iPhone 4821".encodeToByteArray()
        val lead = silence(0.3)
        val sound = lead + transmit(message) + silence(0.5)
        val direct = sound.copyOf()
        (0 until 18).forEach { byte ->
            val from = lead.size + DATA_START + (HEADER_SYMBOLS + byte * 4) * SYMBOL_SIZE
            for (n in from until from + SYMBOL_SIZE) direct[n] *= 0.3f
        }
        val recording = FloatArray(sound.size) { n -> direct[n] + if (n >= delay) 0.6f * sound[n - delay] else 0f }

        assertThat(receivedBytes(recording)).isEqualTo(message.toList())
    }

    @Test
    fun `one misheard length copy is outvoted`() {
        val lead = silence(0.1)
        val sound = lead + transmit(joinCode) + silence(0.1)
        sound.overwriteWithWrongTone(lead.size, 6, joinCode)
        sound.overwriteWithWrongTone(lead.size, 9, joinCode)

        assertThat(receivedBytes(sound)).isEqualTo(joinCode.toList())
    }

    @Test
    fun `every byte value comes through`() {
        val everyByte = ByteArray(MAX_MESSAGE_BYTES) { it.toByte() }
        val recording = silence(0.1) + transmit(everyByte) + silence(0.1)

        assertThat(receivedBytes(recording)).isEqualTo(everyByte.toList())
    }

    @Test
    fun `an empty message comes through`() {
        val recording = silence(0.1) + transmit(ByteArray(0)) + silence(0.1)

        assertThat(receivedBytes(recording)).isEqualTo(emptyList<Byte>())
    }

    @Test
    fun `nothing is received from silence`() {
        assertThat(MessageListener().hear(silence(3.0))).isEmpty()
    }

    @Test
    fun `nothing is received from noise alone`() {
        val random = Random(5)
        val noise = FloatArray(sampleCountFor(3.0)) { (random.nextFloat() * 2 - 1) * 0.3f }

        assertThat(MessageListener().hear(noise)).isEmpty()
    }

    @Test
    fun `more than the most bytes is refused`() {
        assertFailsWith<IllegalArgumentException> { transmit(ByteArray(MAX_MESSAGE_BYTES + 1)) }
    }

    private fun silence(seconds: Double) = FloatArray(sampleCountFor(seconds))

    /** The bytes of the one message heard in [recording], or null when it was garbled. */
    private fun receivedBytes(recording: FloatArray): List<Byte>? =
        (MessageListener().hear(recording).single() as? Reception.Message)?.bytes?.toList()

    /** Replaces symbol [symbol] of the message starting at [messageStart] with a tone one step off the right one. */
    private fun FloatArray.overwriteWithWrongTone(messageStart: Int, symbol: Int, bytes: ByteArray) {
        val sent = frame(bytes).flatMap { listOf((it.toInt() and 0xFF) shr 4, it.toInt() and 0xF) }
        val wrong = (sent[symbol] + 1) % 16
        loopingTone(cycles = slotFor(symbol, wrong), sampleCount = SYMBOL_SIZE)
            .copyInto(this, destinationOffset = messageStart + DATA_START + symbol * SYMBOL_SIZE)
    }
}
