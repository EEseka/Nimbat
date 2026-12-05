package com.eeseka.nimbat.find_it.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.hasLength
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.audio.LoudnessSensor
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.find_it.presentation.model.HeatBand
import com.eeseka.nimbat.find_it.presentation.model.HuntPhase
import com.eeseka.nimbat.sound.LoudnessReading
import com.eeseka.nimbat.sound.spottedBeep
import com.eeseka.nimbat.sound.tickBeep
import com.eeseka.nimbat.testing.collectInBackground
import com.eeseka.nimbat.testing.data.FakeAppPreferences
import com.eeseka.nimbat.testing.data.FakeAudioEngine
import com.eeseka.nimbat.testing.data.FakeDeviceNameProvider
import com.eeseka.nimbat.testing.data.FakePairingTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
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
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class FindItViewModelTest {
    private companion object {
        val AFTER_ARRIVAL = 9.seconds
        const val HOST_NAME = "Kitchen MacBook"
    }

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var pairingTransport: FakePairingTransport
    private lateinit var loudnessSensor: ScriptedLoudnessSensor
    private lateinit var audioEngine: FakeAudioEngine

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        pairingTransport = FakePairingTransport()
        loudnessSensor = ScriptedLoudnessSensor()
        audioEngine = FakeAudioEngine()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opening it shows a 4-digit code and listens for a guest with it`() = findItTest { viewModel ->
        viewModel.open(hostName = null)

        val code = viewModel.state.value.code
        assertThat(code).hasLength(4)
        assertThat(pairingTransport.hostedCode).isEqualTo(code.toInt())
        assertThat(pairingTransport.hostedFeature).isEqualTo(PartnerFeature.FIND_IT)
    }

    @Test
    fun `the host plays the tone once a guest has had time to arrive`() = findItTest { viewModel ->
        pairingTransport.guestNames = listOf("Emma's iPhone")

        viewModel.events.test {
            viewModel.open(hostName = null)
            assertThat(awaitItem()).isEqualTo(FindItEvent.GuestConnected)
        }
        assertThat(loudnessSensor.isBeaconOn).isFalse()

        advanceTimeBy(AFTER_ARRIVAL)

        assertThat(loudnessSensor.isBeaconOn).isTrue()
        assertThat(pairingTransport.isSounding).isFalse()
    }

    @Test
    fun `a guest listens for the host without showing a code`() = findItTest { viewModel ->
        viewModel.open(hostName = HOST_NAME)

        assertThat(viewModel.state.value.isHost).isFalse()
        assertThat(viewModel.state.value.partnerName).isEqualTo(HOST_NAME)
        assertThat(loudnessSensor.isListening).isTrue()
    }

    @Test
    fun `heat runs from the quietest spot so far up to 24 dB louder`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -30.0)

        viewModel.events.test {
            hear(-18.0)
            assertThat(viewModel.state.value.heat).isEqualTo(0.5f)
            hear(-2.0)
            assertThat(viewModel.state.value.heat).isEqualTo(1f)
            hear(-40.0)
            assertThat(viewModel.state.value.heat).isEqualTo(0f)
            hear(-28.0)
            assertThat(viewModel.state.value.heat).isEqualTo(0.5f)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `starting beside it warms up after walking away and back`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -4.0)

        viewModel.events.test {
            hear(-30.0)
            assertThat(viewModel.state.value.heatBand).isEqualTo(HeatBand.COLD)
            hear(-6.0)
            assertThat(viewModel.state.value.heatBand).isEqualTo(HeatBand.VERY_HOT)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `reaching a hotter band says so`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -20.0)

        viewModel.events.test {
            hear(-12.0)
            assertThat(awaitItem()).isEqualTo(FindItEvent.GotWarmer)
        }

        assertThat(viewModel.state.value.heatBand).isEqualTo(HeatBand.COOL)
    }

    @Test
    fun `dropping to a colder band says so`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -20.0)

        viewModel.events.test {
            hear(-12.0)
            assertThat(awaitItem()).isEqualTo(FindItEvent.GotWarmer)
            hear(-20.0)
            assertThat(awaitItem()).isEqualTo(FindItEvent.GotColder)
        }

        assertThat(viewModel.state.value.heatBand).isEqualTo(HeatBand.COLD)
    }

    @Test
    fun `the beeps speed up as it gets hotter`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -20.0)
        val coldStart = audioEngine.playCount
        advanceTimeBy(6.seconds)
        val coldTicks = audioEngine.playCount - coldStart

        viewModel.events.test {
            hear(4.0)
            cancelAndIgnoreRemainingEvents()
        }
        val hotStart = audioEngine.playCount
        advanceTimeBy(6.seconds)
        val hotTicks = audioEngine.playCount - hotStart

        assertThat(coldTicks).isEqualTo(4)
        assertThat(hotTicks).isEqualTo(40)
        assertThat(audioEngine.lastPlayed?.toList()).isEqualTo(tickBeep().toList())
    }

    @Test
    fun `the beeps stop while the tone can't be heard`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -20.0)
        viewModel.events.test {
            loudnessSensor.heard.emit(LoudnessReading(levelDb = -20.0, isHeard = false))
            assertThat(awaitItem()).isEqualTo(FindItEvent.ToneLost)
        }
        val silentStart = audioEngine.playCount

        advanceTimeBy(6.seconds)

        assertThat(audioEngine.playCount).isEqualTo(silentStart)
    }

    @Test
    fun `hovering at a band edge doesn't flicker`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -20.0)

        viewModel.events.test {
            hear(-14.0)
            assertThat(awaitItem()).isEqualTo(FindItEvent.GotWarmer)
            hear(-16.0)
            hear(-15.0)
            hear(-16.0)
            expectNoEvents()
        }

        assertThat(viewModel.state.value.heatBand).isEqualTo(HeatBand.COOL)
    }

    @Test
    fun `starting before the tone arrives measures from the first real level`() = findItTest { viewModel ->
        viewModel.open(hostName = HOST_NAME)
        viewModel.onAction(FindItAction.OnStartClick)
        loudnessSensor.heard.emit(LoudnessReading(levelDb = null, isHeard = true))

        hear(-20.0)

        assertThat(viewModel.state.value.heat).isEqualTo(0f)
        assertThat(viewModel.state.value.heatBand).isEqualTo(HeatBand.COLD)
    }

    @Test
    fun `readings before the start give no hints`() = findItTest { viewModel ->
        viewModel.open(hostName = HOST_NAME)

        viewModel.events.test {
            hear(-30.0)
            hear(-10.0)
            expectNoEvents()
        }

        assertThat(viewModel.state.value.huntPhase).isEqualTo(HuntPhase.READY)
    }

    @Test
    fun `losing the tone says so once and hearing it again clears it`() = findItTest { viewModel ->
        viewModel.open(hostName = HOST_NAME)
        hear(-20.0)

        viewModel.events.test {
            loudnessSensor.heard.emit(LoudnessReading(levelDb = -20.0, isHeard = false))
            loudnessSensor.heard.emit(LoudnessReading(levelDb = -20.0, isHeard = false))
            assertThat(awaitItem()).isEqualTo(FindItEvent.ToneLost)
            expectNoEvents()
        }
        assertThat(viewModel.state.value.isToneHeard).isFalse()

        hear(-20.0)

        assertThat(viewModel.state.value.isToneHeard).isTrue()
    }

    @Test
    fun `got it stops the clock and plays the spotted beep`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -20.0)
        advanceTimeBy(42.seconds + 1.milliseconds)

        viewModel.events.test {
            viewModel.onAction(FindItAction.OnGotItClick)
            assertThat(awaitItem()).isEqualTo(FindItEvent.Spotted)
        }
        advanceTimeBy(10.seconds)

        assertThat(viewModel.state.value.huntPhase).isEqualTo(HuntPhase.SPOTTED)
        assertThat(viewModel.state.value.huntSeconds).isEqualTo(42)
        assertThat(audioEngine.lastPlayed?.toList()).isEqualTo(spottedBeep().toList())
    }

    @Test
    fun `with the beep off the hints are silent`() = findItTest { viewModel ->
        viewModel.onAction(FindItAction.OnBeepClick)
        viewModel.startHunt(fromDb = -20.0)

        viewModel.events.test {
            hear(-12.0)
            assertThat(awaitItem()).isEqualTo(FindItEvent.GotWarmer)
        }

        assertThat(viewModel.state.value.isBeepOn).isFalse()
        assertThat(audioEngine.lastPlayed).isNull()
    }

    @Test
    fun `giving up and done both go back to ready`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -20.0)
        viewModel.onAction(FindItAction.OnGiveUpClick)
        assertThat(viewModel.state.value.huntPhase).isEqualTo(HuntPhase.READY)

        viewModel.onAction(FindItAction.OnStartClick)
        viewModel.events.test {
            viewModel.onAction(FindItAction.OnGotItClick)
            assertThat(awaitItem()).isEqualTo(FindItEvent.Spotted)
        }
        viewModel.onAction(FindItAction.OnDoneClick)

        assertThat(viewModel.state.value.huntPhase).isEqualTo(HuntPhase.READY)
    }

    @Test
    fun `leaving the screen ends the hunt and stops listening`() = findItTest { viewModel ->
        viewModel.startHunt(fromDb = -20.0)

        viewModel.onAction(FindItAction.OnScreenStopped)

        assertThat(viewModel.state.value.huntPhase).isEqualTo(HuntPhase.READY)
        assertThat(loudnessSensor.isListening).isFalse()
    }

    @Test
    fun `a sound failure stops listening until tried again`() = findItTest { viewModel ->
        loudnessSensor.error = AudioError.MICROPHONE_UNAVAILABLE

        viewModel.events.test {
            viewModel.open(hostName = HOST_NAME)
            assertThat(awaitItem()).isInstanceOf(FindItEvent.Error::class)
        }
        assertThat(viewModel.state.value.hasStopped).isTrue()

        loudnessSensor.error = null
        viewModel.onAction(FindItAction.OnTryAgainClick)

        assertThat(viewModel.state.value.hasStopped).isFalse()
        assertThat(loudnessSensor.isListening).isTrue()
    }

    @Test
    fun `coming back after a sound failure listens again`() = findItTest { viewModel ->
        loudnessSensor.error = AudioError.MICROPHONE_UNAVAILABLE
        viewModel.events.test {
            viewModel.open(hostName = HOST_NAME)
            assertThat(awaitItem()).isInstanceOf(FindItEvent.Error::class)
        }

        loudnessSensor.error = null
        viewModel.onAction(FindItAction.OnScreenStopped)
        viewModel.onAction(FindItAction.OnScreenStarted)

        assertThat(viewModel.state.value.hasStopped).isFalse()
        assertThat(loudnessSensor.isListening).isTrue()
    }

    @Test
    fun `a host that leaves before the guest arrives shows its code again`() = findItTest { viewModel ->
        pairingTransport.guestNames = listOf("Emma's iPhone")
        viewModel.events.test {
            viewModel.open(hostName = null)
            assertThat(awaitItem()).isEqualTo(FindItEvent.GuestConnected)
        }

        pairingTransport.guestNames = emptyList()
        viewModel.onAction(FindItAction.OnScreenStopped)
        viewModel.onAction(FindItAction.OnScreenStarted)

        assertThat(viewModel.state.value.partnerName).isNull()
        assertThat(pairingTransport.isSounding).isTrue()
    }

    private fun findItTest(body: suspend TestScope.(FindItViewModel) -> Unit): TestResult = runTest {
        val viewModel = FindItViewModel(
            pairingTransport = pairingTransport,
            loudnessSensor = loudnessSensor,
            audioEngine = audioEngine,
            appPreferences = FakeAppPreferences(),
            deviceNameProvider = FakeDeviceNameProvider()
        )
        collectInBackground(viewModel.state)
        try {
            body(viewModel)
        } finally {
            viewModel.onAction(FindItAction.OnScreenStopped)
        }
    }

    private fun FindItViewModel.open(hostName: String?) {
        onAction(FindItAction.OnOpened(hostName))
        onAction(FindItAction.OnScreenStarted)
        onAction(FindItAction.OnMicrophonePermissionChecked(PermissionState.GRANTED))
    }

    private suspend fun FindItViewModel.startHunt(fromDb: Double) {
        open(hostName = HOST_NAME)
        onAction(FindItAction.OnStartClick)
        hear(fromDb)
    }

    private suspend fun hear(levelDb: Double) {
        loudnessSensor.heard.emit(LoudnessReading(levelDb = levelDb, isHeard = true))
    }

    private class ScriptedLoudnessSensor : LoudnessSensor {
        val heard = MutableSharedFlow<LoudnessReading>()
        var error: AudioError? = null
        var isListening = false
            private set
        var isBeaconOn = false
            private set

        override fun readings(): Flow<LoudnessReading> = flow {
            error?.let { throw AudioErrorException(it) }
            isListening = true
            try {
                heard.collect { emit(it) }
            } finally {
                isListening = false
            }
        }

        override fun beacon(): Flow<Nothing> = flow {
            isBeaconOn = true
            try {
                awaitCancellation()
            } finally {
                isBeaconOn = false
            }
        }
    }
}
