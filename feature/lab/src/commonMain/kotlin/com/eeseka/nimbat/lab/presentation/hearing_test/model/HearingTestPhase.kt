package com.eeseka.nimbat.lab.presentation.hearing_test.model

enum class HearingTestPhase {
    IDLE,
    PLAYING,
    ANSWERING,
    FINISHED;

    val isRunning: Boolean
        get() = this != IDLE
}
