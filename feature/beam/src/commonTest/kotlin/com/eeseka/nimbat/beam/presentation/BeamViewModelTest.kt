package com.eeseka.nimbat.beam.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasLength
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.eeseka.nimbat.beam.presentation.model.BeamPhase
import com.eeseka.nimbat.beam.presentation.model.NoteStatus
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.note.NoteConstants
import com.eeseka.nimbat.core.domain.note.model.NoteUpdate
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.testing.collectInBackground
import com.eeseka.nimbat.testing.data.FakeAppPreferences
import com.eeseka.nimbat.testing.data.FakeDeviceNameProvider
import com.eeseka.nimbat.testing.data.FakeNoteTransport
import com.eeseka.nimbat.testing.data.FakePairingTransport
import com.eeseka.nimbat.testing.typeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class BeamViewModelTest {
    private companion object {
        val AFTER_ARRIVAL = 9.seconds
        val FINISHED_SHOWN = 5.seconds
        const val HOST_NAME = "Kitchen MacBook"
        const val LINK = "https://kotlinconf.com/contest"
    }

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var pairingTransport: FakePairingTransport
    private lateinit var noteTransport: FakeNoteTransport

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        pairingTransport = FakePairingTransport()
        noteTransport = FakeNoteTransport()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opening it shows a 4-digit code and listens for a guest with it`() = beamTest { viewModel ->
        viewModel.open(hostName = null)

        val code = viewModel.state.value.code
        assertThat(code).hasLength(4)
        assertThat(pairingTransport.hostedCode).isEqualTo(code.toInt())
        assertThat(pairingTransport.hostedFeature).isEqualTo(PartnerFeature.BEAM)
        assertThat(noteTransport.isConnected).isFalse()
    }

    @Test
    fun `the host starts listening for notes once a guest has had time to arrive`() = beamTest { viewModel ->
        pairingTransport.guestNames = listOf("Emma's iPhone")

        viewModel.events.test {
            viewModel.open(hostName = null)
            assertThat(awaitItem()).isEqualTo(BeamEvent.GuestConnected)
        }
        assertThat(viewModel.state.value.partnerName).isEqualTo("Emma's iPhone")

        advanceTimeBy(AFTER_ARRIVAL)

        assertThat(noteTransport.isConnected).isTrue()
        assertThat(pairingTransport.isSounding).isFalse()
    }

    @Test
    fun `a guest listens for notes straight away`() = beamTest { viewModel ->
        viewModel.open(hostName = HOST_NAME)

        assertThat(viewModel.state.value.isHost).isFalse()
        assertThat(viewModel.state.value.partnerName).isEqualTo(HOST_NAME)
        assertThat(noteTransport.isConnected).isTrue()
    }

    @Test
    fun `typing fills the note by what it costs to send and shows how long that takes`() = beamTest { viewModel ->
        viewModel.open(hostName = HOST_NAME)

        viewModel.state.value.noteTextState.typeText("Café 🦇")

        assertThat(viewModel.state.value.noteFill).isEqualTo(10f / NoteConstants.MAX_BYTES)
        assertThat(viewModel.state.value.airtimeSeconds).isEqualTo(4)
    }
    @Test
    fun `send shows the note as sending at once and hands it over`() = beamTest { viewModel ->
        viewModel.open(hostName = HOST_NAME)
        viewModel.state.value.noteTextState.typeText("  $LINK ")

        viewModel.onAction(BeamAction.OnSendClick)

        val state = viewModel.state.value
        assertThat(state.phase).isEqualTo(BeamPhase.SENDING)
        assertThat(state.noteTextState.text.toString()).isEmpty()
        assertThat(state.notes.single().status).isEqualTo(NoteStatus.SENDING)
        assertThat(state.notes.single().links.single().url).isEqualTo(LINK)
        assertThat(noteTransport.sentTexts).containsExactly(LINK)
    }

    @Test
    fun `a delivered note is marked delivered`() = beamTest { viewModel ->
        viewModel.sendNote("Dinner at 8?")

        viewModel.events.test {
            noteTransport.updates.emit(NoteUpdate.Delivered)
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteDelivered)
        }

        assertThat(viewModel.state.value.phase).isEqualTo(BeamPhase.DELIVERED)
        assertThat(viewModel.state.value.notes.single().status).isEqualTo(NoteStatus.DELIVERED)
    }

    @Test
    fun `the hero goes back to writing a note a few seconds after one lands`() = beamTest { viewModel ->
        viewModel.sendNote("Dinner at 8?")
        noteTransport.updates.emit(NoteUpdate.Delivered)

        advanceTimeBy(FINISHED_SHOWN)

        assertThat(viewModel.state.value.phase).isEqualTo(BeamPhase.READY)
        assertThat(viewModel.state.value.notes.single().status).isEqualTo(NoteStatus.DELIVERED)
    }

    @Test
    fun `a later try shows as trying again`() = beamTest { viewModel ->
        viewModel.sendNote("Dinner at 8?")

        noteTransport.updates.emit(NoteUpdate.Sending(attempt = 2))

        assertThat(viewModel.state.value.notes.single().status).isEqualTo(NoteStatus.RETRYING)
    }

    @Test
    fun `an unanswered note can be sent again`() = beamTest { viewModel ->
        viewModel.sendNote("Dinner at 8?")
        viewModel.events.test {
            noteTransport.updates.emit(NoteUpdate.NoAnswer)
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteUnanswered)
        }
        val note = viewModel.state.value.notes.single()
        assertThat(note.status).isEqualTo(NoteStatus.NO_ANSWER)

        viewModel.onAction(BeamAction.OnSendAgainClick(note.id))

        assertThat(viewModel.state.value.phase).isEqualTo(BeamPhase.SENDING)
        assertThat(viewModel.state.value.notes.single().status).isEqualTo(NoteStatus.SENDING)
        assertThat(noteTransport.sentTexts).containsExactly("Dinner at 8?", "Dinner at 8?")
    }

    @Test
    fun `two unanswered notes in a row hint that the other device may have left`() = beamTest { viewModel ->
        viewModel.sendNote("Dinner at 8?")

        viewModel.events.test {
            noteTransport.updates.emit(NoteUpdate.NoAnswer)
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteUnanswered)

            viewModel.onAction(BeamAction.OnSendAgainClick(viewModel.state.value.notes.single().id))
            noteTransport.updates.emit(NoteUpdate.NoAnswer)
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteUnanswered)
            assertThat(awaitItem()).isEqualTo(BeamEvent.PartnerMayHaveLeft(HOST_NAME))
        }
    }

    @Test
    fun `a delivered note starts the unanswered count again`() = beamTest { viewModel ->
        viewModel.sendNote("Dinner at 8?")

        viewModel.events.test {
            noteTransport.updates.emit(NoteUpdate.NoAnswer)
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteUnanswered)

            val noteId = viewModel.state.value.notes.single().id
            viewModel.onAction(BeamAction.OnSendAgainClick(noteId))
            noteTransport.updates.emit(NoteUpdate.Delivered)
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteDelivered)

            viewModel.state.value.noteTextState.typeText("See you")
            viewModel.onAction(BeamAction.OnSendClick)
            noteTransport.updates.emit(NoteUpdate.NoAnswer)
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteUnanswered)
            expectNoEvents()
        }
    }

    @Test
    fun `a note coming in shows before it lands on top of the list`() = beamTest { viewModel ->
        viewModel.sendNote("Dinner at 8?")

        viewModel.events.test {
            noteTransport.updates.emit(NoteUpdate.Delivered)
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteDelivered)

            noteTransport.updates.emit(NoteUpdate.IncomingStarted)
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteIncoming)
            assertThat(viewModel.state.value.phase).isEqualTo(BeamPhase.INCOMING)

            noteTransport.updates.emit(NoteUpdate.IncomingEnded)
            noteTransport.updates.emit(NoteUpdate.Received(LINK))
            assertThat(awaitItem()).isEqualTo(BeamEvent.NoteReceived)
        }

        val state = viewModel.state.value
        assertThat(state.phase).isEqualTo(BeamPhase.RECEIVED)
        assertThat(state.notes.map { it.status }).containsExactly(NoteStatus.RECEIVED, NoteStatus.DELIVERED)
        assertThat(state.notes.first().links.single().url).isEqualTo(LINK)
    }

    @Test
    fun `sound heard while sending is not shown as a note coming in`() = beamTest { viewModel ->
        viewModel.sendNote("Dinner at 8?")

        noteTransport.updates.emit(NoteUpdate.IncomingStarted)

        assertThat(viewModel.state.value.phase).isEqualTo(BeamPhase.SENDING)
    }

    @Test
    fun `typing a new note after one lands goes back to ready`() = beamTest { viewModel ->
        viewModel.open(hostName = HOST_NAME)
        noteTransport.updates.emit(NoteUpdate.Received("Dinner at 8?"))

        viewModel.state.value.noteTextState.typeText("Y")

        assertThat(viewModel.state.value.phase).isEqualTo(BeamPhase.READY)
    }

    @Test
    fun `leaving the screen mid send marks the note unanswered and stops listening`() = beamTest { viewModel ->
        viewModel.sendNote("Dinner at 8?")

        viewModel.onAction(BeamAction.OnScreenStopped)

        assertThat(viewModel.state.value.notes.single().status).isEqualTo(NoteStatus.NO_ANSWER)
        assertThat(noteTransport.isConnected).isFalse()
    }

    @Test
    fun `a sound failure stops listening until tried again`() = beamTest { viewModel ->
        noteTransport.error = AudioError.MICROPHONE_UNAVAILABLE

        viewModel.events.test {
            viewModel.open(hostName = HOST_NAME)
            assertThat(awaitItem()).isInstanceOf(BeamEvent.Error::class)
        }
        assertThat(viewModel.state.value.hasStopped).isTrue()

        noteTransport.error = null
        viewModel.onAction(BeamAction.OnTryAgainClick)

        assertThat(viewModel.state.value.hasStopped).isFalse()
        assertThat(noteTransport.isConnected).isTrue()
    }

    @Test
    fun `coming back after a sound failure listens again`() = beamTest { viewModel ->
        noteTransport.error = AudioError.MICROPHONE_UNAVAILABLE
        viewModel.events.test {
            viewModel.open(hostName = HOST_NAME)
            assertThat(awaitItem()).isInstanceOf(BeamEvent.Error::class)
        }

        noteTransport.error = null
        viewModel.onAction(BeamAction.OnScreenStopped)
        viewModel.onAction(BeamAction.OnScreenStarted)

        assertThat(viewModel.state.value.hasStopped).isFalse()
        assertThat(noteTransport.isConnected).isTrue()
    }

    @Test
    fun `a host that leaves before the guest arrives shows its code again`() = beamTest { viewModel ->
        pairingTransport.guestNames = listOf("Emma's iPhone")
        viewModel.events.test {
            viewModel.open(hostName = null)
            assertThat(awaitItem()).isEqualTo(BeamEvent.GuestConnected)
        }

        pairingTransport.guestNames = emptyList()
        viewModel.onAction(BeamAction.OnScreenStopped)
        viewModel.onAction(BeamAction.OnScreenStarted)

        assertThat(viewModel.state.value.partnerName).isNull()
        assertThat(pairingTransport.isSounding).isTrue()
    }

    private fun beamTest(body: suspend TestScope.(BeamViewModel) -> Unit): TestResult = runTest {
        val viewModel = BeamViewModel(
            pairingTransport = pairingTransport,
            noteTransport = noteTransport,
            appPreferences = FakeAppPreferences(),
            deviceNameProvider = FakeDeviceNameProvider()
        )
        collectInBackground(viewModel.state)
        try {
            body(viewModel)
        } finally {
            viewModel.onAction(BeamAction.OnScreenStopped)
        }
    }

    private fun BeamViewModel.open(hostName: String?) {
        onAction(BeamAction.OnOpened(hostName))
        onAction(BeamAction.OnScreenStarted)
        onAction(BeamAction.OnMicrophonePermissionChecked(PermissionState.GRANTED))
    }

    private fun BeamViewModel.sendNote(text: String) {
        open(hostName = HOST_NAME)
        state.value.noteTextState.typeText(text)
        onAction(BeamAction.OnSendClick)
    }
}
