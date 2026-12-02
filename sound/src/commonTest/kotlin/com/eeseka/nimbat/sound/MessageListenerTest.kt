package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlin.random.Random
import kotlin.test.Test

class MessageListenerTest {

    private val ping = "JOIN 4821 Emma's iPhone".encodeToByteArray()
    private val reply = "WELCOME Kitchen Mac".encodeToByteArray()

    @Test
    fun `a message heard in uneven mic blocks comes through once`() {
        val recording = silence(0.4) + transmit(ping) + silence(1.5)

        val heard = listenTo(recording, Random(1))

        assertThat(heard.messages()).isEqualTo(listOf(ping.toList()))
    }

    @Test
    fun `it ends where the message ends counting from when listening started`() {
        val lead = silence(2.3)
        val recording = lead + transmit(ping) + silence(1.5)

        val heard = listenTo(recording, Random(2)).single()

        assertThat(heard.endsAt).isEqualTo(lead.size + transmit(ping).size)
    }

    @Test
    fun `a start chirp across two search windows is still found`() {
        // The first window ends at 1 s plus a chirp; starting half a chirp before that splits it across the edge
        val lead = FloatArray(SAMPLE_RATE + MESSAGE_START.wave.size / 2)
        val recording = lead + transmit(ping) + silence(1.5)

        assertThat(listenTo(recording, Random(3)).messages()).isEqualTo(listOf(ping.toList()))
    }

    @Test
    fun `its own message and a quick reply are both heard in order`() {
        val recording = silence(0.5) + transmit(ping) + silence(0.3) + transmit(reply) + silence(1.5)

        assertThat(listenTo(recording, Random(4)).messages()).isEqualTo(listOf(ping.toList(), reply.toList()))
    }

    @Test
    fun `a lone start chirp is skipped`() {
        val recording = silence(0.5) + MESSAGE_START.wave + silence(0.8) + transmit(reply) + silence(1.5)

        assertThat(listenTo(recording, Random(5)).messages()).isEqualTo(listOf(reply.toList()))
    }

    @Test
    fun `a garbled message is reported and the reply after it still comes through`() {
        val random = Random(8)
        val garbled = transmit(ping)
        val dataStart = MESSAGE_START.wave.size + SYMBOL_SIZE
        for (n in dataStart + 10 * SYMBOL_SIZE until garbled.size) garbled[n] = random.nextFloat() * 2 - 1
        val recording = silence(0.5) + garbled + silence(0.3) + transmit(reply) + silence(1.5)

        val heard = listenTo(recording, random)

        assertThat(heard.map { it::class }).isEqualTo(listOf(Reception.Garbled::class, Reception.Message::class))
        assertThat(heard.drop(1).messages()).isEqualTo(listOf(reply.toList()))
    }

    @Test
    fun `it is hearing a message from its start chirp until the message comes through`() {
        val message = transmit(ping)
        val listener = MessageListener()

        listener.hear(silence(0.5) + message.copyOf(message.size / 2))
        val isHearingHalfway = listener.isHearingMessage
        listener.hear(message.copyOfRange(message.size / 2, message.size) + silence(1.5))

        assertThat(isHearingHalfway).isTrue()
        assertThat(listener.isHearingMessage).isFalse()
    }

    @Test
    fun `silence is not hearing a message`() {
        val listener = MessageListener()

        listener.hear(silence(3.0))

        assertThat(listener.isHearingMessage).isFalse()
    }

    @Test
    fun `it is receiving a message until the message comes through`() {
        val message = transmit(ping)
        val listener = MessageListener()

        listener.hear(silence(0.5) + message.copyOf(message.size - SYMBOL_SIZE))
        val isReceivingNearEnd = listener.isReceivingMessage
        listener.hear(message.copyOfRange(message.size - SYMBOL_SIZE, message.size) + silence(1.5))

        assertThat(isReceivingNearEnd).isTrue()
        assertThat(listener.isReceivingMessage).isFalse()
    }

    @Test
    fun `a click is never taken for a message coming in`() {
        val random = Random(8)
        val listener = MessageListener()
        var wasReceiving = false

        repeat(20) {
            val click = FloatArray(SYMBOL_SIZE) { (random.nextFloat() * 2 - 1) * if (it < 200) 0.9f else 0.02f }
            listener.hear(silence(0.3) + click)
            wasReceiving = wasReceiving || listener.isReceivingMessage
        }
        listener.hear(silence(1.5))

        assertThat(wasReceiving).isFalse()
    }

    @Test
    fun `a minute of noise is heard as nothing`() {
        val random = Random(6)
        val noise = FloatArray(60 * SAMPLE_RATE) { (random.nextFloat() * 2 - 1) * 0.2f }

        assertThat(listenTo(noise, random)).isEmpty()
    }

    @Test
    fun `a message after a long wait still comes through`() {
        val random = Random(7)
        val noise = FloatArray(30 * SAMPLE_RATE) { (random.nextFloat() * 2 - 1) * 0.05f }
        val recording = noise + transmit(ping) + silence(1.5)

        assertThat(listenTo(recording, random).messages()).isEqualTo(listOf(ping.toList()))
    }

    private fun listenTo(recording: FloatArray, random: Random): List<Reception> {
        val listener = MessageListener()
        val heard = mutableListOf<Reception>()
        var at = 0
        while (at < recording.size) {
            val end = minOf(recording.size, at + random.nextInt(256, 8_192))
            heard += listener.hear(recording.copyOfRange(at, end))
            at = end
        }
        return heard
    }

    private fun List<Reception>.messages(): List<List<Byte>> = map { (it as Reception.Message).bytes.toList() }

    private fun silence(seconds: Double) = FloatArray(sampleCountFor(seconds))
}
