package com.eeseka.nimbat.home.presentation.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatIconButton
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatScaffold
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.NimbatFlashType
import com.eeseka.nimbat.core.design_system.components.modals_and_overlays.showFlashMessage
import com.eeseka.nimbat.core.design_system.components.navigation.NimbatIosBarButtonItem
import com.eeseka.nimbat.core.design_system.components.navigation.NimbatTopAppBar
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.pairing.components.HostWaiting
import com.eeseka.nimbat.core.presentation.permissions.MicrophonePermissionEffect
import com.eeseka.nimbat.core.presentation.permissions.MicrophonePermissionResumeEffect
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.core.presentation.permissions.rememberPermissionController
import com.eeseka.nimbat.core.presentation.util.KeepScreenOnEffect
import com.eeseka.nimbat.core.presentation.util.ObserveAsEvents
import com.eeseka.nimbat.home.presentation.mappers.getTitle
import com.eeseka.nimbat.home.presentation.model.HomeFeature
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.home.generated.resources.Res
import nimbat.feature.home.generated.resources.allow_microphone
import nimbat.feature.home.generated.resources.back
import nimbat.feature.home.generated.resources.coming_soon
import nimbat.feature.home.generated.resources.connected_to
import nimbat.feature.home.generated.resources.microphone_blocked
import nimbat.feature.home.generated.resources.microphone_blocked_message
import nimbat.feature.home.generated.resources.open_settings
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FeaturePlaceholderRoot(
    feature: HomeFeature,
    hostName: String?,
    navigateBack: () -> Unit,
    viewModel: FeaturePlaceholderViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionController = rememberPermissionController()
    val hapticFeedback = rememberAppHaptic()

    LaunchedEffect(feature, hostName) {
        viewModel.onAction(FeaturePlaceholderAction.OnOpened(feature, hostName))
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            FeaturePlaceholderEvent.GuestConnected -> hapticFeedback(AppHaptic.Success)

            is FeaturePlaceholderEvent.Error -> {
                snackbarHostState.showFlashMessage(
                    message = event.message.asStringAsync(),
                    type = NimbatFlashType.Error
                )
            }

            FeaturePlaceholderEvent.OpenMicrophoneSettings -> permissionController.openAppSettings()
        }
    }

    FeaturePlaceholderScreen(
        state = state,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        navigateBack = navigateBack
    )
}

@Composable
fun FeaturePlaceholderScreen(
    state: FeaturePlaceholderState,
    onAction: (FeaturePlaceholderAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    navigateBack: () -> Unit
) {
    val hapticFeedback = rememberAppHaptic()
    val canOpenAppSettings = rememberPermissionController().canOpenAppSettings
    val isHosting = state.code.isNotEmpty()

    if (isHosting) {
        KeepScreenOnEffect()

        MicrophonePermissionResumeEffect { permissionState ->
            onAction(FeaturePlaceholderAction.OnMicrophonePermissionChecked(permissionState))
        }

        MicrophonePermissionEffect(isEnabled = state.isRequestingMicrophone) { permissionState ->
            onAction(FeaturePlaceholderAction.OnMicrophonePermissionResolved(permissionState))
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { onAction(FeaturePlaceholderAction.OnScreenStarted) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onAction(FeaturePlaceholderAction.OnScreenStopped) }

    NimbatScaffold(
        snackbarHostState = snackbarHostState,
        topBar = {
            val backLabel = stringResource(Res.string.back)

            NimbatTopAppBar(
                title = state.feature?.getTitle().orEmpty(),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(scaffoldPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            val permission = state.microphonePermission
            when {
                state.hostName != null -> NimbatText(
                    text = stringResource(Res.string.connected_to, state.hostName),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                isHosting && permission != null && permission != PermissionState.GRANTED -> {
                    NimbatText(
                        text = stringResource(Res.string.microphone_blocked),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    NimbatText(
                        text = stringResource(Res.string.microphone_blocked_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (permission != PermissionState.PERMANENTLY_DENIED || canOpenAppSettings) {
                        NimbatButton(
                            text = stringResource(
                                if (permission == PermissionState.PERMANENTLY_DENIED) Res.string.open_settings
                                else Res.string.allow_microphone
                            ),
                            onClick = {
                                hapticFeedback(AppHaptic.ImpactMedium)
                                onAction(FeaturePlaceholderAction.OnAllowMicrophoneClick)
                            },
                            isLoading = state.isRequestingMicrophone,
                            modifier = Modifier
                                .widthIn(max = 480.dp)
                                .fillMaxWidth()
                        )
                    }
                }

                isHosting -> HostWaiting(
                    code = state.code,
                    guestNames = state.guestNames,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            NimbatText(
                text = stringResource(Res.string.coming_soon),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun FeaturePlaceholderScreenPreview() {
    NimbatTheme {
        FeaturePlaceholderScreen(
            state = FeaturePlaceholderState(
                feature = HomeFeature.HOW_FAR,
                code = "4821",
                microphonePermission = PermissionState.GRANTED
            ),
            onAction = {},
            snackbarHostState = remember { SnackbarHostState() },
            navigateBack = {}
        )
    }
}
