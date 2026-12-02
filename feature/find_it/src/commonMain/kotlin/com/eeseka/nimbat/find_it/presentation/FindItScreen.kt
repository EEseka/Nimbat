package com.eeseka.nimbat.find_it.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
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
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatIconButton
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatScaffold
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.NimbatFlashType
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.NimbatFullScreenDialog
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
import com.eeseka.nimbat.core.presentation.util.KeepScreenOnEffect
import com.eeseka.nimbat.core.presentation.util.ObserveAsEvents
import com.eeseka.nimbat.core.presentation.util.currentDeviceConfiguration
import com.eeseka.nimbat.find_it.presentation.components.FindItHosting
import com.eeseka.nimbat.find_it.presentation.components.FindItPlaying
import com.eeseka.nimbat.find_it.presentation.components.HuntOverlay
import com.eeseka.nimbat.find_it.presentation.model.HuntPhase
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.find_it.generated.resources.Res
import nimbat.feature.find_it.generated.resources.back
import nimbat.feature.find_it.generated.resources.find_it
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FindItRoot(
    hostName: String?,
    navigateBack: () -> Unit,
    viewModel: FindItViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionController = rememberPermissionController()
    val hapticFeedback = rememberAppHaptic()

    LaunchedEffect(hostName) {
        viewModel.onAction(FindItAction.OnOpened(hostName))
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            FindItEvent.GuestConnected -> hapticFeedback(AppHaptic.Success)
            FindItEvent.ToneLost -> hapticFeedback(AppHaptic.ImpactMedium)
            FindItEvent.GotWarmer, FindItEvent.GotColder -> hapticFeedback(AppHaptic.ImpactLight)
            FindItEvent.Spotted -> hapticFeedback(AppHaptic.Success)

            is FindItEvent.Error -> {
                snackbarHostState.showFlashMessage(
                    message = event.message.asStringAsync(),
                    type = NimbatFlashType.Error
                )
            }

            FindItEvent.OpenMicrophoneSettings -> permissionController.openAppSettings()
        }
    }

    FindItScreen(
        state = state,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        navigateBack = navigateBack
    )
}

@Composable
fun FindItScreen(
    state: FindItState,
    onAction: (FindItAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    navigateBack: () -> Unit
) {
    val config = currentDeviceConfiguration()
    val canOpenAppSettings = rememberPermissionController().canOpenAppSettings
    val hapticFeedback = rememberAppHaptic()
    val isHuntShown = !state.hasStopped && !state.isHost && state.huntPhase != HuntPhase.READY

    KeepScreenOnEffect()

    LifecycleEventEffect(Lifecycle.Event.ON_START) { onAction(FindItAction.OnScreenStarted) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onAction(FindItAction.OnScreenStopped) }

    MicrophonePermissionResumeEffect { permissionState ->
        onAction(FindItAction.OnMicrophonePermissionChecked(permissionState))
    }

    MicrophonePermissionEffect(isEnabled = state.isRequestingMicrophone) { permissionState ->
        onAction(FindItAction.OnMicrophonePermissionResolved(permissionState))
    }

    NimbatScaffold(
        snackbarHostState = snackbarHostState,
        topBar = {
            val backLabel = stringResource(Res.string.back)

            NimbatTopAppBar(
                title = stringResource(Res.string.find_it),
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
        }
    ) { scaffoldPadding ->
        val topInset = scaffoldPadding.calculateTopPadding() + 16.dp
        val bottomInset = scaffoldPadding.calculateBottomPadding() + 16.dp

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (state.partnerName == null) {
                FindItHosting(
                    state = state,
                    canOpenAppSettings = canOpenAppSettings,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    onAction = onAction
                )
            } else {
                FindItPlaying(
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

    if (isHuntShown) {
        NimbatFullScreenDialog(
            onDismissRequest = {
                onAction(
                    if (state.huntPhase == HuntPhase.SPOTTED) FindItAction.OnDoneClick
                    else FindItAction.OnGiveUpClick
                )
            }
        ) {
            NimbatTheme(darkTheme = true) {
                HuntOverlay(state = state, configuration = config, onAction = onAction)
            }
        }
    }
}

@PreviewLightDark
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800)
@Composable
private fun FindItScreenPreview() {
    NimbatTheme {
        FindItScreen(
            state = FindItState(
                microphonePermission = PermissionState.GRANTED,
                isHost = false,
                partnerName = "Emma's iPhone"
            ),
            onAction = {},
            snackbarHostState = remember { SnackbarHostState() },
            navigateBack = {}
        )
    }
}
