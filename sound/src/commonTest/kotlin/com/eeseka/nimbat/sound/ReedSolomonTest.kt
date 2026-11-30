package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isLessThanOrEqualTo
import assertk.assertions.isNull
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFailsWith

class ReedSolomonTest {
    private companion object {
        const val CHECK_BYTES = 8
    }

    private val data = "Emma's iPhone, code 4821".encodeToByteArray()

    @Test
    fun `encoding keeps the data and adds the check bytes after it`() {
        val codeword = reedSolomonEncode(data, CHECK_BYTES)

        assertThat(codeword.size).isEqualTo(data.size + CHECK_BYTES)
        assertThat(codeword.copyOfRange(0, data.size).toList()).isEqualTo(data.toList())
    }

    @Test
    fun `an untouched codeword decodes to its data`() {
        val codeword = reedSolomonEncode(data, CHECK_BYTES)

        assertThat(reedSolomonDecode(codeword, CHECK_BYTES)?.toList()).isEqualTo(data.toList())
    }

    @Test
    fun `up to four wrong bytes anywhere are repaired`() {
        val random = Random(11)
        repeat(2_000) {
            val message = ByteArray(random.nextInt(1, 60)) { random.nextInt(256).toByte() }
            val codeword = reedSolomonEncode(message, CHECK_BYTES)
            val damaged = codeword.damaged(random, wrongBytes = random.nextInt(1, 5))

            assertThat(reedSolomonDecode(damaged, CHECK_BYTES)?.toList()).isEqualTo(message.toList())
        }
    }

    @Test
    fun `wrong check bytes are repaired too`() {
        val codeword = reedSolomonEncode(data, CHECK_BYTES)
        val damaged = codeword.copyOf().apply {
            this[size - 1] = (this[size - 1].toInt() xor 0x5A).toByte()
            this[size - 4] = (this[size - 4].toInt() xor 0x01).toByte()
        }

        assertThat(reedSolomonDecode(damaged, CHECK_BYTES)?.toList()).isEqualTo(data.toList())
    }

    @Test
    fun `a repair from too many wrong bytes is still a real codeword near what was heard`() {
        val random = Random(13)
        repeat(500) {
            val codeword = reedSolomonEncode(data, CHECK_BYTES)
            val damaged = codeword.damaged(random, wrongBytes = random.nextInt(5, 12))

            val decoded = reedSolomonDecode(damaged, CHECK_BYTES) ?: return@repeat
            val repaired = reedSolomonEncode(decoded, CHECK_BYTES)
            val changed = repaired.indices.count { repaired[it] != damaged[it] }
            assertThat(changed).isLessThanOrEqualTo(CHECK_BYTES / 2)
        }
    }

    @Test
    fun `nine wrong bytes in a row are refused`() {
        val codeword = reedSolomonEncode(data, CHECK_BYTES)
        val damaged = codeword.copyOf().apply { for (i in 3 until 12) this[i] = (this[i].toInt() xor 0xFF).toByte() }

        assertThat(reedSolomonDecode(damaged, CHECK_BYTES)).isNull()
    }

    @Test
    fun `a codeword longer than 255 bytes is refused`() {
        assertFailsWith<IllegalArgumentException> { reedSolomonEncode(ByteArray(250), CHECK_BYTES) }
    }

    private fun ByteArray.damaged(random: Random, wrongBytes: Int): ByteArray = copyOf().also { copy ->
        copy.indices.shuffled(random).take(wrongBytes).forEach { position ->
            copy[position] = (copy[position].toInt() xor random.nextInt(1, 256)).toByte()
        }
    }
}
