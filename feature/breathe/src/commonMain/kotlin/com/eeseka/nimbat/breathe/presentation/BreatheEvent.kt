package com.eeseka.nimbat.breathe.presentation

import com.eeseka.nimbat.core.presentation.util.UiText

sealed interface BreatheEvent {
    data object RhythmFound : BreatheEvent
    data object MeasureSaved : BreatheEvent
    data object MeasureTooShort : BreatheEvent
    data class Error(val message: UiText) : BreatheEvent
    data object OpenMicrophoneSettings : BreatheEvent
}
