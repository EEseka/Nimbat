package com.eeseka.nimbat.how_far.presentation.util

import com.eeseka.nimbat.core.domain.settings.MeasurementUnits
import kotlin.math.roundToInt

private const val FEET_PER_METER = 3.28084

fun formatDistance(meters: Double, units: MeasurementUnits): String {
    val distance = meters.coerceAtLeast(0.0)
    val tenths = when (units) {
        MeasurementUnits.METRIC -> (distance * 10).roundToInt()
        MeasurementUnits.IMPERIAL -> (distance * FEET_PER_METER * 10).roundToInt()
    }
    val unit = when (units) {
        MeasurementUnits.METRIC -> "m"
        MeasurementUnits.IMPERIAL -> "ft"
    }
    return "${tenths / 10}.${tenths % 10} $unit"
}
