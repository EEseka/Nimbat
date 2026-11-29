package com.eeseka.nimbat.core.data.breathe

import com.eeseka.nimbat.core.data.breathe.mappers.toBreatheMeasure
import com.eeseka.nimbat.core.data.database.NimbatDatabase
import com.eeseka.nimbat.core.data.database.entities.BreatheMeasureEntity
import com.eeseka.nimbat.core.domain.breathe.BreatheStorage
import com.eeseka.nimbat.core.domain.breathe.model.BreatheMeasure
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomBreatheStorage(
    private val database: NimbatDatabase
) : BreatheStorage {

    override val measures: Flow<List<BreatheMeasure>> = database.breatheDao.getMeasures().map { measures ->
        measures.map { it.toBreatheMeasure() }
    }

    override suspend fun addMeasure(measuredAtMillis: Long, durationMillis: Long, breathsPerMinute: Int) {
        database.breatheDao.insertMeasure(
            BreatheMeasureEntity(
                measuredAtMillis = measuredAtMillis,
                durationMillis = durationMillis,
                breathsPerMinute = breathsPerMinute
            )
        )
        database.breatheDao.deleteOldMeasures(keep = BreatheStorage.MEASURES_KEPT)
    }

    override suspend fun clear() {
        database.breatheDao.deleteAllMeasures()
    }
}
