package com.eeseka.nimbat.lab.presentation.util

import kotlin.math.roundToInt

fun formatPitch(hertz: Double): String = if (hertz < 1_000) {
    "${hertz.roundToInt()}${Typography.nbsp}Hz"
} else {
    "${formatKilohertz(hertz)}${Typography.nbsp}kHz"
}

fun formatKilohertz(hertz: Double): String {
    val tenths = (hertz / 100).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}
