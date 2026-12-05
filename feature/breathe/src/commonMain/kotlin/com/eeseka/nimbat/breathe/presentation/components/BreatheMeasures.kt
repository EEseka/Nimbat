package com.eeseka.nimbat.breathe.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import com.eeseka.nimbat.breathe.presentation.model.BreatheMeasureUi
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.domain.breathe.BreatheStorage
import com.eeseka.nimbat.core.presentation.util.toDurationLabel
import com.eeseka.nimbat.core.presentation.util.toShortDateTimeLabel
import nimbat.feature.breathe.generated.resources.Res
import nimbat.feature.breathe.generated.resources.breaths_a_minute
import nimbat.feature.breathe.generated.resources.clear
import nimbat.feature.breathe.generated.resources.measures
import nimbat.feature.breathe.generated.resources.measures_empty
import nimbat.feature.breathe.generated.resources.measures_kept
import org.jetbrains.compose.resources.stringResource

@Composable
fun BreatheMeasuresHeader(
    hasMeasures: Boolean,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            NimbatText(
                text = stringResource(Res.string.measures),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (hasMeasures) {
                NimbatText(
                    text = stringResource(Res.string.measures_kept, BreatheStorage.MEASURES_KEPT),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (hasMeasures) {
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
fun BreatheMeasuresEmpty(modifier: Modifier = Modifier) {
    NimbatText(
        text = stringResource(Res.string.measures_empty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
fun BreatheMeasureCard(
    measure: BreatheMeasureUi,
    modifier: Modifier = Modifier
) {
    val details = "${measure.measuredAtMillis.toShortDateTimeLabel()} · ${measure.durationMillis.toDurationLabel()}"

    NimbatCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // At least this wide, so the words line up whatever the number's width
            NimbatText(
                text = measure.breathsPerMinute.toString(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 64.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                NimbatText(
                    text = stringResource(Res.string.breaths_a_minute),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                NimbatText(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BreatheMeasureCardPreview() {
    NimbatTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
            BreatheMeasuresHeader(hasMeasures = true, onClearClick = {})
            BreatheMeasureCard(
                measure = BreatheMeasureUi(
                    id = 1,
                    measuredAtMillis = 0L,
                    durationMillis = 95_000L,
                    breathsPerMinute = 14
                ),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
