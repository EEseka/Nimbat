package com.eeseka.nimbat.lab.presentation.hearing_test

import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingResultUi
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingTestPhase

data class HearingTestState(
    val phase: HearingTestPhase = HearingTestPhase.IDLE,
    val frequencyHz: Double = 0.0,
    val playingSlot: Int? = null,
    val result: HearingResultUi? = null,
    val lastResult: HearingResultUi? = null,
    val showClearResultDialog: Boolean = false
)
