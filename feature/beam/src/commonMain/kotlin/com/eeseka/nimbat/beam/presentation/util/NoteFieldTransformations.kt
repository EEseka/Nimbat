package com.eeseka.nimbat.beam.presentation.util

import androidx.compose.foundation.text.input.InputTransformation
import com.eeseka.nimbat.core.domain.note.NoteConstants
import com.eeseka.nimbat.sound.cutToBytes

val noteInput = InputTransformation {
    val text = asCharSequence().toString()
    val fitting = text.cutToBytes(NoteConstants.MAX_BYTES)
    if (fitting != text) replace(0, length, fitting)
}
