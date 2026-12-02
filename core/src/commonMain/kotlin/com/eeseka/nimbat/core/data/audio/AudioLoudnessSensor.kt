package com.eeseka.nimbat.core.data.audio

import com.eeseka.nimbat.core.data.audio.util.restartWhenStalled
import com.eeseka.nimbat.core.domain.audio.AudioEngine
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.audio.LoudnessSensor
import com.eeseka.nimbat.core.domain.audio.util.inBlocksOf
import com.eeseka.nimbat.core.domain.util.onFailure
import com.eeseka.nimbat.sound.DOPPLER_BLOCK_SIZE
import com.eeseka.nimbat.sound.DOPPLER_HOP
import com.eeseka.nimbat.sound.LoudnessDetector
import com.eeseka.nimbat.sound.LoudnessReading
import com.eeseka.nimbat.sound.dopplerTone
import com.eeseka.nimbat.sound.toneLevel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class AudioLoudnessSensor(
    private val audioEngine: AudioEngine,
    private val soundDispatcher: CoroutineDispatcher = Dispatchers.Default
) : LoudnessSensor {

    override fun readings(): Flow<LoudnessReading> = flow {
        val detector = LoudnessDetector()
        emitAll(
            audioEngine.microphone()
                .inBlocksOf(size = DOPPLER_BLOCK_SIZE, step = DOPPLER_HOP)
                .map { block -> detector.read(toneLevel(block)) }
                .flowOn(soundDispatcher)
        )
    }.restartWhenStalled()

    override fun beacon(): Flow<Nothing> = flow {
        audioEngine.loop(dopplerTone()).onFailure { throw AudioErrorException(it) }
    }
}
