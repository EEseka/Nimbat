package com.eeseka.nimbat.how_far.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasLength
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.domain.ranging.RangingConstants
import com.eeseka.nimbat.core.domain.ranging.model.RangingUpdate
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.testing.collectInBackground
import com.eeseka.nimbat.testing.data.FakeAppPreferences
import com.eeseka.nimbat.testing.data.FakeDeviceNameProvider
import com.eeseka.nimbat.testing.data.FakePairingTransport
import com.eeseka.nimbat.testing.data.FakeRangingTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class HowFarViewModelTest {
    private companion object {
        val AFTER_ARRIVAL = 9.seconds
    }

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var pairingTransport: FakePairingTransport
    private lateinit var rangingTransport: FakeRangingTransport

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        pairingTransport = FakePairingTransport()
        rangingTransport = FakeRangingTransport()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opening it shows a 4-digit code and listens for a guest with it`() = howFarTest { viewModel ->
        viewModel.open(hostName = null)

        val code = viewModel.state.value.code
        assertThat(code).hasLength(4)
        assertThat(pairingTransport.hostedCode).isEqualTo(code.toInt())
        assertThat(pairingTransport.hostedFeature).isEqualTo(PartnerFeature.HOW_FAR)
    }

    @Test
    fun `the host starts measuring once a guest has had time to arrive`() = howFarTest { viewModel ->
        pairingTransport.guestNames = listOf("Emma's iPhone")

        viewModel.events.test {
            viewModel.open(hostName = null)
            assertThat(awaitItem()).isEqualTo(HowFarEvent.GuestConnected)
        }
        assertThat(viewModel.state.value.partnerName).isEqualTo("Emma's iPhone")
        assertThat(rangingTransport.isLeading).isFalse()

        advanceTimeBy(AFTER_ARRIVAL)

        assertThat(rangingTransport.isLeading).isTrue()
        assertThat(pairingTransport.isSounding).isFalse()
    }

    @Test
    fun `a guest answers the host without showing a code`() = howFarTest { viewModel ->
        viewModel.open(hostName = "Kitchen MacBook")

        assertThat(viewModel.state.value.isHost).isFalse()
        assertThat(viewModel.state.value.partnerName).isEqualTo("Kitchen MacBook")
        assertThat(rangingTransport.isFollowing).isTrue()
        assertThat(pairingTransport.isSounding).isFalse()
    }

    @Test
    fun `a reading shows its distance and adds its readings to the graph`() = howFarTest { viewModel ->
        viewModel.open(hostName = "Kitchen MacBook")

        rangingTransport.updates.emit(RangingUpdate.Reading(meters = 1.0, readings = listOf(1.0)))
        rangingTransport.updates.emit(RangingUpdate.Reading(meters = 1.0, readings = emptyList()))
        rangingTransport.updates.emit(RangingUpdate.Reading(meters = 1.5, readings = listOf(1.4, 1.5)))

        assertThat(viewModel.state.value.meters).isEqualTo(1.5)
        assertThat(viewModel.state.value.readings).containsExactly(1.0, 1.4, 1.5)
    }

    @Test
    fun `the graph keeps only the latest readings`() = howFarTest { viewModel ->
        viewModel.open(hostName = "Kitchen MacBook")

        repeat(RangingConstants.READINGS_KEPT + 1) {
            val meters = it.toDouble()
            rangingTransport.updates.emit(RangingUpdate.Reading(meters = meters, readings = listOf(meters)))
        }

        assertThat(viewModel.state.value.readings).hasSize(RangingConstants.READINGS_KEPT)
        assertThat(viewModel.state.value.readings.first()).isEqualTo(1.0)
    }

    @Test
    fun `each ping is counted for the scene`() = howFarTest { viewModel ->
        viewModel.open(hostName = "Kitchen MacBook")

        repeat(2) { rangingTransport.updates.emit(RangingUpdate.Pinged) }

        assertThat(viewModel.state.value.pings).isEqualTo(2)
    }

    @Test
    fun `three missed rounds in a row lose contact and a reading brings it back`() = howFarTest { viewModel ->
        viewModel.open(hostName = "Kitchen MacBook")

        viewModel.events.test {
            repeat(3) { rangingTransport.updates.emit(RangingUpdate.Missed) }
            assertThat(awaitItem()).isEqualTo(HowFarEvent.ContactLost)
        }
        assertThat(viewModel.state.value.isContactLost).isTrue()

        rangingTransport.updates.emit(RangingUpdate.Reading(meters = 1.0, readings = listOf(1.0)))

        assertThat(viewModel.state.value.isContactLost).isFalse()
    }

    @Test
    fun `a host that keeps missing shows its code again`() = howFarTest { viewModel ->
        pairingTransport.guestNames = listOf("Emma's iPhone")

        viewModel.events.test {
            viewModel.open(hostName = null)
            assertThat(awaitItem()).isEqualTo(HowFarEvent.GuestConnected)
            advanceTimeBy(AFTER_ARRIVAL)
            pairingTransport.guestNames = emptyList()

            repeat(5) { rangingTransport.updates.emit(RangingUpdate.Missed) }
            assertThat(awaitItem()).isEqualTo(HowFarEvent.ContactLost)
        }

        assertThat(viewModel.state.value.partnerName).isNull()
        assertThat(rangingTransport.isLeading).isFalse()
        assertThat(pairingTransport.isSounding).isTrue()
    }

    @Test
    fun `a guest that keeps missing says the host has gone`() = howFarTest { viewModel ->
        viewModel.open(hostName = "Kitchen MacBook")

        viewModel.events.test {
            repeat(5) { rangingTransport.updates.emit(RangingUpdate.Missed) }
            assertThat(awaitItem()).isEqualTo(HowFarEvent.ContactLost)
        }
        assertThat(viewModel.state.value.isHostGone).isTrue()

        rangingTransport.updates.emit(RangingUpdate.Reading(meters = 1.0, readings = listOf(1.0)))

        assertThat(viewModel.state.value.isHostGone).isFalse()
    }

    @Test
    fun `a sound failure stops listening until tried again`() = howFarTest { viewModel ->
        rangingTransport.error = AudioError.MICROPHONE_UNAVAILABLE

        viewModel.events.test {
            viewModel.open(hostName = "Kitchen MacBook")
            assertThat(awaitItem()).isInstanceOf(HowFarEvent.Error::class)
        }
        assertThat(viewModel.state.value.hasStopped).isTrue()

        rangingTransport.error = null
        viewModel.onAction(HowFarAction.OnTryAgainClick)

        assertThat(viewModel.state.value.hasStopped).isFalse()
        assertThat(rangingTransport.isFollowing).isTrue()
    }

    @Test
    fun `coming back after a sound failure listens again`() = howFarTest { viewModel ->
        rangingTransport.error = AudioError.MICROPHONE_UNAVAILABLE
        viewModel.events.test {
            viewModel.open(hostName = "Kitchen MacBook")
            assertThat(awaitItem()).isInstanceOf(HowFarEvent.Error::class)
        }

        rangingTransport.error = null
        viewModel.onAction(HowFarAction.OnScreenStopped)
        viewModel.onAction(HowFarAction.OnScreenStarted)

        assertThat(viewModel.state.value.hasStopped).isFalse()
        assertThat(rangingTransport.isFollowing).isTrue()
    }

    @Test
    fun `a host that leaves before the guest arrives shows its code again`() = howFarTest { viewModel ->
        pairingTransport.guestNames = listOf("Emma's iPhone")
        viewModel.events.test {
            viewModel.open(hostName = null)
            assertThat(awaitItem()).isEqualTo(HowFarEvent.GuestConnected)
        }

        pairingTransport.guestNames = emptyList()
        viewModel.onAction(HowFarAction.OnScreenStopped)
        viewModel.onAction(HowFarAction.OnScreenStarted)

        assertThat(viewModel.state.value.partnerName).isNull()
        assertThat(pairingTransport.isSounding).isTrue()
    }

    @Test
    fun `a blocked microphone does not listen`() = howFarTest { viewModel ->
        viewModel.onAction(HowFarAction.OnOpened(hostName = "Kitchen MacBook"))
        viewModel.onAction(HowFarAction.OnScreenStarted)
        viewModel.onAction(HowFarAction.OnMicrophonePermissionChecked(PermissionState.PERMANENTLY_DENIED))

        assertThat(rangingTransport.isFollowing).isFalse()
    }

    @Test
    fun `leaving the screen stops listening`() = howFarTest { viewModel ->
        viewModel.open(hostName = "Kitchen MacBook")

        viewModel.onAction(HowFarAction.OnScreenStopped)

        assertThat(rangingTransport.isFollowing).isFalse()
    }

    private fun howFarTest(body: suspend TestScope.(HowFarViewModel) -> Unit): TestResult = runTest {
        val viewModel = HowFarViewModel(
            pairingTransport = pairingTransport,
            rangingTransport = rangingTransport,
            appPreferences = FakeAppPreferences(),
            deviceNameProvider = FakeDeviceNameProvider()
        )
        collectInBackground(viewModel.state)
        try {
            body(viewModel)
        } finally {
            viewModel.onAction(HowFarAction.OnScreenStopped)
        }
    }

    private fun HowFarViewModel.open(hostName: String?) {
        onAction(HowFarAction.OnOpened(hostName))
        onAction(HowFarAction.OnScreenStarted)
        onAction(HowFarAction.OnMicrophonePermissionChecked(PermissionState.GRANTED))
    }
}
