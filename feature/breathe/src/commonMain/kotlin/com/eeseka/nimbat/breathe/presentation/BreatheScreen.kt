package com.eeseka.nimbat.breathe.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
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
import com.eeseka.nimbat.breathe.presentation.components.MeasuringOverlay
import com.eeseka.nimbat.breathe.presentation.components.SinglePaneBreathe
import com.eeseka.nimbat.breathe.presentation.components.TwoPaneBreathe
import com.eeseka.nimbat.breathe.presentation.model.BreatheMeasureUi
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatIconButton
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatScaffold
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.NimbatDialog
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.NimbatFlashType
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.NimbatFullScreenDialog
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.showFlashMessage
import com.eeseka.nimbat.core.design_system.components.navigation.NimbatIosBarButtonItem
import com.eeseka.nimbat.core.design_system.components.navigation.NimbatTopAppBar
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.domain.util.PlatformUtils
import com.eeseka.nimbat.core.presentation.permissions.MicrophonePermissionEffect
import com.eeseka.nimbat.core.presentation.permissions.MicrophonePermissionResumeEffect
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.core.presentation.permissions.rememberPermissionController
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.core.presentation.util.KeepScreenOnEffect
import com.eeseka.nimbat.core.presentation.util.ObserveAsEvents
import com.eeseka.nimbat.core.presentation.util.currentDeviceConfiguration
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.breathe.generated.resources.Res
import nimbat.feature.breathe.generated.resources.back
import nimbat.feature.breathe.generated.resources.breathe
import nimbat.feature.breathe.generated.resources.cancel
import nimbat.feature.breathe.generated.resources.clear
import nimbat.feature.breathe.generated.resources.clear_measures_message
import nimbat.feature.breathe.generated.resources.clear_measures_title
import nimbat.feature.breathe.generated.resources.measure_too_short
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BreatheRoot(
    navigateBack: () -> Unit,
    viewModel: BreatheViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionController = rememberPermissionController()
    val hapticFeedback = rememberAppHaptic()

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            BreatheEvent.RhythmFound -> hapticFeedback(AppHaptic.ImpactMedium)
            BreatheEvent.MeasureSaved -> hapticFeedback(AppHaptic.Success)

            BreatheEvent.MeasureTooShort -> {
                snackbarHostState.showFlashMessage(
                    message = getString(Res.string.measure_too_short),
                    type = NimbatFlashType.Info
                )
            }

            is BreatheEvent.Error -> {
                snackbarHostState.showFlashMessage(
                    message = event.message.asStringAsync(),
                    type = NimbatFlashType.Error
                )
            }

            BreatheEvent.OpenMicrophoneSettings -> permissionController.openAppSettings()
        }
    }

    BreatheScreen(
        state = state,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        navigateBack = navigateBack
    )
}

@Composable
fun BreatheScreen(
    state: BreatheState,
    onAction: (BreatheAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    navigateBack: () -> Unit
) {
    val config = currentDeviceConfiguration()
    val canOpenAppSettings = rememberPermissionController().canOpenAppSettings
    val isScreenUpright = remember { PlatformUtils.isComputer() }
    val hapticFeedback = rememberAppHaptic()
    val isRunning = state.phase.isRunning

    if (isRunning) {
        KeepScreenOnEffect()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onAction(BreatheAction.OnScreenStopped) }

    MicrophonePermissionResumeEffect { permissionState ->
        onAction(BreatheAction.OnMicrophonePermissionChecked(permissionState))
    }

    MicrophonePermissionEffect(isEnabled = state.isRequestingMicrophone) { permissionState ->
        onAction(BreatheAction.OnMicrophonePermissionResolved(permissionState))
    }

    if (state.showClearMeasuresDialog) {
        NimbatDialog(
            onDismissRequest = { onAction(BreatheAction.OnClearMeasuresDismissed) },
            title = stringResource(Res.string.clear_measures_title),
            message = stringResource(Res.string.clear_measures_message),
            confirmText = stringResource(Res.string.clear),
            onConfirm = { onAction(BreatheAction.OnClearMeasuresConfirmed) },
            dismissText = stringResource(Res.string.cancel),
            isDestructive = true
        )
    }

    NimbatScaffold(
        snackbarHostState = snackbarHostState.takeIf { !isRunning },
        topBar = {
            val backLabel = stringResource(Res.string.back)

            NimbatTopAppBar(
                title = stringResource(Res.string.breathe),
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
            when (config) {
                DeviceConfiguration.MOBILE_PORTRAIT,
                DeviceConfiguration.TABLET_PORTRAIT -> {
                    SinglePaneBreathe(
                        state = state,
                        configuration = config,
                        canOpenAppSettings = canOpenAppSettings,
                        isScreenUpright = isScreenUpright,
                        topInset = topInset,
                        bottomInset = bottomInset,
                        onAction = onAction
                    )
                }

                DeviceConfiguration.MOBILE_LANDSCAPE,
                DeviceConfiguration.TABLET_LANDSCAPE,
                DeviceConfiguration.DESKTOP -> {
                    TwoPaneBreathe(
                        state = state,
                        configuration = config,
                        canOpenAppSettings = canOpenAppSettings,
                        isScreenUpright = isScreenUpright,
                        topInset = topInset,
                        bottomInset = bottomInset,
                        onAction = onAction
                    )
                }
            }
        }
    }

    if (isRunning) {
        val onStopClick = {
            hapticFeedback(AppHaptic.ImpactLight)
            onAction(BreatheAction.OnStopClick)
        }

        NimbatFullScreenDialog(onDismissRequest = onStopClick) {
            NimbatTheme(darkTheme = true, pureBlack = true) {
                // The dialog covers the screen's own scaffold, so this one only hosts the flashes
                NimbatScaffold(
                    snackbarHostState = snackbarHostState,
                    applyHorizontalInsets = false
                ) {
                    MeasuringOverlay(state = state, configuration = config, onStopClick = onStopClick)
                }
            }
        }
    }
}

@PreviewLightDark
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800)
@Composable
private fun BreatheScreenPreview() {
    NimbatTheme {
        BreatheScreen(
            state = BreatheState(
                microphonePermission = PermissionState.GRANTED,
                measures = persistentListOf(
                    BreatheMeasureUi(id = 1, measuredAtMillis = 0L, durationMillis = 95_000L, breathsPerMinute = 14)
                )
            ),
            onAction = {},
            snackbarHostState = remember { SnackbarHostState() },
            navigateBack = {}
        )
    }
}
