package com.eeseka.nimbat.sound

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlin.test.Test
import kotlin.test.assertFailsWith

class NotesTest {

    @Test
    fun `a note comes back as itself`() {
        val note = NoteMessage.Note(id = 51_234, text = "https://kotlinconf.com/contest")

        assertThat(noteMessageOf(note.toBytes())).isEqualTo(note)
    }

    @Test
    fun `a got it comes back as itself`() {
        val gotIt = NoteMessage.GotIt(id = 7)

        assertThat(noteMessageOf(gotIt.toBytes())).isEqualTo(gotIt)
    }

    @Test
    fun `a note of emoji and accents comes back as itself`() {
        val note = NoteMessage.Note(id = 1, text = "Café at 5? 🦇☕")

        assertThat(noteMessageOf(note.toBytes())).isEqualTo(note)
    }

    @Test
    fun `a full note fits one message`() {
        val note = NoteMessage.Note(id = 1, text = "a".repeat(MAX_NOTE_BYTES))

        assertThat(note.toBytes().size).isEqualTo(MAX_MESSAGE_BYTES)
    }

    @Test
    fun `a note past the limit is refused`() {
        assertFailsWith<IllegalArgumentException> {
            NoteMessage.Note(id = 1, text = "a".repeat(MAX_NOTE_BYTES + 1)).toBytes()
        }
    }

    @Test
    fun `a pairing message is not a note message`() {
        val join = PairingMessage.Join(code = 4821, nonce = 1, name = "Emma's iPhone").toBytes()

        assertThat(noteMessageOf(join)).isNull()
    }

    @Test
    fun `a got it with extra bytes is not a note message`() {
        assertThat(noteMessageOf(byteArrayOf(5, 0, 7, 1))).isNull()
    }

    @Test
    fun `a note message is not a pairing message`() {
        assertThat(pairingMessageOf(NoteMessage.Note(id = 1, text = "hello").toBytes())).isNull()
    }

    @Test
    fun `note samples match what transmit makes`() {
        val text = "Meet at the café 🦇"

        assertThat(noteSamples(text)).isEqualTo(transmit(NoteMessage.Note(id = 1, text = text).toBytes()).size)
    }

    @Test
    fun `a note sent by sound is heard as itself`() {
        val note = NoteMessage.Note(id = 300, text = "https://github.com/EEseka")
        val recording = FloatArray(sampleCountFor(0.3)) + transmit(note.toBytes()) + FloatArray(sampleCountFor(1.5))

        val heard = MessageListener().hear(recording).single() as Reception.Message

        assertThat(noteMessageOf(heard.bytes)).isEqualTo(note)
    }

    @Test
    fun `text is cut on a whole character`() {
        assertThat(("a".repeat(5) + "🦇").cutToBytes(8)).isEqualTo("a".repeat(5))
        assertThat(("a".repeat(5) + "🦇").cutToBytes(9)).isEqualTo("a".repeat(5) + "🦇")
        assertThat("é".repeat(4).cutToBytes(5)).isEqualTo("é".repeat(2))
    }
}
