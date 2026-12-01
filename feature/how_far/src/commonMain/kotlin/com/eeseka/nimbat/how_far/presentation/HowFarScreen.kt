package com.eeseka.nimbat.how_far.presentation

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
import com.eeseka.nimbat.core.presentation.util.currentDeviceConfiguration
import com.eeseka.nimbat.how_far.presentation.components.HowFarHosting
import com.eeseka.nimbat.how_far.presentation.components.SinglePaneHowFar
import com.eeseka.nimbat.how_far.presentation.components.TwoPaneHowFar
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.how_far.generated.resources.Res
import nimbat.feature.how_far.generated.resources.back
import nimbat.feature.how_far.generated.resources.how_far
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HowFarRoot(
    hostName: String?,
    navigateBack: () -> Unit,
    viewModel: HowFarViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionController = rememberPermissionController()
    val hapticFeedback = rememberAppHaptic()

    LaunchedEffect(hostName) {
        viewModel.onAction(HowFarAction.OnOpened(hostName))
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            HowFarEvent.GuestConnected -> hapticFeedback(AppHaptic.Success)
            HowFarEvent.ContactLost -> hapticFeedback(AppHaptic.ImpactMedium)

            is HowFarEvent.Error -> {
                snackbarHostState.showFlashMessage(
                    message = event.message.asStringAsync(),
                    type = NimbatFlashType.Error
                )
            }

            HowFarEvent.OpenMicrophoneSettings -> permissionController.openAppSettings()
        }
    }

    HowFarScreen(
        state = state,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        navigateBack = navigateBack
    )
}

@Composable
fun HowFarScreen(
    state: HowFarState,
    onAction: (HowFarAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    navigateBack: () -> Unit
) {
    val config = currentDeviceConfiguration()
    val canOpenAppSettings = rememberPermissionController().canOpenAppSettings
    val hapticFeedback = rememberAppHaptic()

    KeepScreenOnEffect()

    LifecycleEventEffect(Lifecycle.Event.ON_START) { onAction(HowFarAction.OnScreenStarted) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onAction(HowFarAction.OnScreenStopped) }

    MicrophonePermissionResumeEffect { permissionState ->
        onAction(HowFarAction.OnMicrophonePermissionChecked(permissionState))
    }

    MicrophonePermissionEffect(isEnabled = state.isRequestingMicrophone) { permissionState ->
        onAction(HowFarAction.OnMicrophonePermissionResolved(permissionState))
    }

    NimbatScaffold(
        snackbarHostState = snackbarHostState,
        topBar = {
            val backLabel = stringResource(Res.string.back)

            NimbatTopAppBar(
                title = stringResource(Res.string.how_far),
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
            when {
                state.partnerName == null -> HowFarHosting(
                    state = state,
                    canOpenAppSettings = canOpenAppSettings,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    onAction = onAction
                )

                config == DeviceConfiguration.MOBILE_PORTRAIT || config == DeviceConfiguration.TABLET_PORTRAIT -> {
                    SinglePaneHowFar(
                        state = state,
                        configuration = config,
                        canOpenAppSettings = canOpenAppSettings,
                        topInset = topInset,
                        bottomInset = bottomInset,
                        onAction = onAction
                    )
                }

                else -> TwoPaneHowFar(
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
private fun HowFarScreenPreview() {
    NimbatTheme {
        HowFarScreen(
            state = HowFarState(
                microphonePermission = PermissionState.GRANTED,
                partnerName = "Emma's iPhone",
                meters = 1.24,
                readings = persistentListOf(1.02, 1.05, 1.04, 1.21, 1.24)
            ),
            onAction = {},
            snackbarHostState = remember { SnackbarHostState() },
            navigateBack = {}
        )
    }
}
