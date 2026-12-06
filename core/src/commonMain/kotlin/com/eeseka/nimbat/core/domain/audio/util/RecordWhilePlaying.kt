package com.eeseka.nimbat.core.domain.audio.util

import com.eeseka.nimbat.core.domain.audio.AudioEngine
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.util.EmptyResult
import com.eeseka.nimbat.core.domain.util.Result
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private val MIC_WARM_UP = 500.milliseconds
private val LISTEN_AFTER = 300.milliseconds

/** Records from [MIC_WARM_UP] before [sound] plays until [LISTEN_AFTER] after it. */
suspend fun AudioEngine.recordWhilePlaying(sound: FloatArray): Result<FloatArray, AudioError> {
    val blocks = mutableListOf<FloatArray>()
    val played: EmptyResult<AudioError> = try {
        coroutineScope {
            launch { microphone().collect { blocks += it } }
            delay(MIC_WARM_UP)
            val played = play(sound)
            if (played is Result.Success) delay(LISTEN_AFTER)
            coroutineContext.cancelChildren()
            played
        }
    } catch (e: AudioErrorException) {
        return Result.Failure(e.error)
    }
    (played as? Result.Failure)?.let { return it }
    if (blocks.isEmpty()) return Result.Failure(AudioError.MICROPHONE_UNAVAILABLE)

    val samples = FloatArray(blocks.sumOf { it.size })
    var offset = 0
    blocks.forEach { block ->
        block.copyInto(samples, destinationOffset = offset)
        offset += block.size
    }
    return Result.Success(samples)
}
