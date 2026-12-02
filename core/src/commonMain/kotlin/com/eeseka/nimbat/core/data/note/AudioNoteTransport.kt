package com.eeseka.nimbat.core.data.note

import com.eeseka.nimbat.core.data.audio.util.restartWhenStalled
import com.eeseka.nimbat.core.domain.audio.AudioEngine
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.note.NoteTransport
import com.eeseka.nimbat.core.domain.note.model.NoteUpdate
import com.eeseka.nimbat.core.domain.util.onFailure
import com.eeseka.nimbat.sound.MessageListener
import com.eeseka.nimbat.sound.NoteMessage
import com.eeseka.nimbat.sound.Reception
import com.eeseka.nimbat.sound.SAMPLE_RATE
import com.eeseka.nimbat.sound.noteMessageOf
import com.eeseka.nimbat.sound.toBytes
import com.eeseka.nimbat.sound.transmit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class AudioNoteTransport(
    private val audioEngine: AudioEngine,
    private val soundDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val random: Random = Random
) : NoteTransport {

    private companion object {
        const val ATTEMPTS = 3
        const val IDS = 0x10000

        val ANSWER_START_WAIT = 4.seconds

        val MAX_RETRY_JITTER = 1.seconds

        val ECHO_FADE = 1.seconds // Its own echo is still being heard for a moment after it stops playing.

        val GOT_IT_AIRTIME = (transmit(NoteMessage.GotIt(id = 0).toBytes()).size * 1_000L / SAMPLE_RATE).milliseconds
    }

    override fun connect(outgoing: Flow<String>): Flow<NoteUpdate> = channelFlow {
        val speech = Channel<Speech>(Channel.UNLIMITED)
        val gotIts = Channel<Int>(Channel.UNLIMITED)
        val isSpeaking = MutableStateFlow(false)
        val isHearingMessage = MutableStateFlow(false)
        val sentIds = mutableSetOf<Int>()
        val receivedIds = mutableSetOf<Int>()
        val unansweredIds = mutableMapOf<String, Int>()

        launch {
            for (words in speech) {
                isSpeaking.value = true
                audioEngine.play(words.sound).onFailure { throw AudioErrorException(it) }
                delay(ECHO_FADE)
                isSpeaking.value = false
                words.isSpoken.complete(Unit)
            }
        }

        launch {
            var isIncoming = false
            hearing().collect { hearing ->
                isHearingMessage.value = hearing.isHearingMessage
                val isOtherSpeaking = hearing.isReceivingMessage && !isSpeaking.value
                if (isOtherSpeaking != isIncoming) {
                    isIncoming = isOtherSpeaking
                    send(if (isIncoming) NoteUpdate.IncomingStarted else NoteUpdate.IncomingEnded)
                }
                hearing.messages.forEach { message ->
                    when (message) {
                        is NoteMessage.Note -> if (message.id !in sentIds) {
                            if (receivedIds.add(message.id)) send(NoteUpdate.Received(message.text))
                            speech.send(Speech(transmit(NoteMessage.GotIt(message.id).toBytes())))
                        }
                        is NoteMessage.GotIt -> gotIts.send(message.id)
                    }
                }
            }
        }

        outgoing.collect { text ->
            val id = unansweredIds[text] ?: generateSequence { random.nextInt(IDS) }.first { it !in sentIds }
            sentIds += id
            val sound = transmit(NoteMessage.Note(id, text).toBytes())
            val isDelivered = (1..ATTEMPTS).any { attempt ->
                if (attempt > 1) delay(random.nextLong(MAX_RETRY_JITTER.inWholeMilliseconds).milliseconds)
                send(NoteUpdate.Sending(attempt))
                speech.speak(sound)
                awaitGotIt(id, gotIts, isHearingMessage)
            }
            if (isDelivered) unansweredIds -= text else unansweredIds[text] = id
            send(if (isDelivered) NoteUpdate.Delivered else NoteUpdate.NoAnswer)
        }
    }

    private suspend fun awaitGotIt(
        id: Int,
        gotIts: ReceiveChannel<Int>,
        isHearingMessage: StateFlow<Boolean>
    ): Boolean {
        suspend fun receiveGotIt() {
            while (gotIts.receive() != id) continue
        }
        if (withTimeoutOrNull(ANSWER_START_WAIT) { receiveGotIt() } != null) return true
        return isHearingMessage.value && withTimeoutOrNull(GOT_IT_AIRTIME) { receiveGotIt() } != null
    }

    private suspend fun SendChannel<Speech>.speak(sound: FloatArray) {
        val words = Speech(sound)
        send(words)
        words.isSpoken.await()
    }

    private fun hearing(): Flow<Hearing> = flow {
        val listener = MessageListener()
        emitAll(
            audioEngine.microphone()
                .map { block ->
                    val messages = listener.hear(block)
                        .filterIsInstance<Reception.Message>()
                        .mapNotNull { noteMessageOf(it.bytes) }
                    Hearing(
                        messages = messages,
                        isHearingMessage = listener.isHearingMessage,
                        isReceivingMessage = listener.isReceivingMessage
                    )
                }
                .flowOn(soundDispatcher)
        )
    }.restartWhenStalled()

    private class Speech(val sound: FloatArray) {
        val isSpoken = CompletableDeferred<Unit>()
    }

    private data class Hearing(
        val messages: List<NoteMessage>,
        val isHearingMessage: Boolean,
        val isReceivingMessage: Boolean
    )
}
