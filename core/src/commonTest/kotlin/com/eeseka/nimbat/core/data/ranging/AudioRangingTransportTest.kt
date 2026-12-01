package com.eeseka.nimbat.core.data.ranging

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.doesNotContain
import assertk.assertions.isEqualTo
import assertk.assertions.prop
import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.ranging.model.RangingUpdate
import com.eeseka.nimbat.testing.data.FakeAppPreferences
import com.eeseka.nimbat.testing.data.FakeAudioEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFailsWith

class AudioRangingTransportTest {

    private val host = FakeAudioEngine()
    private val guest = FakeAudioEngine()
    private val hostPreferences = FakeAppPreferences()
    private val guestPreferences = FakeAppPreferences()

    @Test
    fun `the host measures from the second round and the guest shows what the host shows`() = runTest {
        acrossTheTable()
        val guestUpdates = startFollowing()

        val hostUpdates = transport(host, hostPreferences).lead().take(5).toList()

        assertThat(hostUpdates).containsExactly(
            RangingUpdate.Pinged,
            RangingUpdate.Pinged,
            RangingUpdate.Reading(meters = 0.0, readings = listOf(0.0)),
            RangingUpdate.Pinged,
            RangingUpdate.Reading(meters = 0.0, readings = listOf(0.0))
        )
        assertThat(guestUpdates).containsExactly(
            RangingUpdate.Pinged,
            RangingUpdate.Pinged,
            RangingUpdate.Pinged,
            RangingUpdate.Reading(meters = 0.0, readings = listOf(0.0))
        )
    }

    @Test
    fun `a ping lost while moving costs the host one miss and the guest none`() = runTest {
        acrossTheTable()
        val guestUpdates = startFollowing()
        var hasLostPing = false

        val hostUpdates = transport(host, hostPreferences).lead()
            .onEach { update ->
                if (update is RangingUpdate.Reading && !hasLostPing) {
                    hasLostPing = true
                    host.nearbyDevices = emptyList()
                }
                if (update == RangingUpdate.Missed) host.nearbyDevices = listOf(guest)
            }
            .take(8)
            .toList()

        assertThat(hostUpdates).containsExactly(
            RangingUpdate.Pinged,
            RangingUpdate.Pinged,
            RangingUpdate.Reading(meters = 0.0, readings = listOf(0.0)),
            RangingUpdate.Pinged,
            RangingUpdate.Missed,
            RangingUpdate.Pinged,
            RangingUpdate.Pinged,
            RangingUpdate.Reading(meters = 0.0, readings = listOf(0.0))
        )
        assertThat(guestUpdates).doesNotContain(RangingUpdate.Missed)
    }

    @Test
    fun `an unchanged distance is sent again after four pings without it`() = runTest {
        acrossTheTable()
        val guestUpdates = startFollowing()

        transport(host, hostPreferences).lead().take(15).toList()

        val pingsBeforeEachReading = guestUpdates.withIndex()
            .filter { it.value is RangingUpdate.Reading }
            .map { (index, _) -> guestUpdates.take(index).count { it == RangingUpdate.Pinged } }
        assertThat(pingsBeforeEachReading).containsExactly(3, 8)
    }

    @Test
    fun `with nobody answering the host misses each round`() = runTest {
        val updates = transport(host, hostPreferences).lead().take(4).toList()

        assertThat(updates).containsExactly(
            RangingUpdate.Pinged,
            RangingUpdate.Missed,
            RangingUpdate.Pinged,
            RangingUpdate.Missed
        )
    }

    @Test
    fun `a guest that hears no ping misses it`() = runTest {
        val update = transport(guest, guestPreferences).follow().first()

        assertThat(update).isEqualTo(RangingUpdate.Missed)
    }

    @Test
    fun `a microphone that fails stops the rounds`() = runTest {
        host.microphoneError = AudioError.MICROPHONE_UNAVAILABLE

        val failure = assertFailsWith<AudioErrorException> { transport(host, hostPreferences).lead().first() }

        assertThat(failure).prop(AudioErrorException::error).isEqualTo(AudioError.MICROPHONE_UNAVAILABLE)
    }

    @Test
    fun `a speaker that fails stops the rounds`() = runTest {
        host.playError = AudioError.SPEAKER_UNAVAILABLE

        val failure = assertFailsWith<AudioErrorException> {
            transport(host, hostPreferences).lead().take(2).toList()
        }

        assertThat(failure).prop(AudioErrorException::error).isEqualTo(AudioError.SPEAKER_UNAVAILABLE)
    }

    private fun acrossTheTable() {
        host.nearbyDevices = listOf(guest)
        guest.nearbyDevices = listOf(host)
    }

    /** Answers the host for the rest of the test, collecting what the guest shows. */
    private fun TestScope.startFollowing(): List<RangingUpdate> {
        val updates = mutableListOf<RangingUpdate>()
        backgroundScope.launch {
            transport(guest, guestPreferences).follow().collect { updates += it }
        }
        return updates
    }

    private fun TestScope.transport(audioEngine: FakeAudioEngine, preferences: FakeAppPreferences) =
        AudioRangingTransport(
            audioEngine = audioEngine,
            appPreferences = preferences,
            soundDispatcher = StandardTestDispatcher(testScheduler)
        )
}
