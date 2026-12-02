package com.eeseka.nimbat.find_it.presentation.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

val heatStops = listOf(
    0f to Color(0xFF1D4ED8),
    0.25f to Color(0xFF0E7490),
    0.45f to Color(0xFF15803D),
    0.65f to Color(0xFFB45309),
    0.85f to Color(0xFFC2410C),
    1f to Color(0xFFDC2626)
)

fun heatColor(heat: Float, stops: List<Pair<Float, Color>>): Color {
    if (heat <= stops.first().first) return stops.first().second
    stops.zipWithNext().forEach { (cold, hot) ->
        if (heat <= hot.first) return lerp(cold.second, hot.second, (heat - cold.first) / (hot.first - cold.first))
    }
    return stops.last().second
}
