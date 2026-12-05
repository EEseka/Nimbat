package com.eeseka.nimbat.lab.presentation.spectrogram

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.audio.SpectrumSensor
import com.eeseka.nimbat.core.domain.util.PlatformUtils
import com.eeseka.nimbat.core.presentation.audio.mappers.toUiText
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.sound.HeardPitch
import com.eeseka.nimbat.sound.SPECTROGRAM_HISTORY_COLUMNS
import com.eeseka.nimbat.sound.SpectrumColumn
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SpectrogramViewModel(
    private val spectrumSensor: SpectrumSensor
) : ViewModel() {

    private companion object {
        const val PITCH_WINDOW_COLUMNS = 23 // ≈ 1 s
        const val COLUMNS_PER_PITCH_UPDATE = 12 // ≈ 0.5 s
    }

    private val recentPitches = ArrayDeque<HeardPitch?>()

    private val eventChannel = Channel<SpectrogramEvent>()
    val events = eventChannel.receiveAsFlow()

    private val isScreenStarted = MutableStateFlow(false)
    private val listeningAttempt = MutableStateFlow(0)

    private var hasLoadedInitialData = false
    private var hasAskedForMicrophone = false

    private val _state = MutableStateFlow(SpectrogramState(canHearOwnTone = !PlatformUtils.isMacSafari()))

    val state = _state
        .onStart {
            if (!hasLoadedInitialData) {
                observeReadings()
                observeTone()
                hasLoadedInitialData = true
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SpectrogramState()
        )

    fun onAction(action: SpectrogramAction) {
        when (action) {
            SpectrogramAction.OnScreenStarted -> isScreenStarted.value = true
            SpectrogramAction.OnScreenStopped -> {
                isScreenStarted.value = false
                _state.update { it.copy(isTonePlaying = false) }
            }

            is SpectrogramAction.OnMicrophonePermissionChecked -> onMicrophonePermissionChecked(action.state)
            SpectrogramAction.OnAllowMicrophoneClick -> allowMicrophone()
            is SpectrogramAction.OnMicrophonePermissionResolved -> _state.update {
                it.copy(microphonePermission = action.state, isRequestingMicrophone = false)
            }

            SpectrogramAction.OnTryAgainClick -> {
                _state.update { it.copy(isFailed = false) }
                listeningAttempt.update { it + 1 }
            }

            SpectrogramAction.OnToneClick -> _state.update { it.copy(isTonePlaying = !it.isTonePlaying) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeReadings() {
        combine(
            isScreenStarted,
            _state.map { it.microphonePermission == PermissionState.GRANTED }.distinctUntilChanged(),
            listeningAttempt
        ) { isStarted, isMicrophoneGranted, _ ->
            isStarted && isMicrophoneGranted
        }
            .flatMapLatest { isListening -> if (isListening) spectrumReadings() else emptyFlow() }
            .launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeTone() {
        combine(
            isScreenStarted,
            _state.map { it.isTonePlaying }.distinctUntilChanged()
        ) { isStarted, isTonePlaying ->
            isStarted && isTonePlaying
        }
            .flatMapLatest { isPlaying -> if (isPlaying) toneSound() else emptyFlow() }
            .launchIn(viewModelScope)
    }

    private fun spectrumReadings(): Flow<SpectrumColumn> = spectrumSensor.readings()
        .onStart {
            recentPitches.clear()
            _state.update { it.copy(loudestHz = null, isFailed = false) }
        }
        .onEach { column -> onColumn(column) }
        .catch { error ->
            if (error !is AudioErrorException) throw error
            _state.update { it.copy(isFailed = true, isTonePlaying = false) }
            sendError(error.error)
        }

    private fun toneSound(): Flow<Nothing> = spectrumSensor.tone()
        .catch { error ->
            if (error !is AudioErrorException) throw error
            _state.update { it.copy(isTonePlaying = false) }
            sendError(error.error)
        }

    private fun onColumn(column: SpectrumColumn) {
        recentPitches.addLast(column.loudest)
        if (recentPitches.size > PITCH_WINDOW_COLUMNS) recentPitches.removeFirst()

        _state.update {
            val count = it.columnCount + 1
            val isPitchDue = count % COLUMNS_PER_PITCH_UPDATE == 0L
            it.copy(
                recentColumns = (it.recentColumns + listOf(column.levels.toImmutableList()))
                    .takeLast(SPECTROGRAM_HISTORY_COLUMNS)
                    .toImmutableList(),
                columnCount = count,
                loudestHz = if (isPitchDue) {
                    recentPitches.filterNotNull().maxByOrNull { pitch -> pitch.decibels }?.hertz
                } else {
                    it.loudestHz
                }
            )
        }
    }

    private suspend fun sendError(error: AudioError) {
        eventChannel.send(SpectrogramEvent.Error(error.toUiText()))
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
                eventChannel.send(SpectrogramEvent.OpenMicrophoneSettings)
            }
        } else {
            _state.update { it.copy(isRequestingMicrophone = true) }
        }
    }
}
