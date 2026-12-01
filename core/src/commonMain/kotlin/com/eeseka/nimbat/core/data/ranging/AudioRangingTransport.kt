package com.eeseka.nimbat.core.data.ranging

import com.eeseka.nimbat.core.data.audio.util.restartWhenStalled
import com.eeseka.nimbat.core.domain.audio.AudioEngine
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.ranging.RangingTransport
import com.eeseka.nimbat.core.domain.ranging.model.RangingUpdate
import com.eeseka.nimbat.core.domain.settings.AppPreferences
import com.eeseka.nimbat.core.domain.util.onFailure
import com.eeseka.nimbat.sound.PingNews
import com.eeseka.nimbat.sound.RangingListener
import com.eeseka.nimbat.sound.RangingSound
import com.eeseka.nimbat.sound.ReplyNews
import com.eeseka.nimbat.sound.Role
import com.eeseka.nimbat.sound.beepBeepMeters
import com.eeseka.nimbat.sound.pingSamples
import com.eeseka.nimbat.sound.replierGap
import com.eeseka.nimbat.sound.replySamples
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

class AudioRangingTransport(
    private val audioEngine: AudioEngine,
    private val appPreferences: AppPreferences,
    private val soundDispatcher: CoroutineDispatcher = Dispatchers.Default
) : RangingTransport {

    private companion object {
        /** From the end of a ping until the reply's tail is read. */
        val REPLY_WAIT = 3.seconds

        /** Lets the guest's echoes die down before the next ping. */
        val REST = 0.25.seconds

        /** Outside these, a round heard a stray chirp or a late reply. */
        const val MIN_METERS = -1.0
        const val MAX_METERS = 20.0

        /** So a late reply can't land on top of the next ping. */
        val MISSED_PAUSE = 1.seconds

        /** Longer than a round with no reply, so this long without a ping means one went missing. */
        val PING_WAIT = 5.seconds

        val OWN_REPLY_WAIT = 1.5.seconds

        /** So a guest that missed the distance catches up. */
        const val PINGS_WITHOUT_NEWS = 4
    }

    override fun lead(): Flow<RangingUpdate> = channelFlow {
        val sounds = listen(Role.Starter)
        val filter = DistanceFilter()
        var lastStarterGap: Double? = null
        var sentMeters: Double? = null
        var pingsWithoutNews = 0
        while (true) {
            // Sounds left over from the last round would pair with this ping
            while (sounds.tryReceive().isSuccess) continue
            val news = filter.meters?.toWholeCentimeters()
                ?.takeIf { it != sentMeters || pingsWithoutNews >= PINGS_WITHOUT_NEWS }
            if (news == null) pingsWithoutNews++ else pingsWithoutNews = 0
            sentMeters = news ?: sentMeters
            send(RangingUpdate.Pinged)
            audioEngine.play(pingSamples(news?.let(::PingNews))).onFailure { throw AudioErrorException(it) }
            val round = withTimeoutOrNull(REPLY_WAIT) {
                val ping = sounds.receiveFirst<RangingSound.Ping>()
                val reply = sounds.receiveFirst<RangingSound.Reply>()
                Round(starterGap = reply.at - ping.at, previousReplierDigits = reply.news?.lastDigits)
            }
            val meters = metersOf(lastStarterGap, round?.previousReplierDigits)
            lastStarterGap = round?.starterGap
            if (round == null) send(RangingUpdate.Missed)
            if (meters != null) {
                val readings = filter.add(meters)
                filter.meters?.let { send(RangingUpdate.Reading(it.toWholeCentimeters(), readings)) }
            }
            delay(if (round == null) MISSED_PAUSE else REST)
        }
    }

    override fun follow(): Flow<RangingUpdate> = channelFlow {
        val sounds = listen(Role.Replier)
        var lastGap: Double? = null
        while (true) {
            val ping = withTimeoutOrNull(PING_WAIT) { sounds.receiveFirst<RangingSound.Ping>() }
            if (ping == null) {
                lastGap = null
                send(RangingUpdate.Missed)
                continue
            }
            send(RangingUpdate.Pinged)
            ping.news?.let { send(RangingUpdate.Reading(it.meters, listOf(it.meters))) }
            audioEngine.play(replySamples(ReplyNews.ofGap(lastGap))).onFailure { throw AudioErrorException(it) }
            val reply = withTimeoutOrNull(OWN_REPLY_WAIT) { sounds.receiveFirst<RangingSound.Reply>() }
            lastGap = reply?.let { it.at - ping.at }
        }
    }

    /** Both gaps must come from the same round. */
    private suspend fun metersOf(starterGap: Double?, replierDigits: Int?): Double? {
        if (starterGap == null || replierDigits == null) return null
        val replierGap = replierGap(starterGap, replierDigits)
        return beepBeepMeters(starterGap, replierGap, appPreferences.roomTemperatureCelsius.first())
            .takeIf { it in MIN_METERS..MAX_METERS }
    }

    /** Starts hearing in the background and returns once the mic is live. */
    private suspend fun ProducerScope<RangingUpdate>.listen(role: Role): ReceiveChannel<RangingSound> {
        val sounds = Channel<RangingSound>(Channel.UNLIMITED)
        val isMicrophoneLive = CompletableDeferred<Unit>()
        launch {
            hearing(role).collect { heard ->
                isMicrophoneLive.complete(Unit)
                heard.forEach { sounds.send(it) }
            }
        }
        isMicrophoneLive.await()
        return sounds
    }

    private fun hearing(role: Role): Flow<List<RangingSound>> = flow {
        val listener = RangingListener(role)
        emitAll(audioEngine.microphone().map { listener.hear(it) }.flowOn(soundDispatcher))
    }.restartWhenStalled()

    private suspend inline fun <reified T : RangingSound> ReceiveChannel<RangingSound>.receiveFirst(): T {
        while (true) {
            val sound = receive()
            if (sound is T) return sound
        }
    }

    /** Both devices show this rounding, so their screens can't differ by a step. */
    private fun Double.toWholeCentimeters(): Double = (this * 100).roundToInt() / 100.0

    /** A reply carries the guest's gap from the round before; this round's is known only later. */
    private data class Round(val starterGap: Double, val previousReplierDigits: Int?)
}
