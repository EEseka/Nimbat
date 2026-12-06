package com.eeseka.nimbat.core.data.audio

import com.eeseka.nimbat.core.domain.audio.HeadphoneMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.sound.sampled.AudioSystem
import kotlin.time.Duration.Companion.seconds

actual class NativeHeadphoneMonitor : HeadphoneMonitor {
    private companion object {
        val CHECK_EVERY = 3.seconds
        val HEADPHONE_NAME = Regex(HEADPHONE_NAME_PATTERN, RegexOption.IGNORE_CASE)
    }

    // Java Sound has no event for a device being plugged in
    actual override val isConnected: Flow<Boolean> = flow {
        while (true) {
            emit(AudioSystem.getMixerInfo().any { HEADPHONE_NAME.containsMatchIn(it.name) })
            delay(CHECK_EVERY)
        }
    }.flowOn(Dispatchers.IO)
}
