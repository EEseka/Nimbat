package com.eeseka.nimbat.lab.presentation.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

private val STOPS = listOf(
    0f to Color(0xFF000000),
    0.3f to Color(0xFF3A0D6B),
    0.55f to Color(0xFFA42BFF),
    0.75f to Color(0xFFD4169A),
    0.9f to Color(0xFFFF8A3D),
    1f to Color(0xFFFFF4C2)
)

private const val SHADES = 256

private val PALETTE = List(SHADES) { shade -> colorAt(shade.toFloat() / (SHADES - 1)) }

fun spectrogramColor(level: Float): Color = PALETTE[(level.coerceIn(0f, 1f) * (SHADES - 1)).toInt()]

private fun colorAt(level: Float): Color {
    val upper = STOPS.indexOfFirst { it.first >= level }.coerceAtLeast(1)
    val (startLevel, startColor) = STOPS[upper - 1]
    val (endLevel, endColor) = STOPS[upper]
    return lerp(startColor, endColor, (level - startLevel) / (endLevel - startLevel))
}
