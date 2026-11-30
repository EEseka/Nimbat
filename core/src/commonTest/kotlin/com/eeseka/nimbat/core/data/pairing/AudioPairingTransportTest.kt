package com.eeseka.nimbat.core.data.pairing

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.pairing.model.JoinProgress
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.testing.data.FakeAudioEngine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFailsWith

class AudioPairingTransportTest {

    private val guest = FakeAudioEngine()
    private val host = FakeAudioEngine()

    @Test
    fun `a guest with the host's code connects`() = runTest {
        acrossTheTable(guest, host)
        val guestNames = startHosting(code = 4821)

        val progress = transport(guest).join(code = 4821, name = "Emma's iPhone").toList()

        assertThat(progress).containsExactly(
            JoinProgress.Sending(attempt = 1),
            JoinProgress.Listening(attempt = 1),
            JoinProgress.Connected(hostName = "Kitchen MacBook", feature = PartnerFeature.HOW_FAR)
        )
        assertThat(guestNames).containsExactly("Emma's iPhone")
    }

    @Test
    fun `a wrong code gets no answer after three tries`() = runTest {
        acrossTheTable(guest, host)
        val guestNames = startHosting(code = 4821)

        val progress = transport(guest).join(code = 1234, name = "Emma's iPhone").toList()

        assertThat(progress).containsExactly(
            JoinProgress.Sending(attempt = 1),
            JoinProgress.Listening(attempt = 1),
            JoinProgress.Sending(attempt = 2),
            JoinProgress.Listening(attempt = 2),
            JoinProgress.Sending(attempt = 3),
            JoinProgress.Listening(attempt = 3),
            JoinProgress.NoAnswer
        )
        assertThat(guestNames).isEmpty()
    }

    @Test
    fun `a code the host misses is sent again`() = runTest {
        host.nearbyDevices = listOf(guest)
        startHosting(code = 4821)

        val progress = transport(guest).join(code = 4821, name = "Emma's iPhone")
            .onEach { if (it == JoinProgress.Listening(attempt = 1)) guest.nearbyDevices = listOf(host) }
            .toList()

        assertThat(progress.last())
            .isEqualTo(JoinProgress.Connected(hostName = "Kitchen MacBook", feature = PartnerFeature.HOW_FAR))
        assertThat(progress).contains(JoinProgress.Sending(attempt = 2))
    }

    @Test
    fun `a guest who missed the welcome is welcomed again and counted once`() = runTest {
        guest.nearbyDevices = listOf(host)
        val guestNames = startHosting(code = 4821)

        val progress = transport(guest).join(code = 4821, name = "Emma's iPhone")
            .onEach { if (it == JoinProgress.Listening(attempt = 1)) host.nearbyDevices = listOf(guest) }
            .toList()

        assertThat(progress.last())
            .isEqualTo(JoinProgress.Connected(hostName = "Kitchen MacBook", feature = PartnerFeature.HOW_FAR))
        assertThat(guestNames).containsExactly("Emma's iPhone")
    }

    @Test
    fun `a host with all its guests tells the next one it is full`() = runTest {
        val secondGuest = FakeAudioEngine()
        acrossTheTable(guest, host)
        acrossTheTable(secondGuest, host)
        host.nearbyDevices = listOf(guest, secondGuest)
        startHosting(code = 4821)
        transport(guest).join(code = 4821, name = "Emma's iPhone").toList()

        val progress = transport(secondGuest, seed = 8).join(code = 4821, name = "Dad's Phone").toList()

        assertThat(progress.last()).isEqualTo(JoinProgress.Full)
    }

    @Test
    fun `a microphone that fails stops the join`() = runTest {
        guest.microphoneError = AudioError.MICROPHONE_UNAVAILABLE

        val failure = assertFailsWith<AudioErrorException> { transport(guest).join(4821, "Emma's iPhone").toList() }

        assertThat(failure.error).isEqualTo(AudioError.MICROPHONE_UNAVAILABLE)
    }

    @Test
    fun `a speaker that fails stops the join`() = runTest {
        guest.playError = AudioError.SPEAKER_UNAVAILABLE

        val failure = assertFailsWith<AudioErrorException> { transport(guest).join(4821, "Emma's iPhone").toList() }

        assertThat(failure.error).isEqualTo(AudioError.SPEAKER_UNAVAILABLE)
    }

    private fun acrossTheTable(guest: FakeAudioEngine, host: FakeAudioEngine) {
        guest.nearbyDevices = listOf(host)
        host.nearbyDevices = listOf(guest)
    }

    /** Hosts How Far as "Kitchen MacBook" for the rest of the test, collecting each guest's name. */
    private fun TestScope.startHosting(code: Int): List<String> {
        val guestNames = mutableListOf<String>()
        backgroundScope.launch {
            transport(host).host(code, PartnerFeature.HOW_FAR, name = "Kitchen MacBook").collect { guestNames += it }
        }
        return guestNames
    }

    /** Each guest needs its own [seed], or two would pick the same nonce. */
    private fun TestScope.transport(audioEngine: FakeAudioEngine, seed: Int = 7): AudioPairingTransport =
        AudioPairingTransport(
            audioEngine = audioEngine,
            soundDispatcher = StandardTestDispatcher(testScheduler),
            random = Random(seed)
        )
}
