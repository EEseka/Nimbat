package com.eeseka.nimbat.beam.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.beam.presentation.model.BeamPhase
import com.eeseka.nimbat.core.design_system.components.illustrations.deviceScreen
import com.eeseka.nimbat.core.design_system.components.illustrations.drawDevice
import com.eeseka.nimbat.core.design_system.components.illustrations.drawWave
import com.eeseka.nimbat.core.design_system.components.illustrations.rememberLoopProgress
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import kotlin.math.abs

private const val ARC_COUNT = 3

private const val RIPPLE_MILLIS = 1_200

@Composable
fun BeamScene(
    configuration: DeviceConfiguration,
    phase: BeamPhase,
    color: Color,
    screenColor: Color,
    modifier: Modifier = Modifier
) {
    val ripple by rememberLoopProgress(durationMillis = RIPPLE_MILLIS, label = "beam_scene_ripple")
    val notePosition = remember { Animatable(0f) }
    val noteAlpha = remember { Animatable(0f) }
    val deviceScale = remember { Animatable(1f) }
    val arcsLit by animateFloatAsState(
        targetValue = if (phase == BeamPhase.SENDING || phase == BeamPhase.INCOMING) 1f else 0f,
        label = "beam_scene_arcs"
    )
    val incoming by animateFloatAsState(
        targetValue = if (phase == BeamPhase.INCOMING) 1f else 0f,
        label = "beam_scene_incoming"
    )

    LaunchedEffect(phase) {
        when (phase) {
            BeamPhase.READY, BeamPhase.INCOMING, BeamPhase.DELIVERED -> noteAlpha.animateTo(0f)
            BeamPhase.SENDING -> {
                notePosition.snapTo(0f)
                noteAlpha.animateTo(1f, tween(200))
                notePosition.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            }
            BeamPhase.NO_ANSWER -> {
                noteAlpha.snapTo(0.5f)
                notePosition.animateTo(0f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
            }
            BeamPhase.RECEIVED -> {
                notePosition.snapTo(1f)
                noteAlpha.snapTo(1f)
                notePosition.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 300f)
                )
            }
        }
        if (phase == BeamPhase.DELIVERED || phase == BeamPhase.RECEIVED) {
            deviceScale.animateTo(1.08f, spring(stiffness = Spring.StiffnessMedium))
            deviceScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
        }
    }

    Canvas(modifier = modifier) {
        val deviceHeight = minOf(size.height * 0.5f, size.width * 0.6f)
        val center = Offset(size.width / 2, size.height * 0.36f)
        val screen = deviceScreen(configuration, center, deviceHeight)
        val strokeWidth = 3.dp.toPx()
        val speaker = Offset(center.x, center.y + deviceHeight / 2)
        val firstRadius = deviceHeight * 0.14f
        val gap = (size.height - speaker.y - firstRadius) / (ARC_COUNT + 0.5f)
        val source = Offset(speaker.x, speaker.y + firstRadius + gap * ARC_COUNT + deviceHeight * 0.4f)

        repeat(ARC_COUNT) { i ->
            val outgoingSwell = (1f - abs(ripple * (ARC_COUNT + 1) - 1 - i)).coerceAtLeast(0f) * arcsLit
            val incomingSwell = (1f - abs((1f - ripple) * (ARC_COUNT + 1) - 1 - i)).coerceAtLeast(0f) * arcsLit
            fun alpha(swell: Float) = (0.18f + 0.5f * arcsLit + 0.32f * swell).coerceAtMost(1f)

            drawWave(
                center = speaker,
                radius = firstRadius + gap * i + gap * 0.2f * outgoingSwell,
                facingDegrees = 90f,
                color = color.copy(alpha = alpha(outgoingSwell) * (1f - incoming)),
                strokeWidth = strokeWidth,
                sweepDegrees = 64f
            )
            drawWave(
                center = source,
                radius = source.y - speaker.y - firstRadius - gap * i + gap * 0.2f * incomingSwell,
                facingDegrees = 270f,
                color = color.copy(alpha = alpha(incomingSwell) * incoming),
                strokeWidth = strokeWidth,
                sweepDegrees = 36f
            )
        }

        scale(deviceScale.value, pivot = center) {
            drawDevice(
                configuration = configuration,
                center = center,
                height = deviceHeight,
                body = color,
                screen = screenColor
            )

            val noteWidth = screen.width * 0.68f
            val noteHeight = minOf(screen.height * 0.3f, noteWidth * 0.5f)
            val restTop = screen.center.y - noteHeight / 2
            val top = restTop + (screen.bottom - restTop) * notePosition.value
            val noteColor = color.copy(alpha = noteAlpha.value)
            clipRect(screen.left, screen.top, screen.right, screen.bottom) {
                drawRoundRect(
                    color = noteColor,
                    topLeft = Offset(screen.center.x - noteWidth / 2, top),
                    size = Size(noteWidth, noteHeight),
                    cornerRadius = CornerRadius(noteHeight * 0.24f)
                )
                listOf(0.36f to 0.7f, 0.64f to 0.46f).forEach { (row, length) ->
                    val y = top + noteHeight * row
                    val start = screen.center.x - noteWidth * 0.35f
                    drawLine(
                        color = screenColor.copy(alpha = noteAlpha.value),
                        start = Offset(start, y),
                        end = Offset(start + noteWidth * length, y),
                        strokeWidth = noteHeight * 0.1f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun BeamScenePreview() {
    NimbatTheme {
        val container = MaterialTheme.colorScheme.tertiaryContainer

        BeamScene(
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            phase = BeamPhase.READY,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            screenColor = container,
            modifier = Modifier
                .background(container)
                .size(320.dp, 240.dp)
        )
    }
}
