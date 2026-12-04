package com.eeseka.nimbat.lab.presentation.hearing_test

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eeseka.nimbat.core.domain.audio.AudioEngine
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.lab.HearingTestStorage
import com.eeseka.nimbat.core.domain.util.Result
import com.eeseka.nimbat.core.presentation.audio.mappers.toUiText
import com.eeseka.nimbat.lab.presentation.hearing_test.mappers.toHearingResult
import com.eeseka.nimbat.lab.presentation.hearing_test.mappers.toHearingResultUi
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingResultUi
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingRound
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingTestPhase
import com.eeseka.nimbat.sound.HEARING_BEEP_SECONDS
import com.eeseka.nimbat.sound.HEARING_SLOT_COUNT
import com.eeseka.nimbat.sound.hearingBeep
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class HearingTestViewModel(
    private val audioEngine: AudioEngine,
    private val hearingTestStorage: HearingTestStorage,
    private val random: Random = Random.Default
) : ViewModel() {

    private companion object {
        val FREQUENCIES_HZ = listOf(
            8_000.0,
            10_000.0,
            12_000.0,
            14_000.0,
            15_000.0,
            16_000.0,
            17_000.0,
            18_000.0,
            19_000.0,
            20_000.0
        )

        val LEAD_IN = 600.milliseconds
        val SLOT_LENGTH = HEARING_BEEP_SECONDS.seconds + 300.milliseconds
        val SLOT_GAP = 400.milliseconds
    }

    private val eventChannel = Channel<HearingTestEvent>()
    val events = eventChannel.receiveAsFlow()

    private val round = MutableStateFlow<HearingRound?>(null)

    private var hasLoadedInitialData = false
    private var attempts = 0
    private var highestHeardHz: Double? = null

    private val _state = MutableStateFlow(HearingTestState())

    val state = _state
        .onStart {
            if (!hasLoadedInitialData) {
                observeLastResult()
                observeRounds()
                hasLoadedInitialData = true
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HearingTestState()
        )

    fun onAction(action: HearingTestAction) {
        when (action) {
            HearingTestAction.OnScreenStopped,
            HearingTestAction.OnStopClick -> stop()

            HearingTestAction.OnStartClick -> start()
            is HearingTestAction.OnSlotClick -> pick(action.slot)
            HearingTestAction.OnReplayClick -> replay()
            HearingTestAction.OnHeardNothingClick -> finish(HearingTestEvent.TestFinished)
            HearingTestAction.OnDoneClick -> _state.update { it.copy(phase = HearingTestPhase.IDLE) }

            HearingTestAction.OnClearResultClick -> _state.update { it.copy(showClearResultDialog = true) }
            HearingTestAction.OnClearResultDismissed -> _state.update { it.copy(showClearResultDialog = false) }
            HearingTestAction.OnClearResultConfirmed -> clearResult()
        }
    }

    private fun observeLastResult() {
        hearingTestStorage.lastResult
            .onEach { result -> _state.update { it.copy(lastResult = result?.toHearingResultUi()) } }
            .launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeRounds() {
        round
            .flatMapLatest { current -> if (current == null) emptyFlow() else roundSound(current) }
            .launchIn(viewModelScope)
    }

    private fun roundSound(current: HearingRound): Flow<Nothing> = flow {
        val frequencyHz = FREQUENCIES_HZ[current.step]
        delay(LEAD_IN)
        repeat(HEARING_SLOT_COUNT) { slot ->
            _state.update { it.copy(playingSlot = slot) }
            val slotStart = TimeSource.Monotonic.markNow()
            if (slot == current.beepSlot) {
                val played = audioEngine.play(hearingBeep(frequencyHz))
                if (played is Result.Failure) {
                    fail(played.error)
                    return@flow
                }
            }
            delay(SLOT_LENGTH - slotStart.elapsedNow())
            _state.update { it.copy(playingSlot = null) }
            delay(SLOT_GAP)
        }
        _state.update { it.copy(phase = HearingTestPhase.ANSWERING) }
    }

    private fun start() {
        highestHeardHz = null
        playRound(step = 0)
    }

    private fun pick(slot: Int) {
        val current = round.value ?: return
        if (slot == current.beepSlot) {
            highestHeardHz = FREQUENCIES_HZ[current.step]
            val next = current.step + 1
            if (next == FREQUENCIES_HZ.size) {
                finish(HearingTestEvent.TestFinished)
            } else {
                viewModelScope.launch { eventChannel.send(HearingTestEvent.RoundPassed) }
                playRound(step = next)
            }
        } else {
            finish(HearingTestEvent.WrongSlot)
        }
    }

    private fun playRound(step: Int) {
        attempts++
        _state.update {
            it.copy(
                phase = HearingTestPhase.PLAYING,
                frequencyHz = FREQUENCIES_HZ[step],
                playingSlot = null
            )
        }
        round.value = HearingRound(step = step, beepSlot = random.nextInt(HEARING_SLOT_COUNT), attempt = attempts)
    }

    // Same slot again, so replaying can't be used to fish for the beep
    private fun replay() {
        val current = round.value ?: return
        attempts++
        _state.update { it.copy(phase = HearingTestPhase.PLAYING, playingSlot = null) }
        round.value = current.copy(attempt = attempts)
    }

    private fun finish(event: HearingTestEvent) {
        round.value = null
        val result = HearingResultUi(
            highestHeardHz = highestHeardHz,
            testedAtMillis = Clock.System.now().toEpochMilliseconds()
        )
        _state.update {
            it.copy(phase = HearingTestPhase.FINISHED, playingSlot = null, result = result)
        }
        viewModelScope.launch {
            hearingTestStorage.saveResult(result.toHearingResult())
            eventChannel.send(event)
        }
    }

    private fun clearResult() {
        _state.update { it.copy(showClearResultDialog = false) }
        viewModelScope.launch {
            hearingTestStorage.clear()
        }
    }

    private fun fail(error: AudioError) {
        viewModelScope.launch { eventChannel.send(HearingTestEvent.Error(error.toUiText())) }
        stop()
    }

    private fun stop() {
        round.value = null
        _state.update { it.copy(phase = HearingTestPhase.IDLE, playingSlot = null) }
    }
}
