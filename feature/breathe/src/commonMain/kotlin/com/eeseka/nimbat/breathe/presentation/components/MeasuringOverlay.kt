package com.eeseka.nimbat.breathe.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.breathe.presentation.BreatheState
import com.eeseka.nimbat.breathe.presentation.model.BreathePhase
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.illustrations.rememberLoopProgress
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.domain.breathe.BreatheConstants
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import kotlinx.collections.immutable.toImmutableList
import nimbat.feature.breathe.generated.resources.Res
import nimbat.feature.breathe.generated.resources.breaths_a_minute
import nimbat.feature.breathe.generated.resources.cant_find_breathing
import nimbat.feature.breathe.generated.resources.cant_find_breathing_message
import nimbat.feature.breathe.generated.resources.cant_hear_tone
import nimbat.feature.breathe.generated.resources.cant_hear_tone_message
import nimbat.feature.breathe.generated.resources.experimental
import nimbat.feature.breathe.generated.resources.finding_rhythm
import nimbat.feature.breathe.generated.resources.finding_rhythm_message
import nimbat.feature.breathe.generated.resources.hold_still
import nimbat.feature.breathe.generated.resources.hold_still_message
import nimbat.feature.breathe.generated.resources.measuring
import nimbat.feature.breathe.generated.resources.measuring_message
import nimbat.feature.breathe.generated.resources.moving
import nimbat.feature.breathe.generated.resources.moving_message
import nimbat.feature.breathe.generated.resources.stop
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.sin

private val MAX_BADGE_SIZE = 280.dp

private const val TALL_BADGE_HEIGHT_FRACTION = 0.4f

private const val BADGE_SWELL = 0.08f

@Composable
fun MeasuringOverlay(
    state: BreatheState,
    configuration: DeviceConfiguration,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NimbatTheme(darkTheme = true, pureBlack = true) {
        val green = MaterialTheme.colorScheme.extended.greenContainer

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .windowInsetsPadding(WindowInsets.safeDrawing)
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
                        BreathBadge(state = state, badgeSize = minOf(maxWidth, maxHeight, MAX_BADGE_SIZE))
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        MeasuringMessage(state = state)
                        Spacer(modifier = Modifier.height(16.dp))
                        ChestTrace(
                            chestLevels = state.chestLevels,
                            color = green,
                            modifier = Modifier.fillMaxWidth().height(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        ExperimentalNote()
                        Spacer(modifier = Modifier.height(12.dp))
                        StopButton(onClick = onStopClick)
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                    val badgeSize = minOf(maxWidth, maxHeight * TALL_BADGE_HEIGHT_FRACTION, MAX_BADGE_SIZE)

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        BreathBadge(state = state, badgeSize = badgeSize)
                        Spacer(modifier = Modifier.height(32.dp))
                        MeasuringMessage(state = state)
                        Spacer(modifier = Modifier.height(24.dp))
                        ChestTrace(
                            chestLevels = state.chestLevels,
                            color = green,
                            modifier = Modifier.fillMaxWidth().height(96.dp)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ExperimentalNote()
                        Spacer(modifier = Modifier.height(12.dp))
                        StopButton(onClick = onStopClick)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BreathBadge(state: BreatheState, badgeSize: Dp) {
    val green = MaterialTheme.colorScheme.extended.greenContainer
    val onGreen = MaterialTheme.colorScheme.extended.onGreenContainer
    val shape = MaterialShapes.Cookie12Sided.toShape()
    val isCalibrating = state.phase == BreathePhase.CALIBRATING
    val turn by rememberLoopProgress(durationMillis = 40_000, label = "breath_badge_turn")
    val swell by animateFloatAsState(
        targetValue = if (state.isMoving || isCalibrating) 0f else state.chestLevels.lastOrNull() ?: 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "breath_badge_swell"
    )
    val calibration by animateFloatAsState(
        targetValue = state.calibrationProgress,
        label = "breath_badge_calibration"
    )
    val fill by animateFloatAsState(targetValue = if (isCalibrating) 0.2f else 1f, label = "breath_badge_fill")

    Box(
        modifier = Modifier
            .size(badgeSize)
            .graphicsLayer {
                val scale = 1f - BADGE_SWELL + BADGE_SWELL * swell
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = turn * 360f }
                .clip(shape)
                .background(green.copy(alpha = fill))
        )

        if (isCalibrating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = turn * 360f }
                    .drawWithCache {
                        val outline = shape.createOutline(size, layoutDirection, this@drawWithCache)
                        val edge = Path().apply { addOutline(outline) }
                        val edgeMeasure = PathMeasure().apply { setPath(edge, forceClosed = true) }
                        val traced = Path()
                        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

                        onDrawBehind {
                            traced.reset()
                            edgeMeasure.getSegment(0f, edgeMeasure.length * calibration, traced)
                            drawPath(traced, color = green, style = stroke)
                        }
                    }
            )
        }

        AnimatedContent(
            targetState = state.breathsPerMinute,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith fadeOut()
            },
            label = "breath_badge_count"
        ) { breathsPerMinute ->
            if (isCalibrating) return@AnimatedContent

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NimbatText(
                    text = breathsPerMinute?.toString() ?: "…",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = onGreen
                )
                if (breathsPerMinute != null) {
                    NimbatText(
                        text = stringResource(Res.string.breaths_a_minute),
                        style = MaterialTheme.typography.labelLarge,
                        color = onGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun MeasuringMessage(state: BreatheState) {
    val (title, body) = when {
        !state.isToneClear -> stringResource(Res.string.cant_hear_tone) to
            stringResource(Res.string.cant_hear_tone_message)
        state.phase == BreathePhase.CALIBRATING -> stringResource(Res.string.hold_still) to
            stringResource(Res.string.hold_still_message)
        state.isMoving -> stringResource(Res.string.moving) to stringResource(Res.string.moving_message)
        state.isRhythmUnclear -> stringResource(Res.string.cant_find_breathing) to
            stringResource(Res.string.cant_find_breathing_message)
        state.breathsPerMinute == null -> stringResource(Res.string.finding_rhythm) to
            stringResource(Res.string.finding_rhythm_message)
        else -> stringResource(Res.string.measuring) to stringResource(Res.string.measuring_message)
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
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ExperimentalNote() {
    NimbatText(
        text = stringResource(Res.string.experimental),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun StopButton(onClick: () -> Unit) {
    NimbatButton(
        text = stringResource(Res.string.stop),
        onClick = onClick,
        style = NimbatButtonStyle.SECONDARY
    )
}

@Preview(widthDp = 412, heightDp = 860)
@Composable
private fun MeasuringOverlayPreview() {
    MeasuringOverlay(
        state = BreatheState(
            phase = BreathePhase.MEASURING,
            breathsPerMinute = 14,
            chestLevels = List(BreatheConstants.CHEST_TRACE_LEVELS) { i -> 0.7f * sin(2 * PI * i / 100).toFloat() }
                .toImmutableList()
        ),
        configuration = DeviceConfiguration.MOBILE_PORTRAIT,
        onStopClick = {}
    )
}
