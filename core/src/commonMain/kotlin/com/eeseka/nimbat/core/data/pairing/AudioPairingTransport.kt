package com.eeseka.nimbat.core.data.pairing

import com.eeseka.nimbat.core.data.audio.util.restartWhenStalled
import com.eeseka.nimbat.core.domain.audio.AudioEngine
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.pairing.PairingTransport
import com.eeseka.nimbat.core.domain.pairing.model.JoinProgress
import com.eeseka.nimbat.core.domain.pairing.model.PartnerFeature
import com.eeseka.nimbat.core.domain.util.onFailure
import com.eeseka.nimbat.sound.MAX_NAME_BYTES
import com.eeseka.nimbat.sound.MAX_PAIRING_CODE
import com.eeseka.nimbat.sound.MessageListener
import com.eeseka.nimbat.sound.PairingHost
import com.eeseka.nimbat.sound.PairingMessage
import com.eeseka.nimbat.sound.Reception
import com.eeseka.nimbat.sound.SAMPLE_RATE
import com.eeseka.nimbat.sound.isAnswerTo
import com.eeseka.nimbat.sound.pairingMessageOf
import com.eeseka.nimbat.sound.toBytes
import com.eeseka.nimbat.sound.transmit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class AudioPairingTransport(
    private val audioEngine: AudioEngine,
    private val soundDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val random: Random = Random
) : PairingTransport {

    private companion object {
        const val ATTEMPTS = 3
        const val NONCES = 0x10000

        val ANSWER_START_WAIT = 4.seconds

        val MAX_RETRY_JITTER = 1.seconds

        val LONGEST_ANSWER = airtimeOf(
            PairingMessage.Welcome(MAX_PAIRING_CODE, nonce = 0, feature = 0, name = "x".repeat(MAX_NAME_BYTES))
        )

        fun airtimeOf(message: PairingMessage): Duration =
            (transmit(message.toBytes()).size * 1_000L / SAMPLE_RATE).milliseconds
    }

    override fun join(code: Int, name: String): Flow<JoinProgress> = channelFlow {
        val join = PairingMessage.Join(code, random.nextInt(NONCES), name)
        val answers = Channel<PairingMessage>(Channel.UNLIMITED)
        val isHearingMessage = MutableStateFlow(false)
        val isMicrophoneLive = CompletableDeferred<Unit>()

        val ear = launch {
            hearing().collect { hearing ->
                isMicrophoneLive.complete(Unit)
                isHearingMessage.value = hearing.isHearingMessage
                hearing.messages.filter { it.isAnswerTo(join) }.forEach { answers.send(it) }
            }
        }
        isMicrophoneLive.await()

        val sound = transmit(join.toBytes())
        val outcome = (1..ATTEMPTS).firstNotNullOfOrNull { attempt ->
            if (attempt > 1) delay(random.nextLong(MAX_RETRY_JITTER.inWholeMilliseconds).milliseconds)
            send(JoinProgress.Sending(attempt))
            audioEngine.play(sound).onFailure { throw AudioErrorException(it) }
            send(JoinProgress.Listening(attempt))
            awaitAnswer(answers, isHearingMessage)?.toJoinOutcome()
        } ?: JoinProgress.NoAnswer
        send(outcome)
        ear.cancel()
    }

    override fun host(code: Int, feature: PartnerFeature, name: String): Flow<String> = channelFlow {
        val host = PairingHost(code, feature.wireId, name, feature.maxGuests)
        val replies = Channel<PairingMessage>(Channel.UNLIMITED)

        launch {
            for (reply in replies) {
                audioEngine.play(transmit(reply.toBytes())).onFailure { throw AudioErrorException(it) }
            }
        }
        hearing().collect { hearing ->
            hearing.messages.forEach { message ->
                val answer = host.answer(message) ?: return@forEach
                answer.newGuestName?.let { send(it) }
                replies.send(answer.reply)
            }
        }
    }

    /** Waits for an answer to start, then for all of it if one is coming in; null when nothing came through. */
    private suspend fun awaitAnswer(
        answers: ReceiveChannel<PairingMessage>,
        isHearingMessage: StateFlow<Boolean>
    ): PairingMessage? =
        withTimeoutOrNull(ANSWER_START_WAIT) { answers.receive() }
            ?: if (isHearingMessage.value) withTimeoutOrNull(LONGEST_ANSWER) { answers.receive() } else null

    private fun hearing(): Flow<Hearing> = flow {
        val listener = MessageListener()
        emitAll(
            audioEngine.microphone()
                .map { block ->
                    val messages = listener.hear(block)
                        .filterIsInstance<Reception.Message>()
                        .mapNotNull { pairingMessageOf(it.bytes) }
                    Hearing(messages = messages, isHearingMessage = listener.isHearingMessage)
                }
                .flowOn(soundDispatcher)
        )
    }.restartWhenStalled()

    private fun PairingMessage.toJoinOutcome(): JoinProgress? = when (this) {
        is PairingMessage.Welcome -> PartnerFeature.entries
            .firstOrNull { it.wireId == feature }
            ?.let { JoinProgress.Connected(hostName = name, feature = it) }
        is PairingMessage.Full -> JoinProgress.Full
        is PairingMessage.Join -> null
    }

    private data class Hearing(val messages: List<PairingMessage>, val isHearingMessage: Boolean)
}
