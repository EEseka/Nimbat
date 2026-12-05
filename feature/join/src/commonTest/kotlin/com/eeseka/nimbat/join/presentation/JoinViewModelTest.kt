package com.eeseka.nimbat.join.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.pairing.model.JoinProgress
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.join.presentation.model.JoinStatus
import com.eeseka.nimbat.testing.collectInBackground
import com.eeseka.nimbat.testing.data.FakeAppPreferences
import com.eeseka.nimbat.testing.data.FakeDeviceNameProvider
import com.eeseka.nimbat.testing.data.FakePairingTransport
import com.eeseka.nimbat.testing.typeText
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
class JoinViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var pairingTransport: FakePairingTransport
    private lateinit var appPreferences: FakeAppPreferences

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        pairingTransport = FakePairingTransport()
        appPreferences = FakeAppPreferences()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `nothing is sent before the fourth digit`() = joinTest { viewModel ->
        viewModel.open()

        viewModel.typeCode("482")

        assertThat(pairingTransport.joinedCodes).isEmpty()
        assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.ENTERING_CODE)
    }

    @Test
    fun `the fourth digit sends the code with this device's name`() = joinTest { viewModel ->
        appPreferences.setDeviceName("Emma's iPhone")
        viewModel.open()

        viewModel.typeCode("0482")

        assertThat(pairingTransport.joinedCodes).containsExactly(482)
        assertThat(pairingTransport.lastJoinName).isEqualTo("Emma's iPhone")
        assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.SENDING)
    }

    @Test
    fun `a device never named sends the name it was born with`() = joinTest { viewModel ->
        viewModel.open()

        viewModel.typeCode("4821")

        assertThat(pairingTransport.lastJoinName).isEqualTo(FakeDeviceNameProvider().name)
    }

    @Test
    fun `nothing is sent without the microphone`() = joinTest { viewModel ->
        viewModel.onAction(JoinAction.OnSheetStarted)
        viewModel.onAction(JoinAction.OnMicrophonePermissionChecked(PermissionState.DENIED))

        viewModel.typeCode("4821")

        assertThat(pairingTransport.joinedCodes).isEmpty()
    }

    @Test
    fun `leaving the sheet stops the sound`() = joinTest { viewModel ->
        viewModel.open()
        viewModel.typeCode("4821")
        assertThat(pairingTransport.isSounding).isTrue()

        viewModel.onAction(JoinAction.OnSheetStopped)

        assertThat(pairingTransport.isSounding).isFalse()
    }

    @Test
    fun `a second try says it is sending again`() = joinTest { viewModel ->
        pairingTransport.joinProgress = listOf(
            JoinProgress.Sending(attempt = 1),
            JoinProgress.Listening(attempt = 1),
            JoinProgress.Sending(attempt = 2)
        )
        viewModel.open()

        viewModel.typeCode("4821")

        assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.SENDING)
        assertThat(viewModel.state.value.attempt).isEqualTo(2)
    }

    @Test
    fun `connecting buzzes then opens the host's feature`() = joinTest { viewModel ->
        pairingTransport.joinProgress = listOf(
            JoinProgress.Sending(attempt = 1),
            JoinProgress.Listening(attempt = 1),
            JoinProgress.Connected(hostName = "Kitchen MacBook", feature = PartnerFeature.HOW_FAR)
        )
        viewModel.open()

        viewModel.events.test {
            viewModel.typeCode("4821")

            assertThat(awaitItem()).isEqualTo(JoinEvent.Connected)
            assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.CONNECTED)
            assertThat(viewModel.state.value.hostName).isEqualTo("Kitchen MacBook")
            assertThat(awaitItem()).isEqualTo(JoinEvent.NavigateToFeature(PartnerFeature.HOW_FAR, "Kitchen MacBook"))
        }
    }

    @Test
    fun `leaving during the connected pause still opens the feature without sending again`() = joinTest { viewModel ->
        pairingTransport.joinProgress = listOf(
            JoinProgress.Sending(attempt = 1),
            JoinProgress.Connected(hostName = "Kitchen MacBook", feature = PartnerFeature.HOW_FAR)
        )
        viewModel.open()

        viewModel.events.test {
            viewModel.typeCode("4821")
            assertThat(awaitItem()).isEqualTo(JoinEvent.Connected)
            viewModel.onAction(JoinAction.OnSheetStopped)
            viewModel.onAction(JoinAction.OnSheetStarted)

            assertThat(awaitItem()).isEqualTo(JoinEvent.NavigateToFeature(PartnerFeature.HOW_FAR, "Kitchen MacBook"))
        }
        assertThat(pairingTransport.joinedCodes).containsExactly(4821)
    }

    @Test
    fun `after the feature opens the sheet starts fresh`() = joinTest { viewModel ->
        pairingTransport.joinProgress = listOf(
            JoinProgress.Sending(attempt = 1),
            JoinProgress.Connected(hostName = "Kitchen MacBook", feature = PartnerFeature.HOW_FAR)
        )
        viewModel.open()

        viewModel.events.test {
            viewModel.typeCode("4821")
            assertThat(awaitItem()).isEqualTo(JoinEvent.Connected)
            assertThat(awaitItem()).isEqualTo(JoinEvent.NavigateToFeature(PartnerFeature.HOW_FAR, "Kitchen MacBook"))
        }

        assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.ENTERING_CODE)
        assertThat(viewModel.state.value.codeState.text.toString()).isEqualTo("")
        assertThat(pairingTransport.joinedCodes).containsExactly(4821)
    }

    @Test
    fun `no answer says so and try again sends the code again`() = joinTest { viewModel ->
        pairingTransport.joinProgress = listOf(JoinProgress.Sending(attempt = 1), JoinProgress.NoAnswer)
        viewModel.open()

        viewModel.events.test {
            viewModel.typeCode("4821")
            assertThat(awaitItem()).isEqualTo(JoinEvent.NotConnected)
        }
        assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.NO_ANSWER)

        viewModel.onAction(JoinAction.OnTryAgainClick)

        assertThat(pairingTransport.joinedCodes).containsExactly(4821, 4821)
    }

    @Test
    fun `try again leaves the problem at once before the sound starts`() = joinTest { viewModel ->
        pairingTransport.joinProgress = listOf(JoinProgress.Sending(attempt = 1), JoinProgress.NoAnswer)
        viewModel.open()
        viewModel.events.test {
            viewModel.typeCode("4821")
            assertThat(awaitItem()).isEqualTo(JoinEvent.NotConnected)
        }
        pairingTransport.joinProgress = emptyList()

        viewModel.onAction(JoinAction.OnTryAgainClick)

        assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.SENDING)
    }

    @Test
    fun `a full host says so`() = joinTest { viewModel ->
        pairingTransport.joinProgress = listOf(JoinProgress.Sending(attempt = 1), JoinProgress.Full)
        viewModel.open()

        viewModel.events.test {
            viewModel.typeCode("4821")
            assertThat(awaitItem()).isEqualTo(JoinEvent.NotConnected)
        }
        assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.FULL)
    }

    @Test
    fun `a sound that fails stops and says so`() = joinTest { viewModel ->
        pairingTransport.error = AudioError.MICROPHONE_UNAVAILABLE
        viewModel.open()

        viewModel.events.test {
            viewModel.typeCode("4821")
            assertThat(awaitItem()).isEqualTo(JoinEvent.NotConnected)
        }
        assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.STOPPED)
    }

    @Test
    fun `fixing the code after no answer goes back to entering it`() = joinTest { viewModel ->
        pairingTransport.joinProgress = listOf(JoinProgress.Sending(attempt = 1), JoinProgress.NoAnswer)
        viewModel.open()
        viewModel.typeCode("4821")

        viewModel.typeCode("482")

        assertThat(viewModel.state.value.status).isEqualTo(JoinStatus.ENTERING_CODE)
    }

    @Test
    fun `an undecided microphone is asked for once by itself without showing as blocked`() = joinTest { viewModel ->
        viewModel.onAction(JoinAction.OnMicrophonePermissionChecked(PermissionState.NOT_DETERMINED))
        assertThat(viewModel.state.value.isRequestingMicrophone).isTrue()
        assertThat(viewModel.state.value.microphonePermission).isNull()

        viewModel.onAction(JoinAction.OnMicrophonePermissionResolved(PermissionState.DENIED))
        viewModel.onAction(JoinAction.OnMicrophonePermissionChecked(PermissionState.NOT_DETERMINED))
        assertThat(viewModel.state.value.isRequestingMicrophone).isFalse()
        assertThat(viewModel.state.value.microphonePermission).isEqualTo(PermissionState.NOT_DETERMINED)
    }

    @Test
    fun `a blocked microphone opens settings from the allow button`() = joinTest { viewModel ->
        viewModel.onAction(JoinAction.OnMicrophonePermissionChecked(PermissionState.PERMANENTLY_DENIED))

        viewModel.events.test {
            viewModel.onAction(JoinAction.OnAllowMicrophoneClick)

            assertThat(awaitItem()).isEqualTo(JoinEvent.OpenMicrophoneSettings)
        }
    }

    private fun joinTest(body: suspend TestScope.(JoinViewModel) -> Unit): TestResult = runTest {
        val viewModel = JoinViewModel(
            pairingTransport = pairingTransport,
            appPreferences = appPreferences,
            deviceNameProvider = FakeDeviceNameProvider()
        )
        collectInBackground(viewModel.state)
        try {
            body(viewModel)
        } finally {
            viewModel.onAction(JoinAction.OnSheetStopped)
        }
    }

    private fun JoinViewModel.open() {
        onAction(JoinAction.OnSheetStarted)
        onAction(JoinAction.OnMicrophonePermissionChecked(PermissionState.GRANTED))
    }

    private fun JoinViewModel.typeCode(code: String) {
        state.value.codeState.typeText(code)
    }
}
