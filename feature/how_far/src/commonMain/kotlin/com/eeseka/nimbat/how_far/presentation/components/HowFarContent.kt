package com.eeseka.nimbat.how_far.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.presentation.pairing.components.HostWaiting
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.how_far.presentation.HowFarAction
import com.eeseka.nimbat.how_far.presentation.HowFarState
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.how_far.generated.resources.Res
import nimbat.feature.how_far.generated.resources.placement_hint
import org.jetbrains.compose.resources.stringResource

@Composable
fun HowFarHosting(
    state: HowFarState,
    canOpenAppSettings: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (HowFarAction) -> Unit,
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
        HowFarProblemMessage(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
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
fun SinglePaneHowFar(
    state: HowFarState,
    configuration: DeviceConfiguration,
    canOpenAppSettings: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (HowFarAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = topInset, end = 16.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        HowFarHero(
            state = state,
            configuration = configuration,
            modifier = Modifier
                .fillMaxWidth()
                .height(416.dp)
        )
        HowFarControls(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
        DistanceGraph(
            readings = state.readings,
            units = state.units,
            fillsHeight = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
        )
    }
}

@Composable
fun TwoPaneHowFar(
    state: HowFarState,
    configuration: DeviceConfiguration,
    canOpenAppSettings: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (HowFarAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(start = 24.dp, top = topInset, end = 24.dp, bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HowFarHero(
                state = state,
                configuration = configuration,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
            HowFarControls(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
        }

        DistanceGraph(
            readings = state.readings,
            units = state.units,
            fillsHeight = state.readings.isNotEmpty(),
            modifier = Modifier
                .weight(1.2f)
                .padding(start = 24.dp, top = topInset, end = 24.dp, bottom = bottomInset)
                .then(if (state.readings.isNotEmpty()) Modifier.fillMaxHeight() else Modifier)
        )
    }
}

@Composable
private fun HowFarControls(
    state: HowFarState,
    canOpenAppSettings: Boolean,
    onAction: (HowFarAction) -> Unit
) {
    HowFarProblemMessage(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)

    if (state.microphonePermission == PermissionState.GRANTED && !state.hasStopped) {
        NimbatText(
            text = stringResource(Res.string.placement_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
