package com.eeseka.nimbat.join.presentation

import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.device.DeviceNameProvider
import com.eeseka.nimbat.core.domain.pairing.PairingConstants
import com.eeseka.nimbat.core.domain.pairing.PairingTransport
import com.eeseka.nimbat.core.domain.pairing.model.JoinProgress
import com.eeseka.nimbat.core.domain.settings.AppPreferences
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.join.presentation.model.JoinStatus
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
import kotlin.time.Duration.Companion.milliseconds

class JoinViewModel(
    private val pairingTransport: PairingTransport,
    private val appPreferences: AppPreferences,
    private val deviceNameProvider: DeviceNameProvider
) : ViewModel() {

    private companion object {
        val CONNECTED_PAUSE = 1_500.milliseconds // Long enough to read who it connected to before the feature opens.
    }

    private val eventChannel = Channel<JoinEvent>()
    val events = eventChannel.receiveAsFlow()

    private val isSheetStarted = MutableStateFlow(false)
    private val joinAttempt = MutableStateFlow(0)

    private var hasLoadedInitialData = false
    private var hasAskedForMicrophone = false

    private val _state = MutableStateFlow(JoinState())

    val state = _state
        .onStart {
            if (!hasLoadedInitialData) {
                observeCode()
                hasLoadedInitialData = true
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = JoinState()
        )

    fun onAction(action: JoinAction) {
        when (action) {
            JoinAction.OnSheetStarted -> isSheetStarted.value = true
            JoinAction.OnSheetStopped -> isSheetStarted.value = false

            is JoinAction.OnMicrophonePermissionChecked -> onMicrophonePermissionChecked(action.state)
            JoinAction.OnAllowMicrophoneClick -> allowMicrophone()
            is JoinAction.OnMicrophonePermissionResolved -> _state.update {
                it.copy(microphonePermission = action.state, isRequestingMicrophone = false)
            }

            JoinAction.OnTryAgainClick -> {
                _state.update { it.copy(status = JoinStatus.SENDING, attempt = 1) }
                joinAttempt.update { it + 1 }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeCode() {
        combine(
            snapshotFlow { _state.value.codeState.text.toString() },
            isSheetStarted,
            _state.map { it.microphonePermission == PermissionState.GRANTED }.distinctUntilChanged(),
            joinAttempt
        ) { code, isStarted, isMicrophoneGranted, _ ->
            code.takeIf { isStarted && isMicrophoneGranted && it.length == PairingConstants.CODE_LENGTH }
        }
            .onEach { code ->
                if (code == null && !isConnected()) {
                    _state.update { it.copy(status = JoinStatus.ENTERING_CODE, attempt = 1) }
                }
            }
            .flatMapLatest { code -> if (code != null && !isConnected()) joining(code.toInt()) else emptyFlow() }
            .launchIn(viewModelScope)
    }

    private fun joining(code: Int): Flow<JoinProgress> = flow {
        val name = appPreferences.deviceName.first() ?: deviceNameProvider.deviceName()
        emitAll(pairingTransport.join(code, name))
    }
        .onEach { progress -> onProgress(progress) }
        .catch { error ->
            if (error !is AudioErrorException) throw error
            _state.update { it.copy(status = JoinStatus.STOPPED) }
            eventChannel.send(JoinEvent.NotConnected)
        }

    private suspend fun onProgress(progress: JoinProgress) {
        when (progress) {
            is JoinProgress.Sending -> _state.update {
                it.copy(status = JoinStatus.SENDING, attempt = progress.attempt)
            }

            is JoinProgress.Listening -> _state.update {
                it.copy(status = JoinStatus.LISTENING, attempt = progress.attempt)
            }

            is JoinProgress.Connected -> {
                _state.update { it.copy(status = JoinStatus.CONNECTED, hostName = progress.hostName) }
                viewModelScope.launch {
                    eventChannel.send(JoinEvent.Connected)
                    delay(CONNECTED_PAUSE)
                    eventChannel.send(JoinEvent.NavigateToFeature(progress.feature, progress.hostName))
                    // The sheet can outlive the trip to the feature, so a later open starts fresh
                    _state.update { it.copy(status = JoinStatus.ENTERING_CODE, attempt = 1, hostName = "") }
                    _state.value.codeState.clearText()
                }
            }

            JoinProgress.Full -> {
                _state.update { it.copy(status = JoinStatus.FULL) }
                eventChannel.send(JoinEvent.NotConnected)
            }

            JoinProgress.NoAnswer -> {
                _state.update { it.copy(status = JoinStatus.NO_ANSWER) }
                eventChannel.send(JoinEvent.NotConnected)
            }
        }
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
                eventChannel.send(JoinEvent.OpenMicrophoneSettings)
            }
        } else {
            _state.update { it.copy(isRequestingMicrophone = true) }
        }
    }

    private fun isConnected(): Boolean = _state.value.status == JoinStatus.CONNECTED
}
