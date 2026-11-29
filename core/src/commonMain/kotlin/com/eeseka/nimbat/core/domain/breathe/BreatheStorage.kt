package com.eeseka.nimbat.core.domain.breathe

import com.eeseka.nimbat.core.domain.breathe.model.BreatheMeasure
import kotlinx.coroutines.flow.Flow

interface BreatheStorage {
    companion object {
        const val MEASURES_KEPT = 50
    }

    val measures: Flow<List<BreatheMeasure>>

    suspend fun addMeasure(measuredAtMillis: Long, durationMillis: Long, breathsPerMinute: Int)
    suspend fun clear()
}
