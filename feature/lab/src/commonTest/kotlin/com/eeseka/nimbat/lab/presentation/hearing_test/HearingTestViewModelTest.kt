package com.eeseka.nimbat.lab.presentation.hearing_test

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.lab.model.HearingResult
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingResultUi
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingTestPhase
import com.eeseka.nimbat.sound.hearingBeep
import com.eeseka.nimbat.testing.collectInBackground
import com.eeseka.nimbat.testing.data.FakeAudioEngine
import com.eeseka.nimbat.testing.data.FakeHearingTestStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HearingTestViewModelTest {

    private companion object {
        const val BEEP_SLOT = 0
        const val SILENT_SLOT = 2
    }

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var audioEngine: FakeAudioEngine
    private lateinit var hearingTestStorage: FakeHearingTestStorage

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        audioEngine = FakeAudioEngine()
        hearingTestStorage = FakeHearingTestStorage()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `start plays one beep at 8 kHz then waits for an answer`() = hearingTest { viewModel ->
        viewModel.onAction(HearingTestAction.OnStartClick)
        advanceUntilIdle()

        assertThat(audioEngine.playCount).isEqualTo(1)
        assertThat(audioEngine.lastPlayed?.toList()).isEqualTo(hearingBeep(8_000.0).toList())
        assertThat(viewModel.state.value.phase).isEqualTo(HearingTestPhase.ANSWERING)
        assertThat(viewModel.state.value.playingSlot).isNull()
    }

    @Test
    fun `the right slot moves up to the next pitch`() = hearingTest { viewModel ->
        viewModel.onAction(HearingTestAction.OnStartClick)
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.onAction(HearingTestAction.OnSlotClick(BEEP_SLOT))

            assertThat(awaitItem()).isEqualTo(HearingTestEvent.RoundPassed)
        }
        advanceUntilIdle()

        assertThat(viewModel.state.value.frequencyHz).isEqualTo(10_000.0)
        assertThat(audioEngine.playCount).isEqualTo(2)
    }

    @Test
    fun `one wrong slot ends the test at the last pitch heard`() = hearingTest { viewModel ->
        viewModel.onAction(HearingTestAction.OnStartClick)
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.onAction(HearingTestAction.OnSlotClick(BEEP_SLOT))
            assertThat(awaitItem()).isEqualTo(HearingTestEvent.RoundPassed)
            advanceUntilIdle()

            viewModel.onAction(HearingTestAction.OnSlotClick(SILENT_SLOT))

            assertThat(awaitItem()).isEqualTo(HearingTestEvent.WrongSlot)
        }
        assertThat(viewModel.state.value.phase).isEqualTo(HearingTestPhase.FINISHED)
        assertThat(viewModel.state.value.result?.highestHeardHz).isEqualTo(8_000.0)
    }

    @Test
    fun `replay plays the same pitch in the same slot again`() = hearingTest(
        random = SlotRandom(BEEP_SLOT, SILENT_SLOT)
    ) { viewModel ->
        viewModel.onAction(HearingTestAction.OnStartClick)
        advanceUntilIdle()

        viewModel.onAction(HearingTestAction.OnReplayClick)
        assertThat(viewModel.state.value.phase).isEqualTo(HearingTestPhase.PLAYING)
        advanceUntilIdle()

        assertThat(audioEngine.playCount).isEqualTo(2)
        assertThat(viewModel.state.value.frequencyHz).isEqualTo(8_000.0)
        viewModel.onAction(HearingTestAction.OnSlotClick(BEEP_SLOT))
        assertThat(viewModel.state.value.frequencyHz).isEqualTo(10_000.0)
    }

    @Test
    fun `heard nothing on the first beep finishes with no pitch heard`() = hearingTest { viewModel ->
        viewModel.onAction(HearingTestAction.OnStartClick)
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.onAction(HearingTestAction.OnHeardNothingClick)

            assertThat(awaitItem()).isEqualTo(HearingTestEvent.TestFinished)
        }
        assertThat(viewModel.state.value.result).isNotNull()
        assertThat(viewModel.state.value.result?.highestHeardHz).isNull()
        assertThat(viewModel.state.value.lastResult?.highestHeardHz).isNull()
        assertThat(hearingTestStorage.lastResult.first()).isNotNull()
    }

    @Test
    fun `catching every beep finishes at 20 kHz`() = hearingTest { viewModel ->
        viewModel.onAction(HearingTestAction.OnStartClick)
        repeat(10) {
            advanceUntilIdle()
            viewModel.onAction(HearingTestAction.OnSlotClick(BEEP_SLOT))
        }

        assertThat(viewModel.state.value.phase).isEqualTo(HearingTestPhase.FINISHED)
        assertThat(viewModel.state.value.result?.highestHeardHz).isEqualTo(20_000.0)
    }

    @Test
    fun `a finished test is saved and shows as the last result`() = hearingTest { viewModel ->
        viewModel.onAction(HearingTestAction.OnStartClick)
        advanceUntilIdle()
        viewModel.onAction(HearingTestAction.OnSlotClick(BEEP_SLOT))
        advanceUntilIdle()
        viewModel.onAction(HearingTestAction.OnHeardNothingClick)

        assertThat(hearingTestStorage.lastResult.first()?.highestHeardHz).isEqualTo(8_000.0)
        assertThat(viewModel.state.value.lastResult?.highestHeardHz).isEqualTo(8_000.0)
    }

    @Test
    fun `a saved result shows when the screen opens`() = hearingTest(
        saved = HearingResult(highestHeardHz = 16_000.0, testedAtMillis = 42L)
    ) { viewModel ->
        assertThat(viewModel.state.value.lastResult)
            .isEqualTo(HearingResultUi(highestHeardHz = 16_000.0, testedAtMillis = 42L))
    }

    @Test
    fun `clear asks first and only a confirm deletes the result`() = hearingTest { viewModel ->
        hearingTestStorage.saveResult(HearingResult(highestHeardHz = 16_000.0, testedAtMillis = 42L))

        viewModel.onAction(HearingTestAction.OnClearResultClick)
        assertThat(viewModel.state.value.showClearResultDialog).isTrue()
        viewModel.onAction(HearingTestAction.OnClearResultDismissed)
        assertThat(viewModel.state.value.lastResult).isNotNull()

        viewModel.onAction(HearingTestAction.OnClearResultClick)
        viewModel.onAction(HearingTestAction.OnClearResultConfirmed)

        assertThat(viewModel.state.value.showClearResultDialog).isFalse()
        assertThat(viewModel.state.value.lastResult).isNull()
    }

    @Test
    fun `stopping mid round plays nothing more and keeps the last result`() = hearingTest { viewModel ->
        viewModel.onAction(HearingTestAction.OnStartClick)
        advanceUntilIdle()
        viewModel.onAction(HearingTestAction.OnHeardNothingClick)
        viewModel.onAction(HearingTestAction.OnDoneClick)
        viewModel.onAction(HearingTestAction.OnStartClick)

        viewModel.onAction(HearingTestAction.OnStopClick)
        advanceUntilIdle()

        assertThat(audioEngine.playCount).isEqualTo(1)
        assertThat(viewModel.state.value.phase).isEqualTo(HearingTestPhase.IDLE)
        assertThat(viewModel.state.value.lastResult?.highestHeardHz).isNull()
        assertThat(viewModel.state.value.lastResult).isNotNull()
    }

    @Test
    fun `a speaker that fails ends the test and says why`() = hearingTest { viewModel ->
        audioEngine.playError = AudioError.SPEAKER_UNAVAILABLE

        viewModel.events.test {
            viewModel.onAction(HearingTestAction.OnStartClick)
            advanceUntilIdle()

            assertThat(awaitItem()).isInstanceOf<HearingTestEvent.Error>()
        }
        assertThat(viewModel.state.value.phase).isEqualTo(HearingTestPhase.IDLE)
    }

    private fun hearingTest(
        saved: HearingResult? = null,
        random: Random = SlotRandom(BEEP_SLOT),
        body: suspend TestScope.(HearingTestViewModel) -> Unit
    ): TestResult = runTest {
        saved?.let { hearingTestStorage.saveResult(it) }
        val viewModel = HearingTestViewModel(
            audioEngine = audioEngine,
            hearingTestStorage = hearingTestStorage,
            random = random
        )
        collectInBackground(viewModel.state)
        try {
            body(viewModel)
        } finally {
            viewModel.onAction(HearingTestAction.OnScreenStopped)
        }
    }

    private class SlotRandom(private vararg val slots: Int) : Random() {
        private var draws = 0

        override fun nextInt(until: Int): Int = slots[minOf(draws++, slots.lastIndex)]

        override fun nextBits(bitCount: Int): Int = error("Beep slots are only drawn with nextInt")
    }
}
