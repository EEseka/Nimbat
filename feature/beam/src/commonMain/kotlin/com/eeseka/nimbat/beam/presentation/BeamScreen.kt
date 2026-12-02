package com.eeseka.nimbat.beam.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.eeseka.nimbat.beam.presentation.components.BeamBottomBar
import com.eeseka.nimbat.beam.presentation.components.BeamConnected
import com.eeseka.nimbat.beam.presentation.components.BeamHosting
import com.eeseka.nimbat.beam.presentation.model.NoteStatus
import com.eeseka.nimbat.beam.presentation.model.NoteUi
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatIconButton
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatScaffold
import com.eeseka.nimbat.core.design_system.components.layouts.safeArea
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.NimbatFlashType
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.showFlashMessage
import com.eeseka.nimbat.core.design_system.components.navigation.NimbatIosBarButtonItem
import com.eeseka.nimbat.core.design_system.components.navigation.NimbatTopAppBar
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.permissions.MicrophonePermissionEffect
import com.eeseka.nimbat.core.presentation.permissions.MicrophonePermissionResumeEffect
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.core.presentation.permissions.rememberPermissionController
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.core.presentation.util.KeepScreenOnEffect
import com.eeseka.nimbat.core.presentation.util.ObserveAsEvents
import com.eeseka.nimbat.core.presentation.util.clearFocusOnTap
import com.eeseka.nimbat.core.presentation.util.currentDeviceConfiguration
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.beam.generated.resources.Res
import nimbat.feature.beam.generated.resources.back
import nimbat.feature.beam.generated.resources.beam
import nimbat.feature.beam.generated.resources.partner_may_have_left
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BeamRoot(
    hostName: String?,
    navigateBack: () -> Unit,
    viewModel: BeamViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionController = rememberPermissionController()
    val hapticFeedback = rememberAppHaptic()

    LaunchedEffect(hostName) {
        viewModel.onAction(BeamAction.OnOpened(hostName))
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            BeamEvent.GuestConnected, BeamEvent.NoteReceived, BeamEvent.NoteDelivered -> {
                hapticFeedback(AppHaptic.Success)
            }
            BeamEvent.NoteIncoming -> hapticFeedback(AppHaptic.ImpactLight)
            BeamEvent.NoteUnanswered -> hapticFeedback(AppHaptic.Warning)

            is BeamEvent.PartnerMayHaveLeft -> {
                snackbarHostState.showFlashMessage(
                    message = getString(Res.string.partner_may_have_left, event.partnerName),
                    type = NimbatFlashType.Warning
                )
            }

            is BeamEvent.Error -> {
                snackbarHostState.showFlashMessage(
                    message = event.message.asStringAsync(),
                    type = NimbatFlashType.Error
                )
            }

            BeamEvent.OpenMicrophoneSettings -> permissionController.openAppSettings()
        }
    }

    BeamScreen(
        state = state,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        navigateBack = navigateBack
    )
}

@Composable
fun BeamScreen(
    state: BeamState,
    onAction: (BeamAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    navigateBack: () -> Unit
) {
    val config = currentDeviceConfiguration()
    val canOpenAppSettings = rememberPermissionController().canOpenAppSettings
    val hapticFeedback = rememberAppHaptic()

    KeepScreenOnEffect()

    LifecycleEventEffect(Lifecycle.Event.ON_START) { onAction(BeamAction.OnScreenStarted) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onAction(BeamAction.OnScreenStopped) }

    MicrophonePermissionResumeEffect { permissionState ->
        onAction(BeamAction.OnMicrophonePermissionChecked(permissionState))
    }

    MicrophonePermissionEffect(isEnabled = state.isRequestingMicrophone) { permissionState ->
        onAction(BeamAction.OnMicrophonePermissionResolved(permissionState))
    }

    NimbatScaffold(
        snackbarHostState = snackbarHostState,
        topBar = {
            val backLabel = stringResource(Res.string.back)

            NimbatTopAppBar(
                title = stringResource(Res.string.beam),
                navigationIcon = {
                    NimbatIconButton(
                        onClick = {
                            hapticFeedback(AppHaptic.ImpactLight)
                            navigateBack()
                        }
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronLeft,
                            contentDescription = backLabel
                        )
                    }
                },
                iosLeadingItems = persistentListOf(
                    NimbatIosBarButtonItem(
                        sfSymbol = "chevron.left",
                        onClick = {
                            hapticFeedback(AppHaptic.ImpactLight)
                            navigateBack()
                        }
                    )
                )
            )
        },
        bottomBar = {
            if (state.partnerName != null && config != DeviceConfiguration.MOBILE_LANDSCAPE) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(
                            WindowInsets.safeArea.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BeamBottomBar(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
                }
            }
        }
    ) { scaffoldPadding ->
        val topInset = scaffoldPadding.calculateTopPadding() + 16.dp
        val bottomInset = scaffoldPadding.calculateBottomPadding() + 16.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clearFocusOnTap(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (state.partnerName == null) {
                BeamHosting(
                    state = state,
                    canOpenAppSettings = canOpenAppSettings,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    onAction = onAction
                )
            } else {
                BeamConnected(
                    state = state,
                    configuration = config,
                    canOpenAppSettings = canOpenAppSettings,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    onAction = onAction
                )
            }
        }
    }
}

@PreviewLightDark
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800)
@Composable
private fun BeamScreenPreview() {
    NimbatTheme {
        BeamScreen(
            state = BeamState(
                microphonePermission = PermissionState.GRANTED,
                isHost = false,
                partnerName = "Kitchen MacBook",
                noteTextState = TextFieldState("See you at the station"),
                notes = persistentListOf(
                    NoteUi(id = 1, text = "Dinner at 8?", status = NoteStatus.DELIVERED),
                    NoteUi(id = 0, text = "Platform 4, the 18:40 train.", status = NoteStatus.RECEIVED)
                )
            ),
            onAction = {},
            snackbarHostState = remember { SnackbarHostState() },
            navigateBack = {}
        )
    }
}
