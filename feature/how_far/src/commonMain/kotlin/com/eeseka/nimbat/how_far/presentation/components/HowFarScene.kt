package com.eeseka.nimbat.how_far.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.illustrations.drawDevice
import com.eeseka.nimbat.core.design_system.components.illustrations.drawPhone
import com.eeseka.nimbat.core.design_system.components.illustrations.drawWave
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration

private const val WAVE_COUNT = 3

private const val FARTHEST_SHOWN_METERS = 3.0

private const val PING_MILLIS = 1_600

@Composable
fun HowFarScene(
    configuration: DeviceConfiguration,
    meters: Double?,
    pings: Int,
    isContactLost: Boolean,
    color: Color,
    screenColor: Color,
    modifier: Modifier = Modifier
) {
    val ping = remember { Animatable(1f) }
    LaunchedEffect(pings) {
        if (pings == 0) return@LaunchedEffect
        ping.snapTo(0f)
        ping.animateTo(1f, tween(PING_MILLIS, easing = LinearEasing))
    }
    val gapTarget = if (meters == null) 0.5f else (meters / FARTHEST_SHOWN_METERS).coerceIn(0.0, 1.0).toFloat()
    val gap by animateFloatAsState(
        targetValue = gapTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "how_far_scene_gap"
    )
    val otherAlpha by animateFloatAsState(
        targetValue = if (isContactLost) 0.35f else 1f,
        label = "how_far_scene_other"
    )

    Canvas(modifier = modifier) {
        val side = size.minDimension
        val deviceHeight = side * 0.3f
        val reach = (size.width - deviceHeight * 1.2f).coerceAtLeast(0f)
        val spacing = deviceHeight * 0.9f + reach * 0.55f * gap
        val center = Offset(size.width / 2, size.height / 2)
        val ours = center - Offset(spacing / 2, 0f)
        val theirs = center + Offset(spacing / 2, 0f)
        val strokeWidth = 3.dp.toPx()
        val travel = (spacing - deviceHeight * 0.5f).coerceAtLeast(deviceHeight * 0.2f)

        // First half of a ping: arcs leave this device; second half: the reply leaves the other one
        val progress = ping.value
        if (progress < 1f) {
            val isOutbound = progress < 0.5f
            val leg = if (isOutbound) progress * 2 else progress * 2 - 1
            repeat(WAVE_COUNT) { i ->
                val wave = (leg - i * 0.15f).coerceIn(0f, 1f)
                if (wave <= 0f || wave >= 1f) return@repeat
                drawWave(
                    center = if (isOutbound) ours else theirs,
                    radius = deviceHeight * 0.45f + travel * wave,
                    facingDegrees = if (isOutbound) 0f else 180f,
                    color = color.copy(alpha = (1f - wave) * 0.9f * if (isOutbound) 1f else otherAlpha),
                    strokeWidth = strokeWidth,
                    sweepDegrees = 64f
                )
            }
        }

        drawDevice(configuration, ours, deviceHeight, body = color, screen = screenColor)
        drawPhone(theirs, deviceHeight, body = color.copy(alpha = otherAlpha), screen = screenColor)
    }
}

@Preview
@Composable
private fun HowFarScenePreview() {
    NimbatTheme {
        val teal = MaterialTheme.colorScheme.extended.tealContainer

        HowFarScene(
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            meters = 1.2,
            pings = 0,
            isContactLost = false,
            color = MaterialTheme.colorScheme.extended.onTealContainer,
            screenColor = teal,
            modifier = Modifier
                .background(teal)
                .size(320.dp, 200.dp)
        )
    }
}
