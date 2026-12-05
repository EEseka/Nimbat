package com.eeseka.nimbat.lab.presentation.hearing_test.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.EarOff
import com.composables.icons.lucide.Lucide
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.util.toShortDateTimeLabel
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingResultUi
import com.eeseka.nimbat.lab.presentation.util.formatKilohertz
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.clear
import nimbat.feature.lab.generated.resources.highest_heard
import nimbat.feature.lab.generated.resources.last_result
import nimbat.feature.lab.generated.resources.last_result_empty
import nimbat.feature.lab.generated.resources.none_heard
import org.jetbrains.compose.resources.stringResource

@Composable
fun LastHearingResult(
    result: HearingResultUi?,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        LastResultHeader(
            hasResult = result != null,
            onClearClick = onClearClick,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        if (result == null) {
            NimbatText(
                text = stringResource(Res.string.last_result_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            HearingResultCard(result = result)
        }
    }
}

@Composable
private fun LastResultHeader(
    hasResult: Boolean,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NimbatText(
            text = stringResource(Res.string.last_result),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        if (hasResult) {
            ClearAction(onClick = onClearClick)
        }
    }
}

@Composable
private fun ClearAction(onClick: () -> Unit) {
    val hapticFeedback = rememberAppHaptic()

    NimbatText(
        text = stringResource(Res.string.clear),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Button) {
                hapticFeedback(AppHaptic.ImpactLight)
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun HearingResultCard(result: HearingResultUi) {
    val highest = result.highestHeardHz

    NimbatCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.widthIn(min = 64.dp), contentAlignment = Alignment.Center) {
                if (highest == null) {
                    Icon(
                        imageVector = Lucide.EarOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(36.dp)
                    )
                } else {
                    NimbatText(
                        text = formatKilohertz(highest),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                NimbatText(
                    text = stringResource(if (highest == null) Res.string.none_heard else Res.string.highest_heard),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                NimbatText(
                    text = result.testedAtMillis.toShortDateTimeLabel(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun LastHearingResultPreview() {
    NimbatTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            LastHearingResult(
                result = HearingResultUi(highestHeardHz = 17_000.0, testedAtMillis = 0L),
                onClearClick = {}
            )
            LastHearingResult(result = null, onClearClick = {})
        }
    }
}
