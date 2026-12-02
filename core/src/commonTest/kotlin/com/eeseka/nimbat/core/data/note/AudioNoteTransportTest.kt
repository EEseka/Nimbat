package com.eeseka.nimbat.core.data.note

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.note.model.NoteUpdate
import com.eeseka.nimbat.sound.NoteMessage
import com.eeseka.nimbat.sound.toBytes
import com.eeseka.nimbat.sound.transmit
import com.eeseka.nimbat.testing.data.FakeAudioEngine
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFailsWith

class AudioNoteTransportTest {
    private companion object {
        const val LINK = "https://kotlinconf.com/contest"
        const val BLOCK_SIZE = 4_096
    }

    private val phone = FakeAudioEngine()
    private val laptop = FakeAudioEngine()

    @Test
    fun `a note sent across the table lands once and the sender hears it got there`() = runTest {
        acrossTheTable()
        val laptopUpdates = startListening(laptop)

        val phoneUpdates = transport(phone).connect(flowOf(LINK)).withoutIncoming().take(2).toList()

        assertThat(phoneUpdates).containsExactly(NoteUpdate.Sending(attempt = 1), NoteUpdate.Delivered)
        assertThat(laptopUpdates.received()).containsExactly(LINK)
    }

    @Test
    fun `the receiver shows a note coming in before it lands`() = runTest {
        val sound = FloatArray(BLOCK_SIZE) + transmit(NoteMessage.Note(id = 1, text = LINK).toBytes())
        laptop.heard = (sound.indices step BLOCK_SIZE).map { start ->
            sound.copyOfRange(start, minOf(start + BLOCK_SIZE, sound.size))
        }

        val laptopUpdates = transport(laptop).connect(emptyFlow()).take(3).toList()

        assertThat(laptopUpdates).containsExactly(
            NoteUpdate.IncomingStarted,
            NoteUpdate.IncomingEnded,
            NoteUpdate.Received(LINK)
        )
    }

    @Test
    fun `a note that is never answered is tried three times`() = runTest {
        phone.nearbyDevices = listOf(laptop)
        val laptopUpdates = startListening(laptop)

        val phoneUpdates = transport(phone).connect(flowOf(LINK)).withoutIncoming().take(4).toList()

        assertThat(phoneUpdates.map { (it as? NoteUpdate.Sending)?.attempt }).containsExactly(1, 2, 3, null)
        assertThat(phoneUpdates.last()).isEqualTo(NoteUpdate.NoAnswer)
        assertThat(laptopUpdates.received()).containsExactly(LINK)
    }

    @Test
    fun `sending an unanswered note again doesn't show it twice`() = runTest {
        phone.nearbyDevices = listOf(laptop)
        val laptopUpdates = startListening(laptop)
        val outgoing = Channel<String>(Channel.UNLIMITED)
        val phoneUpdates = Channel<NoteUpdate>(Channel.UNLIMITED)
        backgroundScope.launch {
            transport(phone).connect(outgoing.receiveAsFlow()).collect { phoneUpdates.send(it) }
        }

        outgoing.send(LINK)
        phoneUpdates.receiveAsFlow().first { it == NoteUpdate.NoAnswer }
        laptop.nearbyDevices = listOf(phone)
        outgoing.send(LINK)
        phoneUpdates.receiveAsFlow().first { it == NoteUpdate.Delivered }

        assertThat(laptopUpdates.received()).containsExactly(LINK)
    }

    @Test
    fun `a device never receives its own note`() = runTest {
        acrossTheTable()
        startListening(laptop)
        val phoneUpdates = mutableListOf<NoteUpdate>()

        transport(phone).connect(flowOf(LINK)).first { phoneUpdates += it; it == NoteUpdate.Delivered }

        assertThat(phoneUpdates.none { it is NoteUpdate.Received }).isTrue()
    }

    @Test
    fun `a microphone that fails stops listening`() = runTest {
        phone.microphoneError = AudioError.MICROPHONE_UNAVAILABLE

        val failure = assertFailsWith<AudioErrorException> { transport(phone).connect(emptyFlow()).toList() }

        assertThat(failure.error).isEqualTo(AudioError.MICROPHONE_UNAVAILABLE)
    }

    @Test
    fun `a speaker that fails stops sending`() = runTest {
        phone.playError = AudioError.SPEAKER_UNAVAILABLE

        val failure = assertFailsWith<AudioErrorException> { transport(phone).connect(flowOf(LINK)).toList() }

        assertThat(failure.error).isEqualTo(AudioError.SPEAKER_UNAVAILABLE)
    }

    private fun acrossTheTable() {
        phone.nearbyDevices = listOf(laptop)
        laptop.nearbyDevices = listOf(phone)
    }

    private fun TestScope.startListening(audioEngine: FakeAudioEngine): List<NoteUpdate> {
        val updates = mutableListOf<NoteUpdate>()
        backgroundScope.launch { transport(audioEngine, seed = 8).connect(emptyFlow()).collect { updates += it } }
        testScheduler.runCurrent()
        return updates
    }

    private fun List<NoteUpdate>.received(): List<String> = filterIsInstance<NoteUpdate.Received>().map { it.text }

    private fun Flow<NoteUpdate>.withoutIncoming(): Flow<NoteUpdate> =
        filter { it != NoteUpdate.IncomingStarted && it != NoteUpdate.IncomingEnded }

    private fun TestScope.transport(audioEngine: FakeAudioEngine, seed: Int = 7): AudioNoteTransport =
        AudioNoteTransport(
            audioEngine = audioEngine,
            soundDispatcher = StandardTestDispatcher(testScheduler),
            random = Random(seed)
        )
}
