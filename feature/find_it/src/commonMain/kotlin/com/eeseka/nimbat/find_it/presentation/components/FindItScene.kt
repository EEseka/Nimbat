package com.eeseka.nimbat.find_it.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.illustrations.drawDevice
import com.eeseka.nimbat.core.design_system.components.illustrations.drawWave
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import kotlin.math.abs

private const val ARC_COUNT = 4

private const val RIPPLE_MILLIS = 1_200

@Composable
fun FindItScene(
    configuration: DeviceConfiguration,
    heat: Float,
    isSpotted: Boolean,
    isToneHeard: Boolean,
    color: Color,
    screenColor: Color,
    modifier: Modifier = Modifier
) {
    val ripple by rememberInfiniteTransition(label = "find_it_scene_ripple").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(RIPPLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "find_it_scene_ripple_progress"
    )
    val litArcs by animateFloatAsState(
        targetValue = if (isSpotted) ARC_COUNT.toFloat() else heat * ARC_COUNT,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "find_it_scene_heat"
    )
    val bounce by animateFloatAsState(
        targetValue = if (isSpotted) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "find_it_scene_bounce"
    )
    val deviceAlpha by animateFloatAsState(
        targetValue = if (isToneHeard) 1f else 0.35f,
        label = "find_it_scene_heard"
    )

    Canvas(modifier = modifier) {
        val side = size.minDimension
        val deviceHeight = side * 0.42f
        val center = Offset(size.width / 2, size.height / 2)
        val strokeWidth = 3.dp.toPx()
        val firstRadius = deviceHeight * 0.72f
        val gap = (side / 2 - firstRadius) / ARC_COUNT
        val ripplePosition = ripple * (ARC_COUNT + 1) - 1

        repeat(ARC_COUNT) { i ->
            val lit = (litArcs - i).coerceIn(0f, 1f)
            val swell = (1f - abs(ripplePosition - i)).coerceAtLeast(0f) * lit
            val alpha = (0.2f + 0.7f * lit + 0.1f * swell) * deviceAlpha
            listOf(0f, 180f).forEach { facing ->
                drawWave(
                    center = center,
                    radius = firstRadius + gap * i + gap * 0.25f * swell,
                    facingDegrees = facing,
                    color = color.copy(alpha = alpha.coerceAtMost(1f)),
                    strokeWidth = strokeWidth,
                    sweepDegrees = 64f
                )
            }
        }

        scale(bounce, pivot = center) {
            drawDevice(
                configuration = configuration,
                center = center,
                height = deviceHeight,
                body = color.copy(alpha = deviceAlpha),
                screen = screenColor
            )
        }
    }
}

@Preview
@Composable
private fun FindItScenePreview() {
    NimbatTheme {
        val amber = MaterialTheme.colorScheme.extended.amberContainer

        FindItScene(
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            heat = 0.6f,
            isSpotted = false,
            isToneHeard = true,
            color = MaterialTheme.colorScheme.extended.onAmberContainer,
            screenColor = amber,
            modifier = Modifier
                .background(amber)
                .size(320.dp, 240.dp)
        )
    }
}
