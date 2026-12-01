package com.eeseka.nimbat.settings.presentation.util

import com.eeseka.nimbat.core.domain.settings.MeasurementUnits
import kotlin.math.roundToInt

private const val FEET_PER_METER = 3.28084

fun formatTemperature(celsius: Double, units: MeasurementUnits): String = when (units) {
    MeasurementUnits.METRIC -> "${celsius.roundToInt()} °C"
    MeasurementUnits.IMPERIAL -> "${(celsius * 9 / 5 + 32).roundToInt()} °F"
}

fun speedInUnits(metersPerSecond: Double, units: MeasurementUnits): Int = when (units) {
    MeasurementUnits.METRIC -> metersPerSecond.roundToInt()
    MeasurementUnits.IMPERIAL -> (metersPerSecond * FEET_PER_METER).roundToInt()
}

fun formatPercent(fraction: Float): String = "${(fraction * 100).roundToInt()}%"
