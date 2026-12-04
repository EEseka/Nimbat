package com.eeseka.nimbat.core.data.audio

import com.eeseka.nimbat.core.data.audio.util.restartWhenStalled
import com.eeseka.nimbat.core.domain.audio.AudioEngine
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.audio.SpectrumSensor
import com.eeseka.nimbat.core.domain.audio.util.inBlocksOf
import com.eeseka.nimbat.core.domain.util.onFailure
import com.eeseka.nimbat.sound.DOPPLER_BLOCK_SIZE
import com.eeseka.nimbat.sound.DOPPLER_HOP
import com.eeseka.nimbat.sound.SpectrumColumn
import com.eeseka.nimbat.sound.dopplerTone
import com.eeseka.nimbat.sound.spectrumColumn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class AudioSpectrumSensor(
    private val audioEngine: AudioEngine,
    private val soundDispatcher: CoroutineDispatcher = Dispatchers.Default
) : SpectrumSensor {

    override fun readings(): Flow<SpectrumColumn> = audioEngine.microphone()
        .inBlocksOf(size = DOPPLER_BLOCK_SIZE, step = DOPPLER_HOP)
        .map { block -> spectrumColumn(block) }
        .flowOn(soundDispatcher)
        .restartWhenStalled()

    override fun tone(): Flow<Nothing> = flow {
        audioEngine.loop(dopplerTone()).onFailure { throw AudioErrorException(it) }
    }
}
