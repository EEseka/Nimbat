package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isLessThanOrEqualTo
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlin.test.Test
import kotlin.test.assertFailsWith

class PairingTest {

    @Test
    fun `a join comes back as itself`() {
        val join = PairingMessage.Join(code = 4821, nonce = 51_234, name = "Emma's iPhone")

        assertThat(pairingMessageOf(join.toBytes())).isEqualTo(join)
    }

    @Test
    fun `a welcome comes back as itself`() {
        val welcome = PairingMessage.Welcome(code = 7, nonce = 300, feature = 3, name = "Kitchen MacBook")

        assertThat(pairingMessageOf(welcome.toBytes())).isEqualTo(welcome)
    }

    @Test
    fun `a full comes back as itself`() {
        val full = PairingMessage.Full(code = 9_999, nonce = 0)

        assertThat(pairingMessageOf(full.toBytes())).isEqualTo(full)
    }

    @Test
    fun `a join with a 14 letter name is 19 bytes`() {
        assertThat(PairingMessage.Join(4821, 1, "Emma's iPhone!").toBytes().size).isEqualTo(19)
    }

    @Test
    fun `a long name is cut to 30 bytes`() {
        val join = PairingMessage.Join(4821, 1, "A".repeat(40))

        assertThat((pairingMessageOf(join.toBytes()) as PairingMessage.Join).name).isEqualTo("A".repeat(30))
    }

    @Test
    fun `a name is never cut through the middle of a character`() {
        // 26 ASCII bytes, then a 4-byte emoji that would end at byte 30, then another that would not fit
        val name = "A".repeat(26) + "🦇" + "🦇"

        val sent = (pairingMessageOf(PairingMessage.Join(1, 1, name).toBytes()) as PairingMessage.Join).name

        assertThat(sent).isEqualTo("A".repeat(26) + "🦇")
    }

    @Test
    fun `a name of accented letters is cut on a whole letter`() {
        val name = "é".repeat(20)

        val sent = (pairingMessageOf(PairingMessage.Join(1, 1, name).toBytes()) as PairingMessage.Join).name

        assertThat(sent).isEqualTo("é".repeat(15))
        assertThat(sent.encodeToByteArray().size).isLessThanOrEqualTo(MAX_NAME_BYTES)
    }

    @Test
    fun `an empty name comes through`() {
        val join = PairingMessage.Join(4821, 1, "")

        assertThat(pairingMessageOf(join.toBytes())).isEqualTo(join)
    }

    @Test
    fun `bytes of another kind of message are not a pairing message`() {
        assertThat(pairingMessageOf(byteArrayOf(9, 0, 1, 0, 1))).isNull()
    }

    @Test
    fun `a message cut short is not a pairing message`() {
        assertThat(pairingMessageOf(byteArrayOf(1, 0, 1))).isNull()
        assertThat(pairingMessageOf(byteArrayOf(2, 0, 1, 0, 1))).isNull()
    }

    @Test
    fun `a name longer than 30 bytes is not a pairing message`() {
        val header = byteArrayOf(1, 0x12, 0xD5.toByte(), 0, 1)

        assertThat(pairingMessageOf(header + "A".repeat(31).encodeToByteArray())).isNull()
    }

    @Test
    fun `a full with bytes after it is not a pairing message`() {
        assertThat(pairingMessageOf(PairingMessage.Full(4821, 1).toBytes() + 0)).isNull()
    }

    @Test
    fun `a code above 9999 is not a pairing message`() {
        assertThat(pairingMessageOf(byteArrayOf(1, 0x27, 0x10, 0, 1))).isNull()
    }

    @Test
    fun `a code outside 4 digits is refused`() {
        assertFailsWith<IllegalArgumentException> { PairingMessage.Full(code = 10_000, nonce = 1).toBytes() }
    }

    @Test
    fun `a host welcomes a guest with its code`() {
        val host = PairingHost(code = 4821, feature = 1, name = "Kitchen MacBook", maxGuests = 1)

        val answer = host.answer(PairingMessage.Join(code = 4821, nonce = 77, name = "Emma's iPhone"))

        assertThat(answer).isEqualTo(
            HostAnswer(
                reply = PairingMessage.Welcome(code = 4821, nonce = 77, feature = 1, name = "Kitchen MacBook"),
                newGuestName = "Emma's iPhone"
            )
        )
    }

    @Test
    fun `a host stays silent to a wrong code`() {
        val host = PairingHost(code = 4821, feature = 1, name = "Kitchen MacBook", maxGuests = 1)

        assertThat(host.answer(PairingMessage.Join(code = 4822, nonce = 77, name = "Emma's iPhone"))).isNull()
    }

    @Test
    fun `a host stays silent to its own replies heard back`() {
        val host = PairingHost(code = 4821, feature = 1, name = "Kitchen MacBook", maxGuests = 1)

        assertThat(host.answer(PairingMessage.Welcome(4821, 77, feature = 1, name = "Kitchen MacBook"))).isNull()
        assertThat(host.answer(PairingMessage.Full(4821, 78))).isNull()
    }

    @Test
    fun `a guest asking again is welcomed again but not let in twice`() {
        val host = PairingHost(code = 4821, feature = 1, name = "Kitchen MacBook", maxGuests = 1)
        val join = PairingMessage.Join(code = 4821, nonce = 77, name = "Emma's iPhone")
        host.answer(join)

        val again = host.answer(join)

        assertThat(again?.reply).isEqualTo(PairingMessage.Welcome(4821, 77, feature = 1, name = "Kitchen MacBook"))
        assertThat(again?.newGuestName).isNull()
    }

    @Test
    fun `a host with all its guests tells the next one it is full`() {
        val host = PairingHost(code = 4821, feature = 1, name = "Kitchen MacBook", maxGuests = 1)
        host.answer(PairingMessage.Join(code = 4821, nonce = 77, name = "Emma's iPhone"))

        val answer = host.answer(PairingMessage.Join(code = 4821, nonce = 78, name = "Dad's Phone"))

        assertThat(answer).isEqualTo(HostAnswer(reply = PairingMessage.Full(4821, 78), newGuestName = null))
    }

    @Test
    fun `a host with room for three lets three guests in and tells the fourth it is full`() {
        val host = PairingHost(code = 4821, feature = 4, name = "Kitchen MacBook", maxGuests = 3)

        val guestNames = (1..3).mapNotNull { nonce ->
            host.answer(PairingMessage.Join(code = 4821, nonce = nonce, name = "Phone $nonce"))?.newGuestName
        }
        val fourth = host.answer(PairingMessage.Join(code = 4821, nonce = 4, name = "Phone 4"))

        assertThat(guestNames).isEqualTo(listOf("Phone 1", "Phone 2", "Phone 3"))
        assertThat(fourth?.reply).isEqualTo(PairingMessage.Full(4821, 4))
    }

    @Test
    fun `a guest takes only the answer to its own join`() {
        val join = PairingMessage.Join(code = 4821, nonce = 77, name = "Emma's iPhone")

        assertThat(PairingMessage.Welcome(4821, 77, feature = 1, name = "Kitchen MacBook").isAnswerTo(join)).isTrue()
        assertThat(PairingMessage.Full(4821, 77).isAnswerTo(join)).isTrue()
        assertThat(PairingMessage.Welcome(4821, 78, feature = 1, name = "Kitchen MacBook").isAnswerTo(join)).isFalse()
        assertThat(PairingMessage.Welcome(4822, 77, feature = 1, name = "Other MacBook").isAnswerTo(join)).isFalse()
        assertThat(join.isAnswerTo(join)).isFalse()
    }

    @Test
    fun `a join comes through the modem`() {
        val join = PairingMessage.Join(code = 4821, nonce = 4_242, name = "Emma's iPhone")
        val recording = FloatArray(sampleCountFor(0.2)) + transmit(join.toBytes()) + FloatArray(sampleCountFor(0.2))

        val heard = MessageListener().hear(recording).single() as Reception.Message

        assertThat(pairingMessageOf(heard.bytes)).isEqualTo(join)
    }
}
