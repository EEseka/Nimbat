package com.eeseka.nimbat.breathe.presentation.model

data class BreatheMeasureUi(
    val id: Long,
    val measuredAtMillis: Long,
    val durationMillis: Long,
    val breathsPerMinute: Int
)
