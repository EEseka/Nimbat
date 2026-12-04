package com.eeseka.nimbat.lab.presentation.hearing_test.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.illustrations.drawDevice
import com.eeseka.nimbat.core.design_system.components.illustrations.drawWave
import com.eeseka.nimbat.core.design_system.components.illustrations.rememberLoopProgress
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration

private const val WAVE_COUNT = 3
private const val BAR_COUNT = 6
private const val HEARD_BARS = 4

@Composable
fun HearingTestScene(
    configuration: DeviceConfiguration,
    color: Color,
    screenColor: Color,
    modifier: Modifier = Modifier
) {
    val sweep by rememberLoopProgress(durationMillis = 3_000, label = "hearing_scene_sweep")
    val pulse by rememberLoopProgress(durationMillis = 2_000, label = "hearing_scene_waves")

    Canvas(modifier = modifier) {
        val side = size.minDimension
        val center = Offset(size.width / 2, size.height / 2)
        val strokeWidth = 3.dp.toPx()

        val barWidth = side * 0.08f
        val gap = side * 0.04f
        val left = center.x - (BAR_COUNT * barWidth + (BAR_COUNT - 1) * gap) / 2
        val bottom = center.y
        val lit = (sweep * BAR_COUNT).toInt()

        repeat(BAR_COUNT) { i ->
            val height = side * (0.1f + 0.05f * i) * if (i == lit) 1.08f else 1f
            val topLeft = Offset(left + i * (barWidth + gap), bottom - height)
            val corner = CornerRadius(barWidth / 2)

            if (i < HEARD_BARS) {
                drawRoundRect(
                    color = color.copy(alpha = if (i == lit) 1f else 0.85f),
                    topLeft = topLeft,
                    size = Size(barWidth, height),
                    cornerRadius = corner
                )
            } else {
                drawRoundRect(
                    color = color.copy(alpha = if (i == lit) 0.9f else 0.6f),
                    topLeft = topLeft + Offset(strokeWidth / 2, strokeWidth / 2),
                    size = Size(barWidth - strokeWidth, height - strokeWidth),
                    cornerRadius = corner,
                    style = Stroke(width = strokeWidth)
                )
            }
        }

        val deviceCenter = center + Offset(0f, side * 0.34f)
        repeat(WAVE_COUNT) { i ->
            val progress = (pulse + i.toFloat() / WAVE_COUNT) % 1f
            drawWave(
                center = deviceCenter,
                radius = side * (0.12f + progress * 0.1f),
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
private fun HearingTestScenePreview() {
    NimbatTheme {
        val yellow = MaterialTheme.colorScheme.extended.yellowContainer

        HearingTestScene(
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            color = MaterialTheme.colorScheme.extended.onYellowContainer,
            screenColor = yellow,
            modifier = Modifier
                .background(yellow)
                .size(240.dp)
        )
    }
}
