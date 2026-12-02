package com.eeseka.nimbat.core.domain.note.model

sealed interface NoteUpdate {
    data object IncomingStarted : NoteUpdate
    data object IncomingEnded : NoteUpdate
    data class Received(val text: String) : NoteUpdate

    data class Sending(val attempt: Int) : NoteUpdate
    data object Delivered : NoteUpdate
    data object NoAnswer : NoteUpdate
}
