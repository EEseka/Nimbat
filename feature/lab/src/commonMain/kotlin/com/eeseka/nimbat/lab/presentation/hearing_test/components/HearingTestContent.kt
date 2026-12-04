package com.eeseka.nimbat.lab.presentation.hearing_test.components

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.lab.presentation.hearing_test.HearingTestAction
import com.eeseka.nimbat.lab.presentation.hearing_test.HearingTestState
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.hearing_test_caption
import nimbat.feature.lab.generated.resources.start
import org.jetbrains.compose.resources.stringResource

@Composable
fun SinglePaneHearingTest(
    state: HearingTestState,
    configuration: DeviceConfiguration,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (HearingTestAction) -> Unit,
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
        HearingTestHero(
            configuration = configuration,
            modifier = Modifier
                .fillMaxWidth()
                .height(416.dp)
        )
        HearingTestControls(onAction = onAction)
        LastHearingResult(
            result = state.lastResult,
            onClearClick = { onAction(HearingTestAction.OnClearResultClick) },
            modifier = Modifier.padding(top = 24.dp)
        )
    }
}

@Composable
fun TwoPaneHearingTest(
    state: HearingTestState,
    configuration: DeviceConfiguration,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (HearingTestAction) -> Unit,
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
            HearingTestHero(
                configuration = configuration,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
            HearingTestControls(onAction = onAction)
        }

        LastHearingResult(
            result = state.lastResult,
            onClearClick = { onAction(HearingTestAction.OnClearResultClick) },
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, top = topInset, end = 24.dp, bottom = bottomInset)
        )
    }
}

@Composable
private fun HearingTestControls(onAction: (HearingTestAction) -> Unit) {
    val hapticFeedback = rememberAppHaptic()

    NimbatButton(
        text = stringResource(Res.string.start),
        onClick = {
            hapticFeedback(AppHaptic.ImpactMedium)
            onAction(HearingTestAction.OnStartClick)
        },
        style = NimbatButtonStyle.CONTRAST_PRIMARY
    )

    NimbatText(
        text = stringResource(Res.string.hearing_test_caption),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}
