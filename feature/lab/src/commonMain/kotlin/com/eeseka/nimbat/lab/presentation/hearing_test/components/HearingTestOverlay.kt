package com.eeseka.nimbat.lab.presentation.hearing_test.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.EarOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCcw
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatTonalIconButton
import com.eeseka.nimbat.core.design_system.components.illustrations.rememberLoopProgress
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.layouts.safeArea
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.lab.presentation.hearing_test.HearingTestAction
import com.eeseka.nimbat.lab.presentation.hearing_test.HearingTestState
import com.eeseka.nimbat.lab.presentation.hearing_test.mappers.getMessage
import com.eeseka.nimbat.lab.presentation.hearing_test.mappers.getTitle
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingTestPhase
import com.eeseka.nimbat.lab.presentation.util.formatPitch
import com.eeseka.nimbat.sound.HEARING_SLOT_COUNT
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.done
import nimbat.feature.lab.generated.resources.heard_nothing
import nimbat.feature.lab.generated.resources.listen
import nimbat.feature.lab.generated.resources.listen_message
import nimbat.feature.lab.generated.resources.replay
import nimbat.feature.lab.generated.resources.slot
import nimbat.feature.lab.generated.resources.stop
import nimbat.feature.lab.generated.resources.which_one
import nimbat.feature.lab.generated.resources.which_one_message
import org.jetbrains.compose.resources.stringResource

private val MAX_VISUAL_SIZE = 240.dp
private val SLOT_SIZE = 88.dp

private const val TALL_VISUAL_HEIGHT_FRACTION = 0.35f
private const val DISABLED_SLOT_ALPHA = 0.38f

@Composable
fun HearingTestOverlay(
    state: HearingTestState,
    configuration: DeviceConfiguration,
    onAction: (HearingTestAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val isFinished = state.phase == HearingTestPhase.FINISHED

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
                    PitchBadge(state = state, size = minOf(maxWidth, maxHeight, MAX_VISUAL_SIZE))
                }
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        OverlayWords(state = state)
                        Spacer(modifier = Modifier.height(24.dp))
                        OverlayControls(state = state, isFinished = isFinished, onAction = onAction)
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                val visualSize = minOf(maxWidth, maxHeight * TALL_VISUAL_HEIGHT_FRACTION, MAX_VISUAL_SIZE)

                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(0.dp))
                    Column(
                        modifier = Modifier.padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PitchBadge(state = state, size = visualSize)
                        Spacer(modifier = Modifier.height(32.dp))
                        OverlayWords(state = state)
                    }
                    OverlayControls(state = state, isFinished = isFinished, onAction = onAction)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PitchBadge(state: HearingTestState, size: Dp) {
    val yellow = MaterialTheme.colorScheme.extended.yellowContainer
    val onYellow = MaterialTheme.colorScheme.extended.onYellowContainer
    val turn by rememberLoopProgress(durationMillis = 20_000, label = "pitch_badge_turn")
    val result = state.result.takeIf { state.phase == HearingTestPhase.FINISHED }
    val pitch = if (result != null) result.highestHeardHz else state.frequencyHz

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer { rotationZ = turn * 360f }
                .clip(MaterialShapes.Cookie12Sided.toShape())
                .background(yellow)
        )

        AnimatedContent(
            targetState = pitch,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith
                    (scaleOut(targetScale = 1.3f) + fadeOut())
            },
            label = "pitch_badge"
        ) { shown ->
            if (shown == null) {
                Icon(
                    imageVector = Lucide.EarOff,
                    contentDescription = null,
                    tint = onYellow,
                    modifier = Modifier.size(size * 0.3f)
                )
            } else {
                NimbatText(
                    text = formatPitch(shown),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 36.sp, lineHeight = 44.sp),
                    fontWeight = FontWeight.Bold,
                    color = onYellow
                )
            }
        }
    }
}

@Composable
private fun OverlayWords(state: HearingTestState) {
    val result = state.result
    val (title, body) = when (state.phase) {
        HearingTestPhase.FINISHED if result != null -> result.getTitle() to result.getMessage()
        HearingTestPhase.ANSWERING -> stringResource(Res.string.which_one) to stringResource(Res.string.which_one_message)
        else -> stringResource(Res.string.listen) to stringResource(Res.string.listen_message)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NimbatText(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        NimbatText(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OverlayControls(
    state: HearingTestState,
    isFinished: Boolean,
    onAction: (HearingTestAction) -> Unit
) {
    val hapticFeedback = rememberAppHaptic()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isFinished) {
            NimbatButton(
                text = stringResource(Res.string.done),
                onClick = {
                    hapticFeedback(AppHaptic.ImpactLight)
                    onAction(HearingTestAction.OnDoneClick)
                },
                style = NimbatButtonStyle.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            val isAnswering = state.phase == HearingTestPhase.ANSWERING

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(HEARING_SLOT_COUNT) { slot ->
                    SlotButton(
                        slot = slot,
                        isPlaying = state.playingSlot == slot,
                        isEnabled = isAnswering,
                        onClick = { onAction(HearingTestAction.OnSlotClick(slot)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NimbatTonalIconButton(
                    onClick = {
                        hapticFeedback(AppHaptic.ImpactLight)
                        onAction(HearingTestAction.OnReplayClick)
                    },
                    enabled = isAnswering
                ) {
                    Icon(
                        imageVector = Lucide.RotateCcw,
                        contentDescription = stringResource(Res.string.replay)
                    )
                }
                NimbatButton(
                    text = stringResource(Res.string.heard_nothing),
                    onClick = { onAction(HearingTestAction.OnHeardNothingClick) },
                    style = NimbatButtonStyle.SECONDARY,
                    enabled = isAnswering,
                    modifier = Modifier.weight(1f)
                )
            }
            NimbatButton(
                text = stringResource(Res.string.stop),
                onClick = {
                    hapticFeedback(AppHaptic.ImpactLight)
                    onAction(HearingTestAction.OnStopClick)
                },
                style = NimbatButtonStyle.TEXT,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SlotButton(
    slot: Int,
    isPlaying: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    val yellow = MaterialTheme.colorScheme.extended.yellowContainer
    val container by animateColorAsState(
        targetValue = if (isPlaying) yellow else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "slot_container"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "slot_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isPlaying || isEnabled) 1f else DISABLED_SLOT_ALPHA,
        label = "slot_alpha"
    )
    val onContainer = if (isPlaying) {
        MaterialTheme.colorScheme.extended.onYellowContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val label = stringResource(Res.string.slot, slot + 1)

    NimbatCard(
        containerColor = container,
        contentColor = onContainer,
        shape = MaterialShapes.Cookie9Sided.toShape(),
        onClick = if (isEnabled) onClick else null,
        modifier = Modifier
            .size(SLOT_SIZE)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .semantics { contentDescription = label }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            NimbatText(
                text = "${slot + 1}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = onContainer
            )
        }
    }
}

@Preview
@Composable
private fun HearingTestOverlayPreview() {
    NimbatTheme(darkTheme = true, pureBlack = true) {
        HearingTestOverlay(
            state = HearingTestState(
                phase = HearingTestPhase.PLAYING,
                frequencyHz = 14_000.0,
                playingSlot = 1
            ),
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background)
        )
    }
}
