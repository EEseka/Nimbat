package com.eeseka.nimbat.find_it.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eeseka.nimbat.core.domain.audio.AudioEngine
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.audio.LoudnessSensor
import com.eeseka.nimbat.core.domain.device.DeviceNameProvider
import com.eeseka.nimbat.core.domain.pairing.PairingConstants
import com.eeseka.nimbat.core.domain.pairing.PairingTransport
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.domain.settings.AppPreferences
import com.eeseka.nimbat.core.presentation.audio.mappers.toUiText
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.find_it.presentation.model.FindItStage
import com.eeseka.nimbat.find_it.presentation.model.HeatBand
import com.eeseka.nimbat.find_it.presentation.model.HuntPhase
import com.eeseka.nimbat.sound.LoudnessReading
import com.eeseka.nimbat.sound.spottedBeep
import com.eeseka.nimbat.sound.tickBeep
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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

class FindItViewModel(
    private val pairingTransport: PairingTransport,
    private val loudnessSensor: LoudnessSensor,
    private val audioEngine: AudioEngine,
    private val appPreferences: AppPreferences,
    private val deviceNameProvider: DeviceNameProvider
) : ViewModel() {

    private companion object {
        val GUEST_ARRIVAL = 8.seconds

        const val HEAT_SPAN_DB = 24.0
        const val BAND_MARGIN = 0.05f

        val SLOWEST_TICK = 1.2.seconds
        val FASTEST_TICK = 0.15.seconds
    }

    private val eventChannel = Channel<FindItEvent>()
    val events = eventChannel.receiveAsFlow()

    private val isScreenStarted = MutableStateFlow(false)
    private val stage = MutableStateFlow<FindItStage?>(null)
    private val attempt = MutableStateFlow(0)

    private var hasLoadedInitialData = false
    private var hasAskedForMicrophone = false
    private var quietestDb: Double? = null

    private val _state = MutableStateFlow(FindItState())

    val state = _state
        .onStart {
            if (!hasLoadedInitialData) {
                observeStage()
                observeHuntSeconds()
                observeBeeps()
                hasLoadedInitialData = true
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = FindItState()
        )

    fun onAction(action: FindItAction) {
        when (action) {
            is FindItAction.OnOpened -> onOpened(action.hostName)
            FindItAction.OnScreenStarted -> isScreenStarted.value = true
            FindItAction.OnScreenStopped -> {
                isScreenStarted.value = false
                endHunt()
            }

            is FindItAction.OnMicrophonePermissionChecked -> onMicrophonePermissionChecked(action.state)
            FindItAction.OnAllowMicrophoneClick -> allowMicrophone()
            is FindItAction.OnMicrophonePermissionResolved -> _state.update {
                it.copy(microphonePermission = action.state, isRequestingMicrophone = false)
            }

            FindItAction.OnTryAgainClick -> {
                _state.update { it.copy(hasStopped = false) }
                attempt.update { it + 1 }
            }

            FindItAction.OnStartClick -> startHunt()
            FindItAction.OnGotItClick -> spot()
            FindItAction.OnGiveUpClick, FindItAction.OnDoneClick -> endHunt()
            FindItAction.OnBeepClick -> _state.update { it.copy(isBeepOn = !it.isBeepOn) }
        }
    }

    private fun onOpened(hostName: String?) {
        if (stage.value != null) return
        if (hostName == null) {
            val code = Random.nextInt(PairingConstants.MAX_CODE + 1).toString()
                .padStart(PairingConstants.CODE_LENGTH, '0')
            _state.update { it.copy(isHost = true, code = code) }
            stage.value = FindItStage.HOSTING
        } else {
            _state.update { it.copy(isHost = false, partnerName = hostName) }
            stage.value = FindItStage.SEEKING
        }
    }

    private fun startHunt() {
        quietestDb = null
        _state.update {
            it.copy(
                huntPhase = HuntPhase.HUNTING,
                heat = 0f,
                heatBand = HeatBand.COLD,
                huntSeconds = 0
            )
        }
    }

    private fun spot() {
        _state.update { it.copy(huntPhase = HuntPhase.SPOTTED) }
        viewModelScope.launch {
            eventChannel.send(FindItEvent.Spotted)
        }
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
                    FindItStage.HOSTING -> hosting()
                    FindItStage.HIDING -> hiding()
                    FindItStage.SEEKING -> seeking()
                }
            }
            .launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeHuntSeconds() {
        _state
            .map { it.huntPhase == HuntPhase.HUNTING }
            .distinctUntilChanged()
            .flatMapLatest { isHunting -> if (isHunting) everySecond() else emptyFlow() }
            .onEach { _state.update { it.copy(huntSeconds = it.huntSeconds + 1) } }
            .launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeBeeps() {
        _state
            .map { state ->
                state.huntPhase.takeIf { state.isBeepOn && (it != HuntPhase.HUNTING || state.isToneHeard) }
            }
            .distinctUntilChanged()
            .flatMapLatest { phase ->
                when (phase) {
                    HuntPhase.HUNTING -> ticking()
                    HuntPhase.SPOTTED -> flow { audioEngine.play(spottedBeep()) }
                    HuntPhase.READY, null -> emptyFlow()
                }
            }
            .launchIn(viewModelScope)
    }

    private fun hosting(): Flow<String> = flow {
        val name = appPreferences.deviceName.first() ?: deviceNameProvider.deviceName()
        emitAll(pairingTransport.host(_state.value.code.toInt(), PartnerFeature.FIND_IT, name))
    }
        .onStart { _state.update { it.copy(partnerName = null, hasStopped = false) } }
        .onEach { guestName ->
            _state.update { it.copy(partnerName = guestName) }
            eventChannel.send(FindItEvent.GuestConnected)
            delay(GUEST_ARRIVAL)
            stage.value = FindItStage.HIDING
        }
        .catch { error -> stopListening(error) }

    private fun hiding(): Flow<Nothing> = loudnessSensor.beacon()
        .onStart { _state.update { it.copy(hasStopped = false) } }
        .catch { error -> stopListening(error) }

    private fun seeking(): Flow<LoudnessReading> = loudnessSensor.readings()
        .onStart { _state.update { it.copy(hasStopped = false) } }
        .onEach { reading -> onReading(reading) }
        .catch { error -> stopListening(error) }

    private fun everySecond(): Flow<Unit> = flow {
        while (true) {
            delay(1.seconds)
            emit(Unit)
        }
    }

    private fun ticking(): Flow<Nothing> = flow {
        while (true) {
            audioEngine.play(tickBeep())
            delay(SLOWEST_TICK - (SLOWEST_TICK - FASTEST_TICK) * _state.value.heat.toDouble())
        }
    }

    private suspend fun onReading(reading: LoudnessReading) {
        if (!reading.isHeard) {
            if (_state.value.isToneHeard) {
                _state.update { it.copy(isToneHeard = false) }
                eventChannel.send(FindItEvent.ToneLost)
            }
            return
        }
        _state.update { it.copy(isToneHeard = true) }
        val levelDb = reading.levelDb ?: return
        if (_state.value.huntPhase == HuntPhase.HUNTING) judge(levelDb)
    }

    private suspend fun judge(levelDb: Double) {
        val quietest = minOf(quietestDb ?: levelDb, levelDb).also { quietestDb = it }
        val heat = ((levelDb - quietest) / HEAT_SPAN_DB).coerceIn(0.0, 1.0).toFloat()
        val band = _state.value.heatBand
        val newBand = bandAfter(band, heat)
        _state.update { it.copy(heat = heat, heatBand = newBand) }
        when {
            newBand > band -> eventChannel.send(FindItEvent.GotWarmer)
            newBand < band -> eventChannel.send(FindItEvent.GotColder)
        }
    }

    private fun bandAfter(band: HeatBand, heat: Float): HeatBand {
        val hotter = bandAt(heat - BAND_MARGIN)
        val colder = bandAt(heat + BAND_MARGIN)
        return when {
            hotter > band -> hotter
            colder < band -> colder
            else -> band
        }
    }

    private fun bandAt(heat: Float): HeatBand {
        val bands = HeatBand.entries
        return bands[(heat * bands.size).toInt().coerceIn(0, bands.lastIndex)]
    }

    private suspend fun stopListening(error: Throwable) {
        if (error !is AudioErrorException) throw error
        _state.update { it.copy(hasStopped = true) }
        endHunt()
        eventChannel.send(FindItEvent.Error(error.error.toUiText()))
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
                eventChannel.send(FindItEvent.OpenMicrophoneSettings)
            }
        } else {
            _state.update { it.copy(isRequestingMicrophone = true) }
        }
    }

    private fun endHunt() {
        _state.update { it.copy(huntPhase = HuntPhase.READY) }
    }
}
