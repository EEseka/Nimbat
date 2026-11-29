package com.eeseka.nimbat.breathe.presentation.mappers

import com.eeseka.nimbat.breathe.presentation.model.BreatheMeasureUi
import com.eeseka.nimbat.core.domain.breathe.model.BreatheMeasure

fun BreatheMeasure.toBreatheMeasureUi(): BreatheMeasureUi = BreatheMeasureUi(
    id = id,
    measuredAtMillis = measuredAtMillis,
    durationMillis = durationMillis,
    breathsPerMinute = breathsPerMinute
)
