package com.eeseka.nimbat.breathe.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.illustrations.drawDevice
import com.eeseka.nimbat.core.design_system.components.illustrations.drawWave
import com.eeseka.nimbat.core.design_system.components.illustrations.rememberLoopProgress
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import kotlin.math.PI
import kotlin.math.cos

private const val WAVE_COUNT = 3

@Composable
fun BreatheScene(
    configuration: DeviceConfiguration,
    color: Color,
    screenColor: Color,
    modifier: Modifier = Modifier
) {
    val breath by rememberLoopProgress(durationMillis = 4_000, label = "breathe_scene_breath")
    val pulse by rememberLoopProgress(durationMillis = 2_000, label = "breathe_scene_waves")

    Canvas(modifier = modifier) {
        val side = size.minDimension
        val center = Offset(size.width / 2, size.height / 2)
        val inhale = (0.5f - 0.5f * cos(2 * PI * breath)).toFloat()
        val strokeWidth = 3.dp.toPx()

        val chestWidth = side * (0.46f + 0.04f * inhale)
        val chestBottom = center.y + side * 0.06f
        val chestTop = center.y - side * (0.14f + 0.03f * inhale)
        val shoulder = CornerRadius(chestWidth * 0.36f)
        drawPath(
            path = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = center.x - chestWidth / 2,
                        top = chestTop,
                        right = center.x + chestWidth / 2,
                        bottom = chestBottom,
                        topLeftCornerRadius = shoulder,
                        topRightCornerRadius = shoulder
                    )
                )
            },
            color = color
        )
        drawCircle(
            color = color,
            radius = side * 0.085f,
            center = Offset(center.x, chestTop - side * 0.12f)
        )

        val deviceCenter = center + Offset(0f, side * 0.3f)
        repeat(WAVE_COUNT) { i ->
            val progress = (pulse + i.toFloat() / WAVE_COUNT) % 1f
            drawWave(
                center = deviceCenter,
                radius = side * (0.14f + progress * 0.12f),
                facingDegrees = 270f,
                color = color.copy(alpha = (1f - progress) * 0.9f),
                strokeWidth = strokeWidth,
                sweepDegrees = 64f
            )
        }
        drawDevice(
            configuration = configuration,
            center = deviceCenter,
            height = side * 0.2f,
            body = color,
            screen = screenColor
        )
    }
}

@Preview
@Composable
private fun BreatheScenePreview() {
    NimbatTheme {
        val green = MaterialTheme.colorScheme.extended.greenContainer

        BreatheScene(
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            color = MaterialTheme.colorScheme.extended.onGreenContainer,
            screenColor = green,
            modifier = Modifier
                .background(green)
                .size(240.dp)
        )
    }
}
