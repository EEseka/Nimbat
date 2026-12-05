package com.eeseka.nimbat.how_far.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.device.DeviceNameProvider
import com.eeseka.nimbat.core.domain.pairing.PairingConstants
import com.eeseka.nimbat.core.domain.pairing.PairingTransport
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.domain.ranging.RangingConstants
import com.eeseka.nimbat.core.domain.ranging.RangingTransport
import com.eeseka.nimbat.core.domain.ranging.model.RangingUpdate
import com.eeseka.nimbat.core.domain.settings.AppPreferences
import com.eeseka.nimbat.core.presentation.audio.mappers.toUiText
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.how_far.presentation.model.HowFarStage
import kotlinx.collections.immutable.persistentListOf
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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

class HowFarViewModel(
    private val pairingTransport: PairingTransport,
    private val rangingTransport: RangingTransport,
    private val appPreferences: AppPreferences,
    private val deviceNameProvider: DeviceNameProvider
) : ViewModel() {

    private companion object {
        const val MISSES_BEFORE_PARTNER_GONE = 5
        val GUEST_ARRIVAL = 8.seconds
    }

    private val eventChannel = Channel<HowFarEvent>()
    val events = eventChannel.receiveAsFlow()

    private val isScreenStarted = MutableStateFlow(false)
    private val stage = MutableStateFlow<HowFarStage?>(null)
    private val attempt = MutableStateFlow(0)

    private var hasLoadedInitialData = false
    private var hasAskedForMicrophone = false
    private var missedInARow = 0

    private val _state = MutableStateFlow(HowFarState())

    val state = _state
        .onStart {
            if (!hasLoadedInitialData) {
                observeStage()
                observeUnits()
                hasLoadedInitialData = true
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HowFarState()
        )

    fun onAction(action: HowFarAction) {
        when (action) {
            is HowFarAction.OnOpened -> onOpened(action.hostName)
            HowFarAction.OnScreenStarted -> isScreenStarted.value = true
            HowFarAction.OnScreenStopped -> isScreenStarted.value = false

            is HowFarAction.OnMicrophonePermissionChecked -> onMicrophonePermissionChecked(action.state)
            HowFarAction.OnAllowMicrophoneClick -> allowMicrophone()
            is HowFarAction.OnMicrophonePermissionResolved -> _state.update {
                it.copy(microphonePermission = action.state, isRequestingMicrophone = false)
            }

            HowFarAction.OnTryAgainClick -> {
                _state.update { it.copy(hasStopped = false) }
                attempt.update { it + 1 }
            }
        }
    }

    private fun onOpened(hostName: String?) {
        if (stage.value != null) return
        if (hostName == null) {
            val code = Random.nextInt(PairingConstants.MAX_CODE + 1).toString()
                .padStart(PairingConstants.CODE_LENGTH, '0')
            _state.update { it.copy(isHost = true, code = code) }
            stage.value = HowFarStage.HOSTING
        } else {
            _state.update { it.copy(isHost = false, partnerName = hostName) }
            stage.value = HowFarStage.FOLLOWING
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
                    HowFarStage.HOSTING -> hosting()
                    HowFarStage.LEADING -> ranging(rangingTransport.lead())
                    HowFarStage.FOLLOWING -> ranging(rangingTransport.follow())
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeUnits() {
        appPreferences.measurementUnits
            .onEach { units -> _state.update { it.copy(units = units) } }
            .launchIn(viewModelScope)
    }

    private fun hosting(): Flow<String> = flow {
        val name = appPreferences.deviceName.first() ?: deviceNameProvider.deviceName()
        emitAll(pairingTransport.host(_state.value.code.toInt(), PartnerFeature.HOW_FAR, name))
    }
        .onStart { _state.update { it.copy(partnerName = null, hasStopped = false) } }
        .onEach { guestName ->
            missedInARow = 0
            _state.update { it.copy(partnerName = guestName, isContactLost = false) }
            eventChannel.send(HowFarEvent.GuestConnected)
            delay(GUEST_ARRIVAL)
            stage.value = HowFarStage.LEADING
        }
        .catch { error -> stopListening(error) }

    private fun ranging(updates: Flow<RangingUpdate>): Flow<RangingUpdate> = updates
        .onStart { _state.update { it.copy(hasStopped = false) } }
        .onEach { update -> onUpdate(update) }
        .catch { error -> stopListening(error) }

    private suspend fun onUpdate(update: RangingUpdate) {
        when (update) {
            RangingUpdate.Pinged -> _state.update { it.copy(pings = it.pings + 1) }

            is RangingUpdate.Reading -> {
                missedInARow = 0
                _state.update {
                    val readings = (it.readings + update.readings).takeLast(RangingConstants.READINGS_KEPT)
                    it.copy(
                        meters = update.meters,
                        readings = readings.toImmutableList(),
                        isContactLost = false,
                        isHostGone = false
                    )
                }
            }

            RangingUpdate.Missed -> onMissed()
        }
    }

    private suspend fun onMissed() {
        missedInARow++
        if (missedInARow == RangingConstants.MISSES_BEFORE_LOST) {
            _state.update { it.copy(isContactLost = true) }
            eventChannel.send(HowFarEvent.ContactLost)
        }
        if (missedInARow < MISSES_BEFORE_PARTNER_GONE) return
        if (_state.value.isHost) {
            _state.update {
                it.copy(
                    partnerName = null,
                    meters = null,
                    readings = persistentListOf(),
                    isContactLost = false
                )
            }
            stage.value = HowFarStage.HOSTING
        } else {
            _state.update { it.copy(isHostGone = true) }
        }
    }

    private suspend fun stopListening(error: Throwable) {
        if (error !is AudioErrorException) throw error
        _state.update { it.copy(hasStopped = true) }
        eventChannel.send(HowFarEvent.Error(error.error.toUiText()))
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
                eventChannel.send(HowFarEvent.OpenMicrophoneSettings)
            }
        } else {
            _state.update { it.copy(isRequestingMicrophone = true) }
        }
    }
}
