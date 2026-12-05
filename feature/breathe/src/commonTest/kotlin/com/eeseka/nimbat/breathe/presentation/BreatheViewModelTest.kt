package com.eeseka.nimbat.breathe.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import assertk.assertions.single
import com.eeseka.nimbat.breathe.presentation.model.BreathePhase
import com.eeseka.nimbat.core.data.audio.AudioBreathSensor
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.BreathSensor
import com.eeseka.nimbat.core.domain.breathe.BreatheConstants
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.sound.BreathReading
import com.eeseka.nimbat.sound.DOPPLER_BLOCK_SIZE
import com.eeseka.nimbat.testing.collectInBackground
import com.eeseka.nimbat.testing.data.FakeAppPreferences
import com.eeseka.nimbat.testing.data.FakeAudioEngine
import com.eeseka.nimbat.testing.data.FakeBreatheStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BreatheViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var audioEngine: FakeAudioEngine
    private lateinit var breatheStorage: FakeBreatheStorage

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        // One block straight away, so the tone starts without waiting on the fake mic's timer
        audioEngine = FakeAudioEngine().apply {
            isSpeakerHeard = false
            heard = listOf(FloatArray(DOPPLER_BLOCK_SIZE))
        }
        breatheStorage = FakeBreatheStorage()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `nothing plays until start is tapped`() = breatheTest { viewModel ->
        viewModel.onAction(BreatheAction.OnMicrophonePermissionChecked(PermissionState.GRANTED))

        assertThat(audioEngine.isLooping).isFalse()
        assertThat(viewModel.state.value.phase).isEqualTo(BreathePhase.IDLE)
    }

    @Test
    fun `start plays the tone and learns the room first`() = breatheTest { viewModel ->
        viewModel.start()

        assertThat(audioEngine.isLooping).isTrue()
        assertThat(viewModel.state.value.phase).isEqualTo(BreathePhase.CALIBRATING)
    }

    @Test
    fun `stop silences the tone`() = breatheTest { viewModel ->
        viewModel.start()
        assertThat(audioEngine.isLooping).isTrue()

        viewModel.onAction(BreatheAction.OnStopClick)

        assertThat(audioEngine.isLooping).isFalse()
        assertThat(viewModel.state.value.phase).isEqualTo(BreathePhase.IDLE)
    }

    @Test
    fun `leaving the screen silences the tone`() = breatheTest { viewModel ->
        viewModel.start()
        assertThat(audioEngine.isLooping).isTrue()

        viewModel.onAction(BreatheAction.OnScreenStopped)

        assertThat(audioEngine.isLooping).isFalse()
    }

    @Test
    fun `an undecided microphone is asked for once by itself without showing as blocked`() = breatheTest { viewModel ->
        viewModel.onAction(BreatheAction.OnMicrophonePermissionChecked(PermissionState.NOT_DETERMINED))
        assertThat(viewModel.state.value.isRequestingMicrophone).isTrue()
        assertThat(viewModel.state.value.microphonePermission).isNull()

        viewModel.onAction(BreatheAction.OnMicrophonePermissionResolved(PermissionState.DENIED))
        viewModel.onAction(BreatheAction.OnMicrophonePermissionChecked(PermissionState.NOT_DETERMINED))
        assertThat(viewModel.state.value.isRequestingMicrophone).isFalse()
        assertThat(viewModel.state.value.microphonePermission).isEqualTo(PermissionState.NOT_DETERMINED)
    }

    @Test
    fun `a blocked microphone opens settings from the allow button`() = breatheTest { viewModel ->
        viewModel.onAction(BreatheAction.OnMicrophonePermissionChecked(PermissionState.PERMANENTLY_DENIED))

        viewModel.events.test {
            viewModel.onAction(BreatheAction.OnAllowMicrophoneClick)

            assertThat(awaitItem()).isEqualTo(BreatheEvent.OpenMicrophoneSettings)
        }
    }

    @Test
    fun `a microphone that fails stops measuring and says why`() = breatheTest { viewModel ->
        audioEngine.microphoneError = AudioError.MICROPHONE_UNAVAILABLE

        viewModel.events.test {
            viewModel.start()

            assertThat(awaitItem()).isInstanceOf<BreatheEvent.Error>()
            assertThat(viewModel.state.value.phase).isEqualTo(BreathePhase.FAILED)
        }
    }

    @Test
    fun `a rhythm shows rounded and buzzes once`() = breatheTest(
        sensor = ScriptedBreathSensor(measuring(breathsPerMinute = 14.4), measuring(breathsPerMinute = 15.1))
    ) { viewModel ->
        viewModel.events.test {
            viewModel.start()

            assertThat(awaitItem()).isEqualTo(BreatheEvent.RhythmFound)
            expectNoEvents()
            assertThat(viewModel.state.value.phase).isEqualTo(BreathePhase.MEASURING)
            assertThat(viewModel.state.value.breathsPerMinute).isEqualTo(15)
        }
    }

    @Test
    fun `stopping after a rhythm saves the last count`() = breatheTest(
        sensor = ScriptedBreathSensor(
            measuring(breathsPerMinute = 16.0),
            measuring(breathsPerMinute = null, isMoving = true)
        )
    ) { viewModel ->
        viewModel.events.test {
            viewModel.start()
            assertThat(awaitItem()).isEqualTo(BreatheEvent.RhythmFound)

            viewModel.onAction(BreatheAction.OnStopClick)

            assertThat(awaitItem()).isEqualTo(BreatheEvent.MeasureSaved)
        }
        assertThat(breatheStorage.measures.first()).single().transform { it.breathsPerMinute }.isEqualTo(16)
        assertThat(viewModel.state.value.measures).hasSize(1)
    }

    @Test
    fun `stopping before any rhythm saves nothing and says it was too short`() = breatheTest(
        sensor = ScriptedBreathSensor(measuring(breathsPerMinute = null))
    ) { viewModel ->
        viewModel.start()

        viewModel.events.test {
            viewModel.onAction(BreatheAction.OnStopClick)

            assertThat(awaitItem()).isEqualTo(BreatheEvent.MeasureTooShort)
        }
        assertThat(breatheStorage.measures.first()).isEmpty()
    }

    @Test
    fun `leaving the screen while idle says nothing`() = breatheTest { viewModel ->
        viewModel.events.test {
            viewModel.onAction(BreatheAction.OnScreenStopped)

            expectNoEvents()
        }
    }

    @Test
    fun `moving hides the count`() = breatheTest(
        sensor = ScriptedBreathSensor(
            measuring(breathsPerMinute = 12.0),
            measuring(breathsPerMinute = null, isMoving = true)
        )
    ) { viewModel ->
        viewModel.events.test {
            viewModel.start()
            assertThat(awaitItem()).isEqualTo(BreatheEvent.RhythmFound)

            assertThat(viewModel.state.value.isMoving).isTrue()
            assertThat(viewModel.state.value.breathsPerMinute).isNull()
        }
    }

    @Test
    fun `a rhythm too faint to follow says so`() = breatheTest(
        sensor = ScriptedBreathSensor(measuring(breathsPerMinute = null, isRhythmUnclear = true))
    ) { viewModel ->
        viewModel.start()

        assertThat(viewModel.state.value.isRhythmUnclear).isTrue()
        assertThat(viewModel.state.value.breathsPerMinute).isNull()
    }

    @Test
    fun `the chest line keeps only the last twelve seconds`() = breatheTest(
        sensor = ScriptedBreathSensor(
            *Array(BreatheConstants.CHEST_TRACE_LEVELS + 50) { measuring(breathsPerMinute = null) }
        )
    ) { viewModel ->
        viewModel.start()

        assertThat(viewModel.state.value.chestLevels).hasSize(BreatheConstants.CHEST_TRACE_LEVELS)
    }

    @Test
    fun `clearing measures asks first and then empties them`() = breatheTest { viewModel ->
        breatheStorage.addMeasure(measuredAtMillis = 0L, durationMillis = 60_000L, breathsPerMinute = 14)

        viewModel.onAction(BreatheAction.OnClearMeasuresClick)
        assertThat(viewModel.state.value.showClearMeasuresDialog).isTrue()
        viewModel.onAction(BreatheAction.OnClearMeasuresConfirmed)

        assertThat(viewModel.state.value.showClearMeasuresDialog).isFalse()
        assertThat(viewModel.state.value.measures).isEmpty()
    }

    // Each test leaves the screen at the end, so the fake mic's endless input can't keep runTest waiting
    private fun breatheTest(
        sensor: BreathSensor? = null,
        body: suspend TestScope.(BreatheViewModel) -> Unit
    ): TestResult = runTest {
        val viewModel = createViewModel(sensor)
        try {
            body(viewModel)
        } finally {
            viewModel.onAction(BreatheAction.OnScreenStopped)
        }
    }

    private fun TestScope.createViewModel(sensor: BreathSensor?): BreatheViewModel {
        val viewModel = BreatheViewModel(
            breathSensor = sensor ?: AudioBreathSensor(
                audioEngine = audioEngine,
                appPreferences = FakeAppPreferences(),
                soundDispatcher = testDispatcher
            ),
            breatheStorage = breatheStorage
        )
        collectInBackground(viewModel.state)
        return viewModel
    }

    private fun BreatheViewModel.start() {
        onAction(BreatheAction.OnMicrophonePermissionChecked(PermissionState.GRANTED))
        onAction(BreatheAction.OnStartClick)
    }

    private fun measuring(
        breathsPerMinute: Double?,
        isMoving: Boolean = false,
        isRhythmUnclear: Boolean = false
    ): BreathReading.Measuring = BreathReading.Measuring(
        chestLevel = 0.5f,
        breathsPerMinute = breathsPerMinute,
        isRhythmUnclear = isRhythmUnclear,
        isMoving = isMoving,
        isToneClear = true
    )

    /** Hands over [readings] in order, then waits until measuring stops, like a quiet room. */
    private class ScriptedBreathSensor(private vararg val readings: BreathReading) : BreathSensor {
        override fun readings(): Flow<BreathReading> = flow {
            readings.forEach { emit(it) }
            awaitCancellation()
        }
    }
}
