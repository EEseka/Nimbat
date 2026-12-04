package com.eeseka.nimbat.testing.data

import com.eeseka.nimbat.core.domain.lab.HearingTestStorage
import com.eeseka.nimbat.core.domain.lab.model.HearingResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeHearingTestStorage : HearingTestStorage {
    private val lastResultFlow = MutableStateFlow<HearingResult?>(null)
    override val lastResult: Flow<HearingResult?> = lastResultFlow

    override suspend fun saveResult(result: HearingResult) {
        lastResultFlow.value = result
    }

    override suspend fun clear() {
        lastResultFlow.value = null
    }
}
