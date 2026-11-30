package com.eeseka.nimbat.home.presentation.placeholder

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasLength
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isTrue
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.home.presentation.model.HomeFeature
import com.eeseka.nimbat.testing.collectInBackground
import com.eeseka.nimbat.testing.data.FakeAppPreferences
import com.eeseka.nimbat.testing.data.FakeDeviceNameProvider
import com.eeseka.nimbat.testing.data.FakePairingTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class FeaturePlaceholderViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var pairingTransport: FakePairingTransport

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        pairingTransport = FakePairingTransport()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a partner feature shows a 4-digit code and listens for guests with it`() = placeholderTest { viewModel ->
        viewModel.open(HomeFeature.HOW_FAR)

        val code = viewModel.state.value.code
        assertThat(code).hasLength(4)
        assertThat(pairingTransport.hostedCode).isEqualTo(code.toInt())
        assertThat(pairingTransport.hostedFeature).isEqualTo(PartnerFeature.HOW_FAR)
        assertThat(pairingTransport.isSounding).isTrue()
    }

    @Test
    fun `a guest who connects is named and buzzes`() = placeholderTest { viewModel ->
        pairingTransport.guestNames = listOf("Emma's iPhone")

        viewModel.events.test {
            viewModel.open(HomeFeature.HOW_FAR)

            assertThat(awaitItem()).isEqualTo(FeaturePlaceholderEvent.GuestConnected)
        }
        assertThat(viewModel.state.value.guestNames).containsExactly("Emma's iPhone")
    }

    @Test
    fun `a device that joined as a guest does not host`() = placeholderTest { viewModel ->
        viewModel.open(HomeFeature.HOW_FAR, hostName = "Kitchen MacBook")

        assertThat(viewModel.state.value.code).isEmpty()
        assertThat(pairingTransport.isSounding).isFalse()
    }

    @Test
    fun `a single device feature does not host`() = placeholderTest { viewModel ->
        viewModel.open(HomeFeature.WAVE)

        assertThat(pairingTransport.isSounding).isFalse()
    }

    @Test
    fun `a blocked microphone shows the code but does not listen`() = placeholderTest { viewModel ->
        viewModel.onAction(FeaturePlaceholderAction.OnOpened(HomeFeature.HOW_FAR, hostName = null))
        viewModel.onAction(FeaturePlaceholderAction.OnScreenStarted)
        viewModel.onAction(FeaturePlaceholderAction.OnMicrophonePermissionChecked(PermissionState.PERMANENTLY_DENIED))

        assertThat(viewModel.state.value.code).hasLength(4)
        assertThat(pairingTransport.isSounding).isFalse()
    }

    @Test
    fun `a sound failure while hosting is shown`() = placeholderTest { viewModel ->
        pairingTransport.error = AudioError.MICROPHONE_UNAVAILABLE

        viewModel.events.test {
            viewModel.open(HomeFeature.HOW_FAR)

            assertThat(awaitItem()).isInstanceOf(FeaturePlaceholderEvent.Error::class)
        }
    }

    @Test
    fun `leaving the screen stops listening`() = placeholderTest { viewModel ->
        viewModel.open(HomeFeature.HOW_FAR)

        viewModel.onAction(FeaturePlaceholderAction.OnScreenStopped)

        assertThat(pairingTransport.isSounding).isFalse()
    }

    private fun placeholderTest(body: suspend TestScope.(FeaturePlaceholderViewModel) -> Unit): TestResult = runTest {
        val viewModel = FeaturePlaceholderViewModel(
            pairingTransport = pairingTransport,
            appPreferences = FakeAppPreferences(),
            deviceNameProvider = FakeDeviceNameProvider()
        )
        collectInBackground(viewModel.state)
        try {
            body(viewModel)
        } finally {
            viewModel.onAction(FeaturePlaceholderAction.OnScreenStopped)
        }
    }

    private fun FeaturePlaceholderViewModel.open(feature: HomeFeature, hostName: String? = null) {
        onAction(FeaturePlaceholderAction.OnOpened(feature, hostName))
        onAction(FeaturePlaceholderAction.OnScreenStarted)
        onAction(FeaturePlaceholderAction.OnMicrophonePermissionChecked(PermissionState.GRANTED))
    }
}
