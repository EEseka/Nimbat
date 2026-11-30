package com.eeseka.nimbat.home.presentation.placeholder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.device.DeviceNameProvider
import com.eeseka.nimbat.core.domain.pairing.PairingConstants
import com.eeseka.nimbat.core.domain.pairing.PairingTransport
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.domain.settings.AppPreferences
import com.eeseka.nimbat.core.presentation.audio.mappers.toUiText
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.home.presentation.mappers.toPartnerFeature
import com.eeseka.nimbat.home.presentation.model.HomeFeature
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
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

/** Hosts a partner feature until it's built, so Join can be tried between two devices. */
class FeaturePlaceholderViewModel(
    private val pairingTransport: PairingTransport,
    private val appPreferences: AppPreferences,
    private val deviceNameProvider: DeviceNameProvider
) : ViewModel() {

    private val eventChannel = Channel<FeaturePlaceholderEvent>()
    val events = eventChannel.receiveAsFlow()

    private val isScreenStarted = MutableStateFlow(false)
    private val hostedFeature = MutableStateFlow<PartnerFeature?>(null)

    private var hasLoadedInitialData = false
    private var hasAskedForMicrophone = false

    private val _state = MutableStateFlow(FeaturePlaceholderState())

    val state = _state
        .onStart {
            if (!hasLoadedInitialData) {
                observeHosting()
                hasLoadedInitialData = true
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = FeaturePlaceholderState()
        )

    fun onAction(action: FeaturePlaceholderAction) {
        when (action) {
            is FeaturePlaceholderAction.OnOpened -> onOpened(action.feature, action.hostName)
            FeaturePlaceholderAction.OnScreenStarted -> isScreenStarted.value = true
            FeaturePlaceholderAction.OnScreenStopped -> isScreenStarted.value = false

            is FeaturePlaceholderAction.OnMicrophonePermissionChecked -> onMicrophonePermissionChecked(action.state)
            FeaturePlaceholderAction.OnAllowMicrophoneClick -> allowMicrophone()
            is FeaturePlaceholderAction.OnMicrophonePermissionResolved -> _state.update {
                it.copy(microphonePermission = action.state, isRequestingMicrophone = false)
            }
        }
    }

    private fun onOpened(feature: HomeFeature, hostName: String?) {
        if (_state.value.feature != null) return
        val partnerFeature = feature.toPartnerFeature().takeIf { hostName == null }
        val code = partnerFeature?.let {
            Random.nextInt(PairingConstants.MAX_CODE + 1).toString().padStart(PairingConstants.CODE_LENGTH, '0')
        }
        _state.update { it.copy(feature = feature, hostName = hostName, code = code.orEmpty()) }
        hostedFeature.value = partnerFeature
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeHosting() {
        combine(
            hostedFeature,
            isScreenStarted,
            _state.map { it.microphonePermission == PermissionState.GRANTED }.distinctUntilChanged()
        ) { feature, isStarted, isMicrophoneGranted ->
            feature.takeIf { isStarted && isMicrophoneGranted }
        }
            .flatMapLatest { feature -> if (feature != null) hosting(feature) else emptyFlow() }
            .launchIn(viewModelScope)
    }

    private fun hosting(feature: PartnerFeature): Flow<String> = flow {
        val name = appPreferences.deviceName.first() ?: deviceNameProvider.deviceName()
        emitAll(pairingTransport.host(_state.value.code.toInt(), feature, name))
    }
        .onEach { guestName ->
            _state.update { it.copy(guestNames = (it.guestNames + guestName).toImmutableList()) }
            eventChannel.send(FeaturePlaceholderEvent.GuestConnected)
        }
        .catch { error ->
            if (error !is AudioErrorException) throw error
            eventChannel.send(FeaturePlaceholderEvent.Error(error.error.toUiText()))
        }

    private fun onMicrophonePermissionChecked(permission: PermissionState) {
        // Android's quiet check reports a blocked mic as NOT_DETERMINED, so blocked stays blocked until GRANTED
        val wasBlocked = _state.value.microphonePermission == PermissionState.PERMANENTLY_DENIED
        if (wasBlocked && permission != PermissionState.GRANTED) return

        _state.update { it.copy(microphonePermission = permission) }
        if (permission == PermissionState.NOT_DETERMINED && !hasAskedForMicrophone) {
            hasAskedForMicrophone = true
            _state.update { it.copy(isRequestingMicrophone = true) }
        }
    }

    private fun allowMicrophone() {
        if (_state.value.microphonePermission == PermissionState.PERMANENTLY_DENIED) {
            viewModelScope.launch {
                eventChannel.send(FeaturePlaceholderEvent.OpenMicrophoneSettings)
            }
        } else {
            _state.update { it.copy(isRequestingMicrophone = true) }
        }
    }
}
