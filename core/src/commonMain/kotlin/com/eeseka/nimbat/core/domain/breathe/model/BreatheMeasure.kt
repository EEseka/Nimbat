package com.eeseka.nimbat.core.domain.breathe.model

data class BreatheMeasure(
    val id: Long,
    val measuredAtMillis: Long,
    val durationMillis: Long,
    val breathsPerMinute: Int
)
