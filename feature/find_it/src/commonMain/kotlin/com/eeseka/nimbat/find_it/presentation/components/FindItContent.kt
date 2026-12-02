package com.eeseka.nimbat.find_it.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.presentation.pairing.components.HostWaiting
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.find_it.presentation.FindItAction
import com.eeseka.nimbat.find_it.presentation.FindItState
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.find_it.generated.resources.Res
import nimbat.feature.find_it.generated.resources.hider_hint
import nimbat.feature.find_it.generated.resources.start
import org.jetbrains.compose.resources.stringResource

@Composable
fun FindItHosting(
    state: FindItState,
    canOpenAppSettings: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (FindItAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, top = topInset, end = 24.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FindItProblemMessage(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
        if (state.microphonePermission == PermissionState.GRANTED && !state.hasStopped) {
            HostWaiting(
                code = state.code,
                guestNames = persistentListOf(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun FindItPlaying(
    state: FindItState,
    configuration: DeviceConfiguration,
    canOpenAppSettings: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (FindItAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .padding(start = 16.dp, top = topInset, end = 16.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FindItHero(
            state = state,
            configuration = configuration,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
        FindItControls(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
    }
}

@Composable
private fun FindItControls(
    state: FindItState,
    canOpenAppSettings: Boolean,
    onAction: (FindItAction) -> Unit
) {
    val hapticFeedback = rememberAppHaptic()

    FindItProblemMessage(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)

    if (state.microphonePermission != PermissionState.GRANTED || state.hasStopped) return

    if (state.isHost) {
        NimbatText(
            text = stringResource(Res.string.hider_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        NimbatButton(
            text = stringResource(Res.string.start),
            onClick = {
                hapticFeedback(AppHaptic.ImpactMedium)
                onAction(FindItAction.OnStartClick)
            },
            style = NimbatButtonStyle.CONTRAST_PRIMARY,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
