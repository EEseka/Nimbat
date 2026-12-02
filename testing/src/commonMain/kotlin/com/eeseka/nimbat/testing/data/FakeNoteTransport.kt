package com.eeseka.nimbat.testing.data

import com.eeseka.nimbat.core.domain.audio.AudioError
import com.eeseka.nimbat.core.domain.audio.AudioErrorException
import com.eeseka.nimbat.core.domain.note.NoteTransport
import com.eeseka.nimbat.core.domain.note.model.NoteUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

class FakeNoteTransport : NoteTransport {
    val updates = MutableSharedFlow<NoteUpdate>() // Handed to whoever is connected
    var error: AudioError? = null
    var isConnected = false
        private set
    var sentTexts: List<String> = emptyList()
        private set

    override fun connect(outgoing: Flow<String>): Flow<NoteUpdate> = channelFlow {
        error?.let { throw AudioErrorException(it) }
        isConnected = true
        try {
            launch { outgoing.collect { sentTexts = sentTexts + it } }
            updates.collect { send(it) }
        } finally {
            isConnected = false
        }
    }
}
