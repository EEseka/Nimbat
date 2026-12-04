package com.eeseka.nimbat.lab.presentation.hearing_test

import com.eeseka.nimbat.core.presentation.util.UiText

sealed interface HearingTestEvent {
    data object RoundPassed : HearingTestEvent
    data object TestFinished : HearingTestEvent
    data object WrongSlot : HearingTestEvent
    data class Error(val message: UiText) : HearingTestEvent
}
