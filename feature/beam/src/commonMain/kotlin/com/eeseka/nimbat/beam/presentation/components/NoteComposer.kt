package com.eeseka.nimbat.beam.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.beam.presentation.BeamAction
import com.eeseka.nimbat.beam.presentation.BeamState
import com.eeseka.nimbat.beam.presentation.model.BeamPhase
import com.eeseka.nimbat.beam.presentation.util.noteInput
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatTextField
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import nimbat.feature.beam.generated.resources.Res
import nimbat.feature.beam.generated.resources.note_helper
import nimbat.feature.beam.generated.resources.note_helper_empty
import nimbat.feature.beam.generated.resources.note_helper_full
import nimbat.feature.beam.generated.resources.note_placeholder
import nimbat.feature.beam.generated.resources.send
import org.jetbrains.compose.resources.stringResource

@Composable
fun NoteComposer(
    state: BeamState,
    onAction: (BeamAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = rememberAppHaptic()
    val isBlank = state.noteTextState.text.isBlank()
    val isSoundBusy = state.phase == BeamPhase.SENDING || state.phase == BeamPhase.INCOMING

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NimbatTextField(
            state = state.noteTextState,
            placeholder = stringResource(Res.string.note_placeholder),
            helperText = when {
                isBlank -> stringResource(Res.string.note_helper_empty)
                state.noteFill >= 1f -> stringResource(Res.string.note_helper_full, state.airtimeSeconds)
                else -> stringResource(Res.string.note_helper, state.airtimeSeconds)
            },
            singleLine = false,
            maxLines = 4,
            inputTransformation = noteInput,
            modifier = Modifier.fillMaxWidth()
        )
        NoteFillBar(fill = state.noteFill)
        NimbatButton(
            text = stringResource(Res.string.send),
            onClick = {
                hapticFeedback(AppHaptic.ImpactMedium)
                onAction(BeamAction.OnSendClick)
            },
            style = NimbatButtonStyle.CONTRAST_PRIMARY,
            enabled = !isBlank && !isSoundBusy
        )
    }
}

@Composable
private fun NoteFillBar(fill: Float) {
    val animatedFill by animateFloatAsState(targetValue = fill.coerceIn(0f, 1f), label = "note_fill")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val bar = if (fill >= 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
    ) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(color = track, cornerRadius = radius)
        if (animatedFill > 0f) {
            drawRoundRect(color = bar, size = size.copy(width = size.width * animatedFill), cornerRadius = radius)
        }
    }
}

@PreviewLightDark
@Composable
private fun NoteComposerPreview() {
    NimbatTheme {
        NoteComposer(
            state = BeamState(partnerName = "Kitchen MacBook"),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)
        )
    }
}
