package com.eeseka.nimbat.find_it.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Volume2
import com.composables.icons.lucide.VolumeOff
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatTonalIconButton
import com.eeseka.nimbat.core.design_system.components.layouts.safeArea
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.find_it.presentation.FindItAction
import com.eeseka.nimbat.find_it.presentation.FindItState
import com.eeseka.nimbat.find_it.presentation.mappers.getTitle
import com.eeseka.nimbat.find_it.presentation.model.HeatBand
import com.eeseka.nimbat.find_it.presentation.model.HuntPhase
import com.eeseka.nimbat.find_it.presentation.util.formatHuntTime
import com.eeseka.nimbat.find_it.presentation.util.heatColor
import com.eeseka.nimbat.find_it.presentation.util.heatStops
import nimbat.feature.find_it.generated.resources.Res
import nimbat.feature.find_it.generated.resources.cant_hear_it
import nimbat.feature.find_it.generated.resources.cant_hear_it_hunting_message
import nimbat.feature.find_it.generated.resources.done
import nimbat.feature.find_it.generated.resources.give_up
import nimbat.feature.find_it.generated.resources.got_it
import nimbat.feature.find_it.generated.resources.spotted
import nimbat.feature.find_it.generated.resources.spotted_message
import nimbat.feature.find_it.generated.resources.step_hint
import nimbat.feature.find_it.generated.resources.step_hint_beep
import nimbat.feature.find_it.generated.resources.turn_beep_off
import nimbat.feature.find_it.generated.resources.turn_beep_on
import org.jetbrains.compose.resources.stringResource

private val MAX_VISUAL_SIZE = 320.dp

private const val TALL_VISUAL_HEIGHT_FRACTION = 0.4f

private const val HEAT_FADE_MILLIS = 1_000

@Composable
fun HuntOverlay(
    state: FindItState,
    configuration: DeviceConfiguration,
    onAction: (FindItAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = rememberAppHaptic()
    val isSpotted = state.huntPhase == HuntPhase.SPOTTED
    val heat by animateColorAsState(
        targetValue = heatColor(if (isSpotted) 1f else state.heat, heatStops),
        animationSpec = tween(HEAT_FADE_MILLIS),
        label = "find_it_heat"
    )
    val onHeat = MaterialTheme.colorScheme.extended.onAmberContainer

    Box(modifier = modifier.fillMaxSize().background(heat)) {
        HuntOverlayLayout(
            configuration = configuration,
            visual = { size ->
                FindItScene(
                    configuration = configuration,
                    heat = state.heat,
                    isSpotted = isSpotted,
                    isToneHeard = state.isToneHeard,
                    color = onHeat,
                    screenColor = heat,
                    modifier = Modifier.size(size)
                )
            },
            words = { HuntWords(state = state, color = onHeat) },
            buttons = { HuntButtons(state = state, onAction = onAction) }
        )

        NimbatTonalIconButton(
            onClick = {
                hapticFeedback(AppHaptic.ImpactLight)
                onAction(FindItAction.OnBeepClick)
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeArea)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = if (state.isBeepOn) Lucide.Volume2 else Lucide.VolumeOff,
                contentDescription = stringResource(
                    if (state.isBeepOn) Res.string.turn_beep_off else Res.string.turn_beep_on
                )
            )
        }
    }
}

@Composable
private fun HuntWords(state: FindItState, color: Color) {
    val isSpotted = state.huntPhase == HuntPhase.SPOTTED
    val title = when {
        isSpotted -> stringResource(Res.string.spotted)
        !state.isToneHeard -> stringResource(Res.string.cant_hear_it)
        else -> state.heatBand.getTitle()
    }
    val body = when {
        isSpotted -> stringResource(Res.string.spotted_message, formatHuntTime(state.huntSeconds))
        !state.isToneHeard -> stringResource(Res.string.cant_hear_it_hunting_message)
        state.isBeepOn -> stringResource(Res.string.step_hint_beep)
        else -> stringResource(Res.string.step_hint)
    }

    if (!isSpotted) {
        NimbatText(
            text = formatHuntTime(state.huntSeconds),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 20.sp),
            fontWeight = FontWeight.Bold,
            color = color
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
    AnimatedContent(
        targetState = title,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "find_it_hunt_title"
    ) { shown ->
        NimbatText(
            text = shown,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    NimbatText(
        text = body,
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun HuntButtons(state: FindItState, onAction: (FindItAction) -> Unit) {
    val hapticFeedback = rememberAppHaptic()

    if (state.huntPhase == HuntPhase.SPOTTED) {
        NimbatButton(
            text = stringResource(Res.string.done),
            onClick = {
                hapticFeedback(AppHaptic.ImpactMedium)
                onAction(FindItAction.OnDoneClick)
            },
            style = NimbatButtonStyle.CONTRAST_PRIMARY,
            modifier = Modifier.fillMaxWidth()
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NimbatButton(
            text = stringResource(Res.string.got_it),
            onClick = {
                hapticFeedback(AppHaptic.ImpactMedium)
                onAction(FindItAction.OnGotItClick)
            },
            style = NimbatButtonStyle.CONTRAST_PRIMARY,
            modifier = Modifier.fillMaxWidth()
        )
        NimbatButton(
            text = stringResource(Res.string.give_up),
            onClick = {
                hapticFeedback(AppHaptic.ImpactLight)
                onAction(FindItAction.OnGiveUpClick)
            },
            style = NimbatButtonStyle.SECONDARY,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun HuntOverlayLayout(
    configuration: DeviceConfiguration,
    visual: @Composable (size: Dp) -> Unit,
    words: @Composable () -> Unit,
    buttons: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeArea)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (configuration == DeviceConfiguration.MOBILE_LANDSCAPE) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoxWithConstraints(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    visual(minOf(maxWidth, maxHeight, MAX_VISUAL_SIZE))
                }
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    words()
                    Spacer(modifier = Modifier.height(24.dp))
                    buttons()
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                val visualSize = minOf(maxWidth, maxHeight * TALL_VISUAL_HEIGHT_FRACTION, MAX_VISUAL_SIZE)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    visual(visualSize)
                    Spacer(modifier = Modifier.height(32.dp))
                    words()
                    Spacer(modifier = Modifier.weight(1f))
                    buttons()
                }
            }
        }
    }
}

@Preview(widthDp = 412, heightDp = 860)
@Composable
private fun HuntOverlayPreview() {
    NimbatTheme(darkTheme = true) {
        HuntOverlay(
            state = FindItState(
                isHost = false,
                partnerName = "Emma's iPhone",
                heat = 0.7f,
                huntPhase = HuntPhase.HUNTING,
                heatBand = HeatBand.HOT,
                huntSeconds = 42
            ),
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            onAction = {}
        )
    }
}
