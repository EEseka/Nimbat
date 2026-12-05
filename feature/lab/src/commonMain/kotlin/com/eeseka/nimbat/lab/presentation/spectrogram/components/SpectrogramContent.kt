package com.eeseka.nimbat.lab.presentation.spectrogram.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.lab.presentation.spectrogram.SpectrogramAction
import com.eeseka.nimbat.lab.presentation.spectrogram.SpectrogramState
import com.eeseka.nimbat.lab.presentation.util.formatPitch
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.loudest_pitch
import nimbat.feature.lab.generated.resources.nothing_stands_out
import nimbat.feature.lab.generated.resources.play_the_tone
import nimbat.feature.lab.generated.resources.spectrogram_hint
import nimbat.feature.lab.generated.resources.spectrogram_tone_hint
import nimbat.feature.lab.generated.resources.spectrogram_tone_safari_hint
import nimbat.feature.lab.generated.resources.stop_the_tone
import nimbat.feature.lab.generated.resources.try_again
import org.jetbrains.compose.resources.stringResource

@Composable
fun SinglePaneSpectrogram(
    state: SpectrogramState,
    canOpenAppSettings: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (SpectrogramAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .padding(start = 16.dp, top = topInset, end = 16.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LiveSpectrogram(state = state, modifier = Modifier.weight(1f).fillMaxWidth())
        SpectrogramControls(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
    }
}

@Composable
fun TwoPaneSpectrogram(
    state: SpectrogramState,
    canOpenAppSettings: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (SpectrogramAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 24.dp, top = topInset, end = 24.dp, bottom = bottomInset),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        LiveSpectrogram(state = state, modifier = Modifier.weight(1.4f).fillMaxHeight())

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.weight(1f))
            SpectrogramControls(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun LiveSpectrogram(state: SpectrogramState, modifier: Modifier = Modifier) {
    NimbatCard(
        containerColor = Color.Black,
        contentColor = Color.White,
        modifier = modifier
    ) {
        SpectrogramView(
            recentColumns = state.recentColumns,
            columnCount = state.columnCount,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun SpectrogramControls(
    state: SpectrogramState,
    canOpenAppSettings: Boolean,
    onAction: (SpectrogramAction) -> Unit
) {
    val hapticFeedback = rememberAppHaptic()
    val permission = state.microphonePermission

    SpectrogramProblemMessage(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)

    if (permission == null || permission == PermissionState.GRANTED) {
        if (!state.isFailed) {
            LoudestPitch(loudestHz = state.loudestHz)

            NimbatText(
                text = stringResource(
                    when {
                        !state.isTonePlaying -> Res.string.spectrogram_hint
                        state.canHearOwnTone -> Res.string.spectrogram_tone_hint
                        else -> Res.string.spectrogram_tone_safari_hint
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        NimbatButton(
            text = stringResource(
                when {
                    state.isFailed -> Res.string.try_again
                    state.isTonePlaying -> Res.string.stop_the_tone
                    else -> Res.string.play_the_tone
                }
            ),
            onClick = {
                hapticFeedback(AppHaptic.ImpactMedium)
                onAction(if (state.isFailed) SpectrogramAction.OnTryAgainClick else SpectrogramAction.OnToneClick)
            },
            style = NimbatButtonStyle.CONTRAST_PRIMARY,
            enabled = permission == PermissionState.GRANTED,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LoudestPitch(loudestHz: Double?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NimbatText(
            text = stringResource(Res.string.loudest_pitch),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )

        AnimatedContent(
            targetState = loudestHz?.let { formatPitch(it) },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "loudest_pitch"
        ) { pitch ->
            NimbatText(
                text = pitch ?: stringResource(Res.string.nothing_stands_out),
                style = if (pitch == null) {
                    MaterialTheme.typography.bodyMedium
                } else {
                    MaterialTheme.typography.labelMedium.copy(fontSize = 28.sp, lineHeight = 36.sp)
                },
                fontWeight = if (pitch == null) FontWeight.Normal else FontWeight.Bold,
                color = if (pitch == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onBackground
                }
            )
        }
    }
}
