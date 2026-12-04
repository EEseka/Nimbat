package com.eeseka.nimbat.lab.presentation.hearing_test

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
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.core.presentation.util.KeepScreenOnEffect
import com.eeseka.nimbat.core.presentation.util.ObserveAsEvents
import com.eeseka.nimbat.core.presentation.util.currentDeviceConfiguration
import com.eeseka.nimbat.lab.presentation.hearing_test.components.HearingTestOverlay
import com.eeseka.nimbat.lab.presentation.hearing_test.components.SinglePaneHearingTest
import com.eeseka.nimbat.lab.presentation.hearing_test.components.TwoPaneHearingTest
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingResultUi
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.back
import nimbat.feature.lab.generated.resources.cancel
import nimbat.feature.lab.generated.resources.clear
import nimbat.feature.lab.generated.resources.clear_result_message
import nimbat.feature.lab.generated.resources.clear_result_title
import nimbat.feature.lab.generated.resources.hearing_test
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HearingTestRoot(
    navigateBack: () -> Unit,
    viewModel: HearingTestViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val hapticFeedback = rememberAppHaptic()

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            HearingTestEvent.RoundPassed -> hapticFeedback(AppHaptic.ImpactMedium)
            HearingTestEvent.TestFinished -> hapticFeedback(AppHaptic.Success)
            HearingTestEvent.WrongSlot -> hapticFeedback(AppHaptic.Error)

            is HearingTestEvent.Error -> {
                snackbarHostState.showFlashMessage(
                    message = event.message.asStringAsync(),
                    type = NimbatFlashType.Error
                )
            }
        }
    }

    HearingTestScreen(
        state = state,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        navigateBack = navigateBack
    )
}

@Composable
fun HearingTestScreen(
    state: HearingTestState,
    onAction: (HearingTestAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    navigateBack: () -> Unit
) {
    val config = currentDeviceConfiguration()
    val hapticFeedback = rememberAppHaptic()
    val isRunning = state.phase.isRunning

    if (isRunning) {
        KeepScreenOnEffect()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onAction(HearingTestAction.OnScreenStopped) }

    if (state.showClearResultDialog) {
        NimbatDialog(
            onDismissRequest = { onAction(HearingTestAction.OnClearResultDismissed) },
            title = stringResource(Res.string.clear_result_title),
            message = stringResource(Res.string.clear_result_message),
            confirmText = stringResource(Res.string.clear),
            onConfirm = { onAction(HearingTestAction.OnClearResultConfirmed) },
            dismissText = stringResource(Res.string.cancel),
            isDestructive = true
        )
    }

    NimbatScaffold(
        snackbarHostState = snackbarHostState.takeIf { !isRunning },
        topBar = {
            val backLabel = stringResource(Res.string.back)

            NimbatTopAppBar(
                title = stringResource(Res.string.hearing_test),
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
                    SinglePaneHearingTest(
                        state = state,
                        configuration = config,
                        topInset = topInset,
                        bottomInset = bottomInset,
                        onAction = onAction
                    )
                }

                DeviceConfiguration.MOBILE_LANDSCAPE,
                DeviceConfiguration.TABLET_LANDSCAPE,
                DeviceConfiguration.DESKTOP -> {
                    TwoPaneHearingTest(
                        state = state,
                        configuration = config,
                        topInset = topInset,
                        bottomInset = bottomInset,
                        onAction = onAction
                    )
                }
            }
        }
    }

    if (isRunning) {
        NimbatFullScreenDialog(onDismissRequest = { onAction(HearingTestAction.OnStopClick) }) {
            NimbatTheme(darkTheme = true, pureBlack = true) {
                NimbatScaffold(
                    snackbarHostState = snackbarHostState,
                    applyHorizontalInsets = false
                ) {
                    HearingTestOverlay(state = state, configuration = config, onAction = onAction)
                }
            }
        }
    }
}

@PreviewLightDark
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800)
@Composable
private fun HearingTestScreenPreview() {
    NimbatTheme {
        HearingTestScreen(
            state = HearingTestState(
                lastResult = HearingResultUi(highestHeardHz = 16_000.0, testedAtMillis = 0L)
            ),
            onAction = {},
            snackbarHostState = remember { SnackbarHostState() },
            navigateBack = {}
        )
    }
}
