package com.eeseka.nimbat.core.domain.ranging.model

sealed interface RangingUpdate {
    data object Pinged : RangingUpdate
    data class Reading(val meters: Double, val readings: List<Double>) : RangingUpdate
    data object Missed : RangingUpdate
}
