package com.eeseka.nimbat.how_far.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.domain.ranging.RangingConstants
import com.eeseka.nimbat.core.domain.settings.MeasurementUnits
import com.eeseka.nimbat.how_far.presentation.util.formatDistance
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.how_far.generated.resources.Res
import nimbat.feature.how_far.generated.resources.readings_empty
import nimbat.feature.how_far.generated.resources.recent_readings
import org.jetbrains.compose.resources.stringResource

private const val MIN_SPAN_METERS = 0.5

@Composable
fun DistanceGraph(
    readings: ImmutableList<Double>,
    units: MeasurementUnits,
    fillsHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val teal = MaterialTheme.colorScheme.extended.tealContainer
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val lowest = readings.minOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val highest = maxOf(readings.maxOrNull() ?: 0.0, lowest + MIN_SPAN_METERS)

    NimbatCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .then(if (fillsHeight) Modifier.fillMaxSize() else Modifier)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                NimbatText(
                    text = stringResource(Res.string.recent_readings),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (readings.isNotEmpty()) {
                    NimbatText(
                        text = formatDistance(highest, units),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (readings.isEmpty()) {
                NimbatText(
                    text = stringResource(Res.string.readings_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (fillsHeight) Modifier.weight(1f) else Modifier.height(120.dp))
                ) {
                    val strokeWidth = 3.dp.toPx()
                    val step = size.width / (RangingConstants.READINGS_KEPT - 1)
                    val startX = size.width - step * (readings.size - 1)
                    fun yOf(meters: Double): Float {
                        val share = ((meters - lowest) / (highest - lowest)).coerceIn(0.0, 1.0).toFloat()
                        return strokeWidth + (size.height - 2 * strokeWidth) * (1f - share)
                    }

                    listOf(0f, size.height / 2, size.height).forEach { y ->
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                        )
                    }

                    val points = readings.mapIndexed { i, meters -> Offset(startX + i * step, yOf(meters)) }
                    val line = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path = line,
                        color = teal,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawCircle(color = teal, radius = strokeWidth * 1.6f, center = points.last())
                }

                NimbatText(
                    text = formatDistance(lowest, units),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun DistanceGraphPreview() {
    NimbatTheme {
        DistanceGraph(
            readings = persistentListOf(1.02, 1.05, 1.04, 1.21, 1.48, 1.62, 1.6, 1.58, 1.97, 2.03),
            fillsHeight = false,
            units = MeasurementUnits.METRIC,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        )
    }
}
