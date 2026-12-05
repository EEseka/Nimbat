package com.eeseka.nimbat.breathe.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eeseka.nimbat.breathe.presentation.mappers.toBreatheMeasureUi
import com.eeseka.nimbat.breathe.presentation.model.BreathePhase
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.audio.BreathSensor
import com.eeseka.nimbat.core.domain.breathe.BreatheConstants
import com.eeseka.nimbat.core.domain.breathe.BreatheStorage
import com.eeseka.nimbat.core.domain.util.PlatformUtils
import com.eeseka.nimbat.core.presentation.audio.mappers.toUiText
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.sound.BreathReading
import kotlinx.collections.immutable.persistentListOf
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
import kotlin.math.roundToInt
import kotlin.time.Clock

class BreatheViewModel(
    private val breathSensor: BreathSensor,
    private val breatheStorage: BreatheStorage
) : ViewModel() {

    private val eventChannel = Channel<BreatheEvent>()
    val events = eventChannel.receiveAsFlow()

    private val isMeasuring = MutableStateFlow(false)

    private var hasLoadedInitialData = false
    private var hasAskedForMicrophone = false
    private var startedAtMillis = 0L
    private var lastBreathsPerMinute: Int? = null

    private val _state = MutableStateFlow(BreatheState(canHearOwnTone = !PlatformUtils.isMacSafari()))

    val state = _state
        .onStart {
            if (!hasLoadedInitialData) {
                observeReadings()
                observeMeasures()
                hasLoadedInitialData = true
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = BreatheState()
        )

    fun onAction(action: BreatheAction) {
        when (action) {
            BreatheAction.OnScreenStopped -> stopMeasuring()

            is BreatheAction.OnMicrophonePermissionChecked -> onMicrophonePermissionChecked(action.state)
            BreatheAction.OnAllowMicrophoneClick -> allowMicrophone()
            is BreatheAction.OnMicrophonePermissionResolved -> _state.update {
                it.copy(microphonePermission = action.state, isRequestingMicrophone = false)
            }

            BreatheAction.OnStartClick -> startMeasuring()
            BreatheAction.OnStopClick -> stopMeasuring()

            BreatheAction.OnClearMeasuresClick -> _state.update { it.copy(showClearMeasuresDialog = true) }
            BreatheAction.OnClearMeasuresDismissed -> _state.update { it.copy(showClearMeasuresDialog = false) }
            BreatheAction.OnClearMeasuresConfirmed -> clearMeasures()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeReadings() {
        combine(
            isMeasuring,
            _state.map { it.microphonePermission == PermissionState.GRANTED }.distinctUntilChanged()
        ) { isOn, isMicrophoneGranted ->
            isOn && isMicrophoneGranted
        }
            .flatMapLatest { isListening -> if (isListening) breathReadings() else emptyFlow() }
            .launchIn(viewModelScope)
    }

    private fun observeMeasures() {
        breatheStorage.measures
            .onEach { measures ->
                val measuresUi = measures.map { it.toBreatheMeasureUi() }.toImmutableList()
                _state.update { it.copy(measures = measuresUi) }
            }
            .launchIn(viewModelScope)
    }

    private fun breathReadings(): Flow<BreathReading> = breathSensor.readings()
        .onEach { reading -> onReading(reading) }
        .catch { error ->
            if (error !is AudioErrorException) throw error
            failMeasuring(error.error)
        }

    private suspend fun onReading(reading: BreathReading) {
        when (reading) {
            is BreathReading.Calibrating -> _state.update {
                it.copy(
                    phase = BreathePhase.CALIBRATING,
                    calibrationProgress = reading.progress,
                    isToneClear = reading.isToneClear
                )
            }

            is BreathReading.Measuring -> {
                val breathsPerMinute = reading.breathsPerMinute?.roundToInt()
                val isFirstRhythm = breathsPerMinute != null && lastBreathsPerMinute == null
                breathsPerMinute?.let { lastBreathsPerMinute = it }

                _state.update {
                    it.copy(
                        phase = BreathePhase.MEASURING,
                        isToneClear = reading.isToneClear,
                        isMoving = reading.isMoving,
                        breathsPerMinute = breathsPerMinute,
                        isRhythmUnclear = reading.isRhythmUnclear,
                        chestLevels = (it.chestLevels + reading.chestLevel)
                            .takeLast(BreatheConstants.CHEST_TRACE_LEVELS)
                            .toImmutableList()
                    )
                }
                if (isFirstRhythm) eventChannel.send(BreatheEvent.RhythmFound)
            }
        }
    }

    private fun startMeasuring() {
        startedAtMillis = Clock.System.now().toEpochMilliseconds()
        lastBreathsPerMinute = null
        _state.update {
            it.copy(
                phase = BreathePhase.CALIBRATING,
                calibrationProgress = 0f,
                isToneClear = true,
                isMoving = false,
                breathsPerMinute = null,
                isRhythmUnclear = false,
                chestLevels = persistentListOf()
            )
        }
        isMeasuring.value = true
    }

    private fun stopMeasuring() {
        if (!isMeasuring.value) return
        isMeasuring.value = false
        _state.update { it.copy(phase = BreathePhase.IDLE, breathsPerMinute = null, chestLevels = persistentListOf()) }

        val breathsPerMinute = lastBreathsPerMinute
        val durationMillis = Clock.System.now().toEpochMilliseconds() - startedAtMillis
        viewModelScope.launch {
            if (breathsPerMinute == null) {
                eventChannel.send(BreatheEvent.MeasureTooShort)
                return@launch
            }
            breatheStorage.addMeasure(
                measuredAtMillis = startedAtMillis,
                durationMillis = durationMillis,
                breathsPerMinute = breathsPerMinute
            )
            eventChannel.send(BreatheEvent.MeasureSaved)
        }
    }

    private suspend fun failMeasuring(error: AudioError) {
        isMeasuring.value = false
        _state.update {
            it.copy(phase = BreathePhase.FAILED, breathsPerMinute = null, chestLevels = persistentListOf())
        }
        eventChannel.send(BreatheEvent.Error(error.toUiText()))
    }

    private fun clearMeasures() {
        _state.update { it.copy(showClearMeasuresDialog = false) }
        viewModelScope.launch {
            breatheStorage.clear()
        }
    }

    private fun onMicrophonePermissionChecked(permission: PermissionState) {
        // Android's quiet check reports a blocked mic as NOT_DETERMINED, so blocked stays blocked until GRANTED
        val wasBlocked = _state.value.microphonePermission == PermissionState.PERMANENTLY_DENIED
        if (wasBlocked && permission != PermissionState.GRANTED) return

        if (permission == PermissionState.NOT_DETERMINED && !hasAskedForMicrophone && _state.value.canHearOwnTone) {
            hasAskedForMicrophone = true
            _state.update { it.copy(isRequestingMicrophone = true) }
            return
        }
        _state.update { it.copy(microphonePermission = permission) }
    }

    private fun allowMicrophone() {
        if (_state.value.microphonePermission == PermissionState.PERMANENTLY_DENIED) {
            viewModelScope.launch {
                eventChannel.send(BreatheEvent.OpenMicrophoneSettings)
            }
        } else {
            _state.update { it.copy(isRequestingMicrophone = true) }
        }
    }
}
