package com.eeseka.nimbat.lab.presentation.lesson.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.illustrations.drawDevice
import com.eeseka.nimbat.core.design_system.components.illustrations.drawHand
import com.eeseka.nimbat.core.design_system.components.illustrations.drawWave
import com.eeseka.nimbat.core.design_system.components.illustrations.rememberLoopProgress
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.lab.presentation.mappers.getAccentColor
import com.eeseka.nimbat.lab.presentation.mappers.getOnAccentColor
import com.eeseka.nimbat.lab.presentation.model.Lesson
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val TAU = (2 * PI).toFloat()

private class DiagramStyle(
    val configuration: DeviceConfiguration,
    val ink: Color,
    val paper: Color,
    val progress: Float
)

@Composable
fun LessonDiagram(
    lesson: Lesson,
    configuration: DeviceConfiguration,
    color: Color,
    screenColor: Color,
    modifier: Modifier = Modifier
) {
    val progress by rememberLoopProgress(durationMillis = 3_200, label = "lesson_diagram")

    Canvas(modifier = modifier) {
        val style = DiagramStyle(configuration = configuration, ink = color, paper = screenColor, progress = progress)

        when (lesson) {
            Lesson.TOO_HIGH_TO_HEAR -> drawRisingPitches(style)
            Lesson.SEEING_SOUND -> drawSpectrum(style)
            Lesson.ECHOES_CHANGE_PITCH -> drawHandEcho(style)
            Lesson.WATCHING_A_ROOM -> drawWatchedRoom(style)
            Lesson.FEELING_A_BREATH -> drawTurningArrow(style)
            Lesson.TIMING_IS_DISTANCE -> drawTwoChirps(style)
            Lesson.FOLLOWING_A_SOUND -> drawFadingRings(style)
            Lesson.SENDING_DATA -> drawTravellingBits(style)
        }
    }
}

private fun DrawScope.drawRisingPitches(style: DiagramStyle) {
    val strokeWidth = 3.dp.toPx()
    val width = size.width * 0.8f
    val left = (size.width - width) / 2
    val amplitude = size.height * 0.08f
    val cycles = listOf(2f, 4f, 8f)

    cycles.forEachIndexed { i, count ->
        val baseline = size.height * (0.78f - i * 0.28f)
        val path = Path()
        val steps = 160
        for (step in 0..steps) {
            val fraction = step.toFloat() / steps
            val y = baseline - amplitude * sin((fraction * count - style.progress) * TAU)
            if (step == 0) path.moveTo(left, y) else path.lineTo(left + fraction * width, y)
        }
        val isUnheard = i == cycles.lastIndex
        drawPath(
            path = path,
            color = style.ink.copy(alpha = if (isUnheard) 0.7f else 1f),
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                pathEffect = if (isUnheard) dash() else null
            )
        )
    }
}

private fun DrawScope.drawSpectrum(style: DiagramStyle) {
    val barCount = 16
    val gap = size.width * 0.012f
    val width = size.width * 0.84f
    val left = (size.width - width) / 2
    val barWidth = (width - gap * (barCount - 1)) / barCount
    val bottom = size.height * 0.88f
    val toneBar = barCount - 3

    repeat(barCount) { i ->
        val wobble = 0.5f + 0.5f * sin((style.progress * 2 + i * 0.37f) * TAU)
        val share = when {
            i == toneBar -> 0.72f
            i < barCount / 2 -> (0.18f + 0.34f * (1f - i / (barCount / 2f))) * (0.7f + 0.3f * wobble)
            else -> 0.04f + 0.03f * wobble
        }
        val height = size.height * share
        drawRoundRect(
            color = style.ink.copy(alpha = if (i == toneBar) 1f else 0.75f),
            topLeft = Offset(left + i * (barWidth + gap), bottom - height),
            size = Size(barWidth, height),
            cornerRadius = CornerRadius(barWidth / 2)
        )
    }
}

private fun DrawScope.drawHandEcho(style: DiagramStyle) {
    val side = size.minDimension
    val strokeWidth = 3.dp.toPx()
    val deviceCenter = Offset(size.width * 0.28f, size.height / 2)
    val swing = sin(style.progress * TAU)
    val handCenter = Offset(size.width * (0.7f + 0.08f * swing), size.height / 2 + side * 0.06f)
    val isApproaching = cos(style.progress * TAU) < 0
    val waveCount = if (isApproaching) 4 else 2

    repeat(waveCount) { i ->
        val travel = (style.progress * 2 + i.toFloat() / waveCount) % 1f
        drawWave(
            center = deviceCenter,
            radius = side * 0.1f + (handCenter.x - deviceCenter.x - side * 0.16f) * travel,
            facingDegrees = 0f,
            color = style.ink.copy(alpha = 1f - travel * 0.6f),
            strokeWidth = strokeWidth,
            sweepDegrees = 50f
        )
    }
    drawDevice(style.configuration, deviceCenter, side * 0.34f, style.ink, style.paper)
    drawHand(handCenter, side * 0.4f, style.ink)
}

private fun DrawScope.drawWatchedRoom(style: DiagramStyle) {
    val side = size.minDimension
    val center = Offset(size.width / 2, size.height / 2)
    val ringCount = 3

    repeat(ringCount) { i ->
        val travel = (style.progress + i.toFloat() / ringCount) % 1f
        val fade = (1f - travel) * (1f - travel)
        drawCircle(
            color = style.ink.copy(alpha = fade),
            radius = side * (0.18f + travel * 0.3f),
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )
    }
    drawDevice(style.configuration, center, side * 0.32f, style.ink, style.paper)
}

private fun DrawScope.drawTurningArrow(style: DiagramStyle) {
    val side = size.minDimension
    val strokeWidth = 3.dp.toPx()
    val center = Offset(size.width / 2, size.height / 2)
    val radius = side * 0.34f
    val angle = -PI.toFloat() / 2 + 0.9f * sin(style.progress * TAU)
    val tip = center + Offset(cos(angle), sin(angle)) * radius

    drawCircle(
        color = style.ink.copy(alpha = 0.35f),
        radius = radius,
        center = center,
        style = Stroke(width = strokeWidth, pathEffect = dash())
    )
    drawLine(style.ink, center, tip, strokeWidth = strokeWidth * 1.6f, cap = StrokeCap.Round)

    val headLength = side * 0.08f
    listOf(2.6f, -2.6f).forEach { turn ->
        val back = angle + turn
        drawLine(
            color = style.ink,
            start = tip,
            end = tip + Offset(cos(back), sin(back)) * headLength,
            strokeWidth = strokeWidth * 1.6f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(style.ink, radius = strokeWidth * 2f, center = center)
}

private fun DrawScope.drawTwoChirps(style: DiagramStyle) {
    val side = size.minDimension
    val strokeWidth = 3.dp.toPx()
    val left = Offset(size.width * 0.2f, size.height / 2)
    val right = Offset(size.width * 0.8f, size.height / 2)
    val isReply = style.progress >= 0.5f
    val travel = (style.progress % 0.5f) * 2
    val from = if (isReply) right else left
    val distance = right.x - left.x - side * 0.2f

    drawLine(
        color = style.ink.copy(alpha = 0.35f),
        start = left + Offset(side * 0.1f, side * 0.22f),
        end = right - Offset(side * 0.1f, -side * 0.22f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
        pathEffect = dash()
    )
    repeat(3) { i ->
        drawWave(
            center = from,
            radius = side * 0.1f + distance * travel - i * side * 0.04f,
            facingDegrees = if (isReply) 180f else 0f,
            color = style.ink.copy(alpha = (1f - i * 0.3f) * (1f - travel * 0.4f)),
            strokeWidth = strokeWidth,
            sweepDegrees = 50f
        )
    }
    drawDevice(style.configuration, left, side * 0.3f, style.ink, style.paper)
    drawDevice(style.configuration, right, side * 0.3f, style.ink, style.paper)
}

private fun DrawScope.drawFadingRings(style: DiagramStyle) {
    val side = size.minDimension
    val source = Offset(size.width * 0.3f, size.height / 2)
    val ringCount = 4

    repeat(ringCount) { i ->
        val travel = (style.progress + i.toFloat() / ringCount) % 1f
        drawCircle(
            color = style.ink.copy(alpha = (1f - travel) * 0.9f),
            radius = side * (0.16f + travel * 0.5f),
            center = source,
            style = Stroke(width = (1f - travel) * 6.dp.toPx() + 1.dp.toPx())
        )
    }
    drawDevice(style.configuration, source, side * 0.28f, style.ink, style.paper)

    val walk = abs(1f - 2 * style.progress)
    val seeker = Offset(source.x + side * (0.3f + 0.4f * walk), size.height / 2)
    drawCircle(style.ink, radius = side * (0.07f - 0.025f * walk), center = seeker)
}

private fun DrawScope.drawTravellingBits(style: DiagramStyle) {
    val side = size.minDimension
    val left = Offset(size.width * 0.18f, size.height / 2)
    val right = Offset(size.width * 0.82f, size.height / 2)
    val start = left.x + side * 0.14f
    val end = right.x - side * 0.14f
    val bitCount = 5
    val heights = listOf(0.5f, 0.9f, 0.3f, 0.7f, 0.6f)

    repeat(bitCount) { i ->
        val travel = (style.progress + i.toFloat() / bitCount) % 1f
        val x = start + (end - start) * travel
        val height = side * 0.32f * heights[i]
        val fade = sin(travel * PI.toFloat())
        drawRoundRect(
            color = style.ink.copy(alpha = fade),
            topLeft = Offset(x - side * 0.02f, size.height / 2 - height / 2),
            size = Size(side * 0.04f, height),
            cornerRadius = CornerRadius(side * 0.02f)
        )
    }
    drawDevice(style.configuration, left, side * 0.3f, style.ink, style.paper)
    drawDevice(style.configuration, right, side * 0.3f, style.ink, style.paper)
}

private fun DrawScope.dash(): PathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))

@Preview(heightDp = 1600)
@Composable
private fun LessonDiagramPreview() {
    NimbatTheme {
        Column {
            Lesson.entries.forEach { lesson ->
                LessonDiagram(
                    lesson = lesson,
                    configuration = DeviceConfiguration.MOBILE_PORTRAIT,
                    color = lesson.getOnAccentColor(),
                    screenColor = lesson.getAccentColor(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(lesson.getAccentColor())
                        .padding(16.dp)
                )
            }
        }
    }
}
