package com.eeseka.nimbat.testing.data

import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.ranging.RangingTransport
import com.eeseka.nimbat.core.domain.ranging.model.RangingUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow

class FakeRangingTransport : RangingTransport {
    val updates = MutableSharedFlow<RangingUpdate>() // Handed to whoever is leading or following
    var error: AudioError? = null
    var isLeading = false
        private set
    var isFollowing = false
        private set

    override fun lead(): Flow<RangingUpdate> = flow {
        ranging(onChange = { isLeading = it })
    }

    override fun follow(): Flow<RangingUpdate> = flow {
        ranging(onChange = { isFollowing = it })
    }

    private suspend fun FlowCollector<RangingUpdate>.ranging(onChange: (Boolean) -> Unit) {
        error?.let { throw AudioErrorException(it) }
        onChange(true)
        try {
            updates.collect { emit(it) }
        } finally {
            onChange(false)
        }
    }
}
