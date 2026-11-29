package com.eeseka.nimbat.core.data.breathe.mappers

import com.eeseka.nimbat.core.data.database.entities.BreatheMeasureEntity
import com.eeseka.nimbat.core.domain.breathe.model.BreatheMeasure

fun BreatheMeasureEntity.toBreatheMeasure(): BreatheMeasure = BreatheMeasure(
    id = id,
    measuredAtMillis = measuredAtMillis,
    durationMillis = durationMillis,
    breathsPerMinute = breathsPerMinute
)
