package com.eeseka.nimbat.testing.data

import com.eeseka.nimbat.core.domain.breathe.BreatheStorage
import com.eeseka.nimbat.core.domain.breathe.model.BreatheMeasure
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeBreatheStorage : BreatheStorage {
    private val measuresFlow = MutableStateFlow<List<BreatheMeasure>>(emptyList())
    override val measures: Flow<List<BreatheMeasure>> = measuresFlow

    override suspend fun addMeasure(measuredAtMillis: Long, durationMillis: Long, breathsPerMinute: Int) {
        val measure = BreatheMeasure(
            id = (measuresFlow.value.maxOfOrNull { it.id } ?: 0L) + 1,
            measuredAtMillis = measuredAtMillis,
            durationMillis = durationMillis,
            breathsPerMinute = breathsPerMinute
        )
        measuresFlow.update { listOf(measure) + it }
    }

    override suspend fun clear() {
        measuresFlow.value = emptyList()
    }
}
