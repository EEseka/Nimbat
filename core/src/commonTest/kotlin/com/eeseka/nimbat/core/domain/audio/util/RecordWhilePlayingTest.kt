package com.eeseka.nimbat.core.domain.audio.util

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isTrue
import assertk.assertions.prop
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.util.Result
import com.eeseka.nimbat.testing.data.FakeAudioEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class RecordWhilePlayingTest {

    private val engine = FakeAudioEngine()
    private val sound = FloatArray(4_800) { 0.5f }

    @Test
    fun `the recording holds the sound it played`() = runTest {
        val result = engine.recordWhilePlaying(sound)

        assertThat(result).isInstanceOf<Result.Success<FloatArray>>()
            .prop(Result.Success<FloatArray>::data)
            .transform { recording -> recording.any { it == 0.5f } }
            .isTrue()
    }

    @Test
    fun `a mic that goes quiet for good ends the recording as unavailable`() = runTest {
        engine.stallingRecordings = 1

        val result = engine.recordWhilePlaying(sound)

        assertThat(result).isEqualTo(Result.Failure(AudioError.MICROPHONE_UNAVAILABLE))
    }

    @Test
    fun `a speaker that fails ends the recording with its error`() = runTest {
        engine.playError = AudioError.SPEAKER_UNAVAILABLE

        val result = engine.recordWhilePlaying(sound)

        assertThat(result).isEqualTo(Result.Failure(AudioError.SPEAKER_UNAVAILABLE))
    }
}
