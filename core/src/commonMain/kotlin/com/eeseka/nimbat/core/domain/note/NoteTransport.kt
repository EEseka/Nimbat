package com.eeseka.nimbat.core.domain.note

import com.eeseka.nimbat.core.domain.note.model.NoteUpdate
import kotlinx.coroutines.flow.Flow

interface NoteTransport {
    fun connect(outgoing: Flow<String>): Flow<NoteUpdate>
}
