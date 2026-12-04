package com.eeseka.nimbat.lab.presentation.spectrogram.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.lab.presentation.util.formatPitch
import com.eeseka.nimbat.lab.presentation.util.spectrogramColor
import com.eeseka.nimbat.sound.HIGHEST_PITCH_HZ
import com.eeseka.nimbat.sound.NIMBAT_BAND_HIGH_HZ
import com.eeseka.nimbat.sound.NIMBAT_BAND_LOW_HZ
import com.eeseka.nimbat.sound.SPECTROGRAM_HISTORY_COLUMNS
import com.eeseka.nimbat.sound.SPECTROGRAM_ROWS
import com.eeseka.nimbat.sound.spectrogramHeightFor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.nimbat_band
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor
import kotlin.math.roundToInt

private val AXIS_KILOHERTZ = listOf(5, 10, 15)

private val AXIS_LABEL_COLOR = Color.White.copy(alpha = 0.6f)
private val AXIS_LINE_COLOR = Color.White.copy(alpha = 0.2f)

private val BAND_TOP_HEIGHT = (floor(NIMBAT_BAND_HIGH_HZ / HIGHEST_PITCH_HZ * SPECTROGRAM_ROWS) + 1).toFloat() /
    SPECTROGRAM_ROWS
private val BAND_BOTTOM_HEIGHT = floor(NIMBAT_BAND_LOW_HZ / HIGHEST_PITCH_HZ * SPECTROGRAM_ROWS).toFloat() /
    SPECTROGRAM_ROWS

@Composable
fun SpectrogramView(
    recentColumns: ImmutableList<ImmutableList<Float>>,
    columnCount: Long,
    modifier: Modifier = Modifier
) {
    val history = remember { SpectrogramHistory() }
    val bandLabel = stringResource(Res.string.nimbat_band)

    BoxWithConstraints(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            history.add(recentColumns, columnCount)
            history.draw(this)
            drawBand()
            AXIS_KILOHERTZ.forEach { kilohertz ->
                val y = heightToY(spectrogramHeightFor(kilohertz * 1_000.0))
                drawLine(
                    color = AXIS_LINE_COLOR,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }

        (AXIS_KILOHERTZ.map { it * 1_000.0 } + HIGHEST_PITCH_HZ).forEach { hertz ->
            val height = spectrogramHeightFor(hertz)

            NimbatText(
                text = formatPitch(hertz),
                style = MaterialTheme.typography.labelMedium,
                color = AXIS_LABEL_COLOR,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(y = (maxHeight * (1 - height) - 20.dp).coerceAtLeast(12.dp))
                    .padding(start = 8.dp)
            )
        }

        NimbatText(
            text = bandLabel,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = maxHeight * (1 - BAND_TOP_HEIGHT) - 20.dp)
                .padding(end = 8.dp)
        )
    }
}

private fun DrawScope.heightToY(height: Float): Float = size.height * (1 - height)

private fun DrawScope.drawBand() {
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
    val strokeWidth = 1.dp.toPx()
    listOf(
        heightToY(BAND_TOP_HEIGHT) - strokeWidth / 2,
        heightToY(BAND_BOTTOM_HEIGHT) + strokeWidth / 2
    ).forEach { y ->
        drawLine(
            color = Color.White.copy(alpha = 0.8f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = strokeWidth,
            pathEffect = dash
        )
    }
}

/** A ring of past columns painted into a bitmap once each, so a frame only draws the new ones. */
private class SpectrogramHistory {
    private val bitmap = ImageBitmap(SPECTROGRAM_HISTORY_COLUMNS, SPECTROGRAM_ROWS)
    private val canvas = Canvas(bitmap)
    private val paint = Paint()
    private var paintedCount = 0L

    init {
        clear()
    }

    fun add(recentColumns: List<List<Float>>, columnCount: Long) {
        if (columnCount < paintedCount) clear()
        val firstKept = columnCount - recentColumns.size
        for (column in maxOf(paintedCount, firstKept) until columnCount) {
            val x = (column % SPECTROGRAM_HISTORY_COLUMNS).toFloat()
            recentColumns[(column - firstKept).toInt()].forEachIndexed { row, level ->
                val y = (SPECTROGRAM_ROWS - 1 - row).toFloat()
                paint.color = spectrogramColor(level)
                canvas.drawRect(left = x, top = y, right = x + 1, bottom = y + 1, paint = paint)
            }
        }
        paintedCount = columnCount
    }

    fun draw(scope: DrawScope) = with(scope) {
        val newest = (paintedCount % SPECTROGRAM_HISTORY_COLUMNS).toInt()
        val columnWidth = size.width / SPECTROGRAM_HISTORY_COLUMNS
        val height = size.height.roundToInt()
        val olderWidth = SPECTROGRAM_HISTORY_COLUMNS - newest
        val olderEnd = (olderWidth * columnWidth).roundToInt()

        drawImage(
            image = bitmap,
            srcOffset = IntOffset(newest, 0),
            srcSize = IntSize(olderWidth, SPECTROGRAM_ROWS),
            dstSize = IntSize(olderEnd, height),
            filterQuality = FilterQuality.Low
        )
        if (newest > 0) {
            drawImage(
                image = bitmap,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(newest, SPECTROGRAM_ROWS),
                dstOffset = IntOffset(olderEnd, 0),
                dstSize = IntSize(size.width.roundToInt() - olderEnd, height),
                filterQuality = FilterQuality.Low
            )
        }
    }

    private fun clear() {
        paint.color = Color.Black
        canvas.drawRect(0f, 0f, SPECTROGRAM_HISTORY_COLUMNS.toFloat(), SPECTROGRAM_ROWS.toFloat(), paint)
        paintedCount = 0L
    }
}

@Preview
@Composable
private fun SpectrogramViewPreview() {
    NimbatTheme {
        val columns = List(16) { column ->
            List(SPECTROGRAM_ROWS) { row ->
                when {
                    row == 100 -> 0.9f
                    row < 12 -> 0.6f - row * 0.04f + (column % 3) * 0.05f
                    else -> 0.05f
                }
            }.toImmutableList()
        }.toImmutableList()

        Box(modifier = Modifier.size(width = 360.dp, height = 320.dp)) {
            SpectrogramView(recentColumns = columns, columnCount = 16L, modifier = Modifier.fillMaxSize())
        }
    }
}
