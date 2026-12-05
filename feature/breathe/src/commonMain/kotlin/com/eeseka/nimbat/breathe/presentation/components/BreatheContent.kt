package com.eeseka.nimbat.breathe.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.breathe.presentation.BreatheAction
import com.eeseka.nimbat.breathe.presentation.BreatheState
import com.eeseka.nimbat.breathe.presentation.model.BreathePhase
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import nimbat.feature.breathe.generated.resources.Res
import nimbat.feature.breathe.generated.resources.not_a_medical_device
import nimbat.feature.breathe.generated.resources.start
import nimbat.feature.breathe.generated.resources.try_again
import org.jetbrains.compose.resources.stringResource

@Composable
fun SinglePaneBreathe(
    state: BreatheState,
    configuration: DeviceConfiguration,
    canOpenAppSettings: Boolean,
    isScreenUpright: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (BreatheAction) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = topInset, end = 16.dp, bottom = bottomInset)
    ) {
        item(key = "setup") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                BreatheHero(
                    configuration = configuration,
                    isScreenUpright = isScreenUpright,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(416.dp)
                )
                BreatheControls(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
            }
        }
        breatheMeasures(state = state, onAction = onAction, topPadding = 40.dp)
    }
}

@Composable
fun TwoPaneBreathe(
    state: BreatheState,
    configuration: DeviceConfiguration,
    canOpenAppSettings: Boolean,
    isScreenUpright: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (BreatheAction) -> Unit,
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
            BreatheHero(
                configuration = configuration,
                isScreenUpright = isScreenUpright,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
            BreatheControls(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(start = 24.dp, top = topInset, end = 24.dp, bottom = bottomInset)
        ) {
            breatheMeasures(state = state, onAction = onAction, topPadding = 0.dp)
        }
    }
}

@Composable
private fun BreatheControls(
    state: BreatheState,
    canOpenAppSettings: Boolean,
    onAction: (BreatheAction) -> Unit
) {
    val hapticFeedback = rememberAppHaptic()

    BreatheProblemMessage(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)

    val permission = state.microphonePermission
    if (state.canHearOwnTone && (permission == null || permission == PermissionState.GRANTED)) {
        NimbatButton(
            text = stringResource(if (state.phase == BreathePhase.FAILED) Res.string.try_again else Res.string.start),
            onClick = {
                hapticFeedback(AppHaptic.ImpactMedium)
                onAction(BreatheAction.OnStartClick)
            },
            style = NimbatButtonStyle.CONTRAST_PRIMARY,
            enabled = permission == PermissionState.GRANTED
        )
    }

    NimbatText(
        text = stringResource(Res.string.not_a_medical_device),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

private fun LazyListScope.breatheMeasures(
    state: BreatheState,
    onAction: (BreatheAction) -> Unit,
    topPadding: Dp
) {
    item(key = "measures_header") {
        BreatheMeasuresHeader(
            hasMeasures = state.measures.isNotEmpty(),
            onClearClick = { onAction(BreatheAction.OnClearMeasuresClick) },
            modifier = Modifier.padding(top = topPadding, bottom = 8.dp)
        )
    }
    if (state.measures.isEmpty()) {
        item(key = "measures_empty") {
            BreatheMeasuresEmpty(modifier = Modifier.fillMaxWidth())
        }
    }
    items(items = state.measures, key = { it.id }) { measure ->
        BreatheMeasureCard(
            measure = measure,
            modifier = Modifier
                .padding(bottom = 12.dp)
                .animateItem()
        )
    }
}
