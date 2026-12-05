package com.eeseka.nimbat.beam.presentation

import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eeseka.nimbat.beam.presentation.model.BeamPhase
import com.eeseka.nimbat.beam.presentation.model.BeamStage
import com.eeseka.nimbat.beam.presentation.model.NoteStatus
import com.eeseka.nimbat.beam.presentation.model.NoteUi
import com.eeseka.nimbat.beam.presentation.util.linksIn
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.device.DeviceNameProvider
import com.eeseka.nimbat.core.domain.note.NoteConstants
import com.eeseka.nimbat.core.domain.note.NoteTransport
import com.eeseka.nimbat.core.domain.note.model.NoteUpdate
import com.eeseka.nimbat.core.domain.pairing.PairingConstants
import com.eeseka.nimbat.core.domain.pairing.PairingTransport
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.domain.settings.AppPreferences
import com.eeseka.nimbat.core.presentation.audio.mappers.toUiText
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.sound.SAMPLE_RATE
import com.eeseka.nimbat.sound.noteSamples
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

class BeamViewModel(
    private val pairingTransport: PairingTransport,
    private val noteTransport: NoteTransport,
    private val appPreferences: AppPreferences,
    private val deviceNameProvider: DeviceNameProvider
) : ViewModel() {

    private companion object {
        val GUEST_ARRIVAL = 8.seconds
        val FINISHED_SHOWN = 4.seconds
        val FINISHED_PHASES = setOf(BeamPhase.DELIVERED, BeamPhase.NO_ANSWER, BeamPhase.RECEIVED)
        const val UNANSWERED_BEFORE_HINT = 2
    }

    private val eventChannel = Channel<BeamEvent>()
    val events = eventChannel.receiveAsFlow()

    private val isScreenStarted = MutableStateFlow(false)
    private val stage = MutableStateFlow<BeamStage?>(null)
    private val attempt = MutableStateFlow(0)
    private val outgoing = Channel<String>(Channel.UNLIMITED)

    private var hasLoadedInitialData = false
    private var hasAskedForMicrophone = false
    private var nextNoteId = 0L
    private var sendingNoteId: Long? = null
    private var unansweredInARow = 0

    private val _state = MutableStateFlow(BeamState())

    val state = _state
        .onStart {
            if (!hasLoadedInitialData) {
                observeStage()
                observeNoteText()
                observePhase()
                hasLoadedInitialData = true
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = BeamState()
        )

    fun onAction(action: BeamAction) {
        when (action) {
            is BeamAction.OnOpened -> onOpened(action.hostName)
            BeamAction.OnScreenStarted -> isScreenStarted.value = true
            BeamAction.OnScreenStopped -> {
                isScreenStarted.value = false
                dropUnsent()
            }

            is BeamAction.OnMicrophonePermissionChecked -> onMicrophonePermissionChecked(action.state)
            BeamAction.OnAllowMicrophoneClick -> allowMicrophone()
            is BeamAction.OnMicrophonePermissionResolved -> _state.update {
                it.copy(microphonePermission = action.state, isRequestingMicrophone = false)
            }

            BeamAction.OnTryAgainClick -> {
                _state.update { it.copy(hasStopped = false) }
                attempt.update { it + 1 }
            }

            BeamAction.OnSendClick -> send()
            is BeamAction.OnSendAgainClick -> sendAgain(action.noteId)
        }
    }

    private fun onOpened(hostName: String?) {
        if (stage.value != null) return
        if (hostName == null) {
            val code = Random.nextInt(PairingConstants.MAX_CODE + 1).toString()
                .padStart(PairingConstants.CODE_LENGTH, '0')
            _state.update { it.copy(isHost = true, code = code) }
            stage.value = BeamStage.HOSTING
        } else {
            _state.update { it.copy(isHost = false, partnerName = hostName) }
            stage.value = BeamStage.CONNECTED
        }
    }

    private fun send() {
        val text = _state.value.noteTextState.text.toString().trim()
        _state.value.noteTextState.clearText()
        val note = NoteUi(id = nextNoteId++, text = text, status = NoteStatus.SENDING, links = linksIn(text))
        _state.update {
            it.copy(phase = BeamPhase.SENDING, notes = (listOf(note) + it.notes).toImmutableList())
        }
        sendingNoteId = note.id
        outgoing.trySend(text)
    }

    private fun sendAgain(noteId: Long) {
        val note = _state.value.notes.first { it.id == noteId }
        _state.update { it.copy(phase = BeamPhase.SENDING) }
        setStatus(noteId, NoteStatus.SENDING)
        sendingNoteId = noteId
        outgoing.trySend(note.text)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeStage() {
        combine(
            stage,
            isScreenStarted,
            _state.map { it.microphonePermission == PermissionState.GRANTED }.distinctUntilChanged(),
            attempt
        ) { stage, isStarted, isMicrophoneGranted, _ ->
            stage.takeIf { isStarted && isMicrophoneGranted }
        }
            .flatMapLatest { stage ->
                when (stage) {
                    null -> emptyFlow()
                    BeamStage.HOSTING -> hosting()
                    BeamStage.CONNECTED -> connected()
                }
            }
            .launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePhase() {
        _state
            .map { it.phase }
            .distinctUntilChanged()
            .mapLatest { phase ->
                if (phase in FINISHED_PHASES) {
                    delay(FINISHED_SHOWN)
                    _state.update { if (it.phase == phase) it.copy(phase = BeamPhase.READY) else it }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeNoteText() {
        snapshotFlow { _state.value.noteTextState.text.toString() }
            .onEach { text ->
                val bytes = text.encodeToByteArray().size
                val isFinished = _state.value.phase in FINISHED_PHASES
                _state.update {
                    it.copy(
                        noteFill = bytes.toFloat() / NoteConstants.MAX_BYTES,
                        airtimeSeconds = (noteSamples(text) + SAMPLE_RATE - 1) / SAMPLE_RATE,
                        phase = if (isFinished && text.isNotBlank()) BeamPhase.READY else it.phase
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    private fun hosting(): Flow<String> = flow {
        val name = appPreferences.deviceName.first() ?: deviceNameProvider.deviceName()
        emitAll(pairingTransport.host(_state.value.code.toInt(), PartnerFeature.BEAM, name))
    }
        .onStart { _state.update { it.copy(partnerName = null, hasStopped = false) } }
        .onEach { guestName ->
            _state.update { it.copy(partnerName = guestName) }
            eventChannel.send(BeamEvent.GuestConnected)
            delay(GUEST_ARRIVAL)
            stage.value = BeamStage.CONNECTED
        }
        .catch { error -> stopListening(error) }

    private fun connected(): Flow<NoteUpdate> = noteTransport.connect(outgoing.receiveAsFlow())
        .onStart { _state.update { it.copy(hasStopped = false) } }
        .onEach { update -> onUpdate(update) }
        .catch { error -> stopListening(error) }

    private suspend fun onUpdate(update: NoteUpdate) {
        when (update) {
            NoteUpdate.IncomingStarted -> if (_state.value.phase != BeamPhase.SENDING) {
                _state.update { it.copy(phase = BeamPhase.INCOMING) }
                eventChannel.send(BeamEvent.NoteIncoming)
            }
            NoteUpdate.IncomingEnded -> _state.update {
                if (it.phase == BeamPhase.INCOMING) it.copy(phase = BeamPhase.READY) else it
            }
            is NoteUpdate.Received -> {
                val note = NoteUi(
                    id = nextNoteId++,
                    text = update.text,
                    status = NoteStatus.RECEIVED,
                    links = linksIn(update.text)
                )
                _state.update {
                    it.copy(phase = BeamPhase.RECEIVED, notes = (listOf(note) + it.notes).toImmutableList())
                }
                unansweredInARow = 0
                eventChannel.send(BeamEvent.NoteReceived)
            }

            is NoteUpdate.Sending -> {
                _state.update { it.copy(phase = BeamPhase.SENDING) }
                sendingNoteId?.let { id ->
                    setStatus(id, if (update.attempt > 1) NoteStatus.RETRYING else NoteStatus.SENDING)
                }
            }
            NoteUpdate.Delivered -> {
                finishSending(NoteStatus.DELIVERED, BeamPhase.DELIVERED)
                unansweredInARow = 0
                eventChannel.send(BeamEvent.NoteDelivered)
            }

            NoteUpdate.NoAnswer -> {
                finishSending(NoteStatus.NO_ANSWER, BeamPhase.NO_ANSWER)
                unansweredInARow++
                eventChannel.send(BeamEvent.NoteUnanswered)
                if (unansweredInARow == UNANSWERED_BEFORE_HINT) {
                    eventChannel.send(BeamEvent.PartnerMayHaveLeft(_state.value.partnerName.orEmpty()))
                }
            }
        }
    }

    private fun finishSending(status: NoteStatus, phase: BeamPhase) {
        val noteId = sendingNoteId ?: return
        sendingNoteId = null
        setStatus(noteId, status)
        _state.update { it.copy(phase = phase) }
    }

    private fun setStatus(noteId: Long, status: NoteStatus) {
        _state.update { state ->
            state.copy(
                notes = state.notes.map { if (it.id == noteId) it.copy(status = status) else it }.toImmutableList()
            )
        }
    }

    private fun dropUnsent() {
        while (outgoing.tryReceive().isSuccess) continue
        finishSending(NoteStatus.NO_ANSWER, BeamPhase.NO_ANSWER)
    }

    private suspend fun stopListening(error: Throwable) {
        if (error !is AudioErrorException) throw error
        dropUnsent()
        _state.update { it.copy(hasStopped = true) }
        eventChannel.send(BeamEvent.Error(error.error.toUiText()))
    }

    private fun onMicrophonePermissionChecked(permission: PermissionState) {
        // Android's quiet check reports a blocked mic as NOT_DETERMINED, so blocked stays blocked until GRANTED
        val wasBlocked = _state.value.microphonePermission == PermissionState.PERMANENTLY_DENIED
        if (wasBlocked && permission != PermissionState.GRANTED) return

        if (permission == PermissionState.NOT_DETERMINED && !hasAskedForMicrophone) {
            hasAskedForMicrophone = true
            _state.update { it.copy(isRequestingMicrophone = true) }
            return
        }
        _state.update { it.copy(microphonePermission = permission) }
    }

    private fun allowMicrophone() {
        if (_state.value.microphonePermission == PermissionState.PERMANENTLY_DENIED) {
            viewModelScope.launch {
                eventChannel.send(BeamEvent.OpenMicrophoneSettings)
            }
        } else {
            _state.update { it.copy(isRequestingMicrophone = true) }
        }
    }
}
