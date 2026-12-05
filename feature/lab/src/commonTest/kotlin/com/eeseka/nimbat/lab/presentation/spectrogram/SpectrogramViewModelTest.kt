package com.eeseka.nimbat.lab.presentation.spectrogram

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isGreaterThan
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.eeseka.nimbat.core.data.audio.AudioSpectrumSensor
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.SpectrumSensor
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.sound.HeardPitch
import com.eeseka.nimbat.sound.SPECTROGRAM_HISTORY_COLUMNS
import com.eeseka.nimbat.sound.SPECTROGRAM_ROWS
import com.eeseka.nimbat.sound.SpectrumColumn
import com.eeseka.nimbat.sound.dopplerTone
import com.eeseka.nimbat.testing.collectInBackground
import com.eeseka.nimbat.testing.data.FakeAudioEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class SpectrogramViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var audioEngine: FakeAudioEngine

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        audioEngine = FakeAudioEngine().apply { isSpeakerHeard = false }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `nothing is drawn until the microphone is allowed`() = spectrogramTest(
        sensor = ScriptedSpectrumSensor(column(loudestHz = null))
    ) { viewModel ->
        viewModel.onAction(SpectrogramAction.OnScreenStarted)

        assertThat(viewModel.state.value.columnCount).isEqualTo(0L)
    }

    @Test
    fun `an allowed microphone draws each column`() = spectrogramTest(
        sensor = ScriptedSpectrumSensor(column(loudestHz = null), column(loudestHz = null))
    ) { viewModel ->
        viewModel.listen()

        assertThat(viewModel.state.value.columnCount).isEqualTo(2L)
        assertThat(viewModel.state.value.recentColumns.size).isEqualTo(2)
    }

    @Test
    fun `the picture survives the screen stopping and starting like an Android rotation`() = spectrogramTest(
        sensor = ScriptedSpectrumSensor(column(loudestHz = null), column(loudestHz = null))
    ) { viewModel ->
        viewModel.listen()

        viewModel.onAction(SpectrogramAction.OnScreenStopped)
        viewModel.onAction(SpectrogramAction.OnScreenStarted)

        assertThat(viewModel.state.value.columnCount).isEqualTo(4L)
        assertThat(viewModel.state.value.recentColumns.size).isEqualTo(4)
    }

    @Test
    fun `the graph keeps only its last 11 seconds`() = spectrogramTest(
        sensor = ScriptedSpectrumSensor(*Array(SPECTROGRAM_HISTORY_COLUMNS + 3) { column(loudestHz = null) })
    ) { viewModel ->
        viewModel.listen()

        assertThat(viewModel.state.value.recentColumns.size).isEqualTo(SPECTROGRAM_HISTORY_COLUMNS)
    }

    @Test
    fun `the loudest pitch of the last second shows only twice a second`() = spectrogramTest(
        sensor = ScriptedSpectrumSensor(
            *Array(11) { column(loudestHz = 1_000.0, decibels = -40.0) },
            column(loudestHz = 300.0, decibels = -20.0),
            column(loudestHz = 5_000.0, decibels = -10.0)
        )
    ) { viewModel ->
        viewModel.listen()

        assertThat(viewModel.state.value.loudestHz).isEqualTo(300.0)
    }

    @Test
    fun `a quiet half second keeps the pitch`() = spectrogramTest(
        sensor = ScriptedSpectrumSensor(
            *Array(12) { column(loudestHz = 1_000.0) },
            *Array(12) { column(loudestHz = null) }
        )
    ) { viewModel ->
        viewModel.listen()

        assertThat(viewModel.state.value.loudestHz).isEqualTo(1_000.0)
    }

    @Test
    fun `a full quiet second says nothing stands out`() = spectrogramTest(
        sensor = ScriptedSpectrumSensor(
            *Array(12) { column(loudestHz = 1_000.0) },
            *Array(24) { column(loudestHz = null) }
        )
    ) { viewModel ->
        viewModel.listen()

        assertThat(viewModel.state.value.loudestHz).isNull()
    }

    @Test
    fun `the tone button plays and stops the tone`() = spectrogramTest { viewModel ->
        viewModel.listen()

        viewModel.onAction(SpectrogramAction.OnToneClick)
        assertThat(audioEngine.isLooping).isTrue()
        assertThat(audioEngine.lastLooped?.toList()).isEqualTo(dopplerTone().toList())

        viewModel.onAction(SpectrogramAction.OnToneClick)
        assertThat(audioEngine.isLooping).isFalse()
    }

    @Test
    fun `leaving the screen silences the tone`() = spectrogramTest { viewModel ->
        viewModel.listen()
        viewModel.onAction(SpectrogramAction.OnToneClick)

        viewModel.onAction(SpectrogramAction.OnScreenStopped)

        assertThat(audioEngine.isLooping).isFalse()
        assertThat(viewModel.state.value.isTonePlaying).isFalse()
    }

    @Test
    fun `a speaker that fails turns the tone button back and says why`() = spectrogramTest { viewModel ->
        audioEngine.loopError = AudioError.SPEAKER_UNAVAILABLE
        viewModel.listen()

        viewModel.events.test {
            viewModel.onAction(SpectrogramAction.OnToneClick)

            assertThat(awaitItem()).isInstanceOf<SpectrogramEvent.Error>()
            assertThat(viewModel.state.value.isTonePlaying).isFalse()
        }
    }

    @Test
    fun `a microphone that fails stops and try again listens afresh`() = spectrogramTest { viewModel ->
        audioEngine.microphoneError = AudioError.MICROPHONE_UNAVAILABLE

        viewModel.events.test {
            viewModel.listen()

            assertThat(awaitItem()).isInstanceOf<SpectrogramEvent.Error>()
            assertThat(viewModel.state.value.isFailed).isTrue()
        }

        audioEngine.microphoneError = null
        viewModel.onAction(SpectrogramAction.OnTryAgainClick)
        advanceTimeBy(1_000.milliseconds)

        assertThat(viewModel.state.value.isFailed).isFalse()
        assertThat(viewModel.state.value.columnCount).isGreaterThan(0L)
    }

    @Test
    fun `coming back after a microphone failure listens again`() = spectrogramTest { viewModel ->
        audioEngine.microphoneError = AudioError.MICROPHONE_UNAVAILABLE
        viewModel.events.test {
            viewModel.listen()
            assertThat(awaitItem()).isInstanceOf<SpectrogramEvent.Error>()
        }

        audioEngine.microphoneError = null
        viewModel.onAction(SpectrogramAction.OnScreenStopped)
        viewModel.onAction(SpectrogramAction.OnScreenStarted)
        advanceTimeBy(1_000.milliseconds)

        assertThat(viewModel.state.value.isFailed).isFalse()
        assertThat(viewModel.state.value.columnCount).isGreaterThan(0L)
    }

    @Test
    fun `a blocked microphone opens settings from the allow button`() = spectrogramTest { viewModel ->
        viewModel.onAction(SpectrogramAction.OnMicrophonePermissionChecked(PermissionState.PERMANENTLY_DENIED))

        viewModel.events.test {
            viewModel.onAction(SpectrogramAction.OnAllowMicrophoneClick)

            assertThat(awaitItem()).isEqualTo(SpectrogramEvent.OpenMicrophoneSettings)
        }
    }

    // Each test leaves the screen at the end, so the fake mic's endless input can't keep runTest waiting
    private fun spectrogramTest(
        sensor: SpectrumSensor? = null,
        body: suspend TestScope.(SpectrogramViewModel) -> Unit
    ): TestResult = runTest {
        val viewModel = SpectrogramViewModel(
            spectrumSensor = sensor ?: AudioSpectrumSensor(audioEngine = audioEngine, soundDispatcher = testDispatcher)
        )
        collectInBackground(viewModel.state)
        try {
            body(viewModel)
        } finally {
            viewModel.onAction(SpectrogramAction.OnScreenStopped)
        }
    }

    private fun SpectrogramViewModel.listen() {
        onAction(SpectrogramAction.OnMicrophonePermissionChecked(PermissionState.GRANTED))
        onAction(SpectrogramAction.OnScreenStarted)
    }

    private fun column(loudestHz: Double?, decibels: Double = -40.0) = SpectrumColumn(
        levels = List(SPECTROGRAM_ROWS) { 0f },
        loudest = loudestHz?.let { HeardPitch(hertz = it, decibels = decibels) }
    )

    private class ScriptedSpectrumSensor(private vararg val columns: SpectrumColumn) : SpectrumSensor {
        override fun readings(): Flow<SpectrumColumn> = flow {
            columns.forEach { emit(it) }
            awaitCancellation()
        }

        override fun tone(): Flow<Nothing> = flow { awaitCancellation() }
    }
}
