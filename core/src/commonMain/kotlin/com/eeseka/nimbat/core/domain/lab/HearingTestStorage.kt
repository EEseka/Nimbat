package com.eeseka.nimbat.core.domain.lab

import com.eeseka.nimbat.core.domain.lab.model.HearingResult
import kotlinx.coroutines.flow.Flow

interface HearingTestStorage {
    val lastResult: Flow<HearingResult?>

    suspend fun saveResult(result: HearingResult)
    suspend fun clear()
}
