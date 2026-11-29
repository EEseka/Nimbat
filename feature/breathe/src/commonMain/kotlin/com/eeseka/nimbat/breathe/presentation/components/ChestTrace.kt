package com.eeseka.nimbat.breathe.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.domain.breathe.BreatheConstants
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ChestTrace(
    chestLevels: ImmutableList<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (chestLevels.size < 2) return@Canvas

        val strokeWidth = 4.dp.toPx()
        val step = size.width / (BreatheConstants.CHEST_TRACE_LEVELS - 1)
        val startX = size.width - step * (chestLevels.size - 1)
        val middle = size.height / 2
        val reach = middle - strokeWidth
        val points = chestLevels.mapIndexed { i, level -> Offset(startX + i * step, middle - level * reach) }

        // Curves through the midpoints between readings, so the line bends instead of zigzagging
        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.lastIndex) {
                val point = points[i]
                val next = points[i + 1]
                quadraticTo(point.x, point.y, (point.x + next.x) / 2, (point.y + next.y) / 2)
            }
            lineTo(points.last().x, points.last().y)
        }
        drawPath(
            path = line,
            brush = Brush.horizontalGradient(
                0f to color.copy(alpha = 0f),
                0.4f to color.copy(alpha = 0.6f),
                1f to color,
                startX = 0f,
                endX = size.width
            ),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = color, radius = strokeWidth * 1.6f, center = points.last())
    }
}

@Preview
@Composable
private fun ChestTracePreview() {
    NimbatTheme(darkTheme = true, pureBlack = true) {
        val levels = List(BreatheConstants.CHEST_TRACE_LEVELS) { i -> 0.7f * sin(2 * PI * i / 70).toFloat() }

        ChestTrace(
            chestLevels = levels.toImmutableList(),
            color = MaterialTheme.colorScheme.extended.greenContainer,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .fillMaxWidth()
                .height(96.dp)
        )
    }
}
