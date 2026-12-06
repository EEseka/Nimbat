package com.eeseka.nimbat.join.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eeseka.nimbat.core.designSystem.components.buttons.NimbatButton
import com.eeseka.nimbat.core.designSystem.components.modalsAndOverlays.NimbatAdaptiveSheet
import com.eeseka.nimbat.core.designSystem.components.textfields.NimbatText
import com.eeseka.nimbat.core.designSystem.components.util.AppHaptic
import com.eeseka.nimbat.core.designSystem.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.designSystem.theme.NimbatTheme
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.presentation.pairing.components.PairingStage
import com.eeseka.nimbat.core.presentation.permissions.MicrophonePermissionEffect
import com.eeseka.nimbat.core.presentation.permissions.MicrophonePermissionResumeEffect
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.core.presentation.permissions.rememberPermissionController
import com.eeseka.nimbat.core.presentation.util.DialogSheetScopedViewModel
import com.eeseka.nimbat.core.presentation.util.KeepScreenOnEffect
import com.eeseka.nimbat.core.presentation.util.ObserveAsEvents
import com.eeseka.nimbat.core.presentation.util.clearFocusOnTap
import com.eeseka.nimbat.join.presentation.components.CodeField
import com.eeseka.nimbat.join.presentation.components.JoinMessage
import com.eeseka.nimbat.join.presentation.model.JoinStatus
import nimbat.feature.join.generated.resources.Res
import nimbat.feature.join.generated.resources.allow_microphone
import nimbat.feature.join.generated.resources.join
import nimbat.feature.join.generated.resources.open_settings
import nimbat.feature.join.generated.resources.try_again
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun JoinRoot(
    visible: Boolean,
    onDismiss: () -> Unit,
    navigateToFeature: (feature: PartnerFeature, hostName: String) -> Unit
) {
    val hapticFeedback = rememberAppHaptic()
    val permissionController = rememberPermissionController()

    DialogSheetScopedViewModel(visible = visible) {
        val viewModel = koinViewModel<JoinViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        ObserveAsEvents(viewModel.events) { event ->
            when (event) {
                JoinEvent.Connected -> hapticFeedback(AppHaptic.Success)
                is JoinEvent.NavigateToFeature -> navigateToFeature(event.feature, event.hostName)
                JoinEvent.NotConnected -> hapticFeedback(AppHaptic.Error)
                JoinEvent.OpenMicrophoneSettings -> permissionController.openAppSettings()
            }
        }

        JoinSheet(
            state = state,
            onAction = viewModel::onAction,
            onDismissRequest = onDismiss
        )
    }
}

@Composable
fun JoinSheet(
    state: JoinState,
    onAction: (JoinAction) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSounding = state.status == JoinStatus.SENDING || state.status == JoinStatus.LISTENING

    if (isSounding) {
        KeepScreenOnEffect()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { onAction(JoinAction.OnSheetStarted) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onAction(JoinAction.OnSheetStopped) }

    MicrophonePermissionResumeEffect { permissionState ->
        onAction(JoinAction.OnMicrophonePermissionChecked(permissionState))
    }

    MicrophonePermissionEffect(isEnabled = state.isRequestingMicrophone) { permissionState ->
        onAction(JoinAction.OnMicrophonePermissionResolved(permissionState))
    }

    val codeFocusRequester = remember { FocusRequester() }

    NimbatAdaptiveSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        initialFocusRequester = codeFocusRequester.takeIf { state.microphonePermission == PermissionState.GRANTED }
    ) {
        JoinSheetContent(
            state = state,
            codeFocusRequester = codeFocusRequester,
            onAction = onAction
        )
    }
}

@Composable
private fun JoinSheetContent(
    state: JoinState,
    codeFocusRequester: FocusRequester,
    onAction: (JoinAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val canOpenAppSettings = rememberPermissionController().canOpenAppSettings
    val hapticFeedback = rememberAppHaptic()
    val permission = state.microphonePermission
    val isMicrophoneBlocked = permission != null && permission != PermissionState.GRANTED
    val isBlockedInBrowser = permission == PermissionState.PERMANENTLY_DENIED && !canOpenAppSettings
    val buttonModifier = Modifier
        .widthIn(max = 480.dp)
        .fillMaxWidth()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearFocusOnTap()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PairingStage(
            isSending = state.status == JoinStatus.SENDING,
            isOtherSending = state.status == JoinStatus.LISTENING,
            isOtherReached = state.status == JoinStatus.LISTENING || state.status == JoinStatus.CONNECTED,
            modifier = Modifier.size(160.dp)
        )

        NimbatText(
            text = stringResource(Res.string.join),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        JoinMessage(
            status = state.status,
            attempt = state.attempt,
            hostName = state.hostName,
            isMicrophoneBlocked = isMicrophoneBlocked,
            isBlockedInBrowser = isBlockedInBrowser
        )

        if (permission == PermissionState.GRANTED) {
            CodeField(
                state = state.codeState,
                enabled = state.status != JoinStatus.CONNECTED,
                focusRequester = codeFocusRequester,
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .fillMaxWidth()
            )
        }

        when {
            isMicrophoneBlocked && !isBlockedInBrowser -> NimbatButton(
                text = stringResource(
                    if (permission == PermissionState.PERMANENTLY_DENIED) Res.string.open_settings
                    else Res.string.allow_microphone
                ),
                onClick = {
                    hapticFeedback(AppHaptic.ImpactMedium)
                    onAction(JoinAction.OnAllowMicrophoneClick)
                },
                isLoading = state.isRequestingMicrophone,
                modifier = buttonModifier
            )

            state.status == JoinStatus.NO_ANSWER || state.status == JoinStatus.STOPPED -> NimbatButton(
                text = stringResource(Res.string.try_again),
                onClick = {
                    hapticFeedback(AppHaptic.ImpactMedium)
                    onAction(JoinAction.OnTryAgainClick)
                },
                modifier = buttonModifier
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun JoinSheetContentPreview() {
    NimbatTheme {
        JoinSheetContent(
            state = JoinState(
                codeState = TextFieldState("4821"),
                status = JoinStatus.LISTENING,
                microphonePermission = PermissionState.GRANTED
            ),
            codeFocusRequester = remember { FocusRequester() },
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
        )
    }
}
