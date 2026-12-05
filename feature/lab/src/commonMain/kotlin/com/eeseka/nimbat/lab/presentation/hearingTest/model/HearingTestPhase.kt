package com.eeseka.nimbat.lab.presentation.hearingTest.model

enum class HearingTestPhase {
    IDLE,
    PLAYING,
    ANSWERING,
    FINISHED;

    val isRunning: Boolean
        get() = this != IDLE
}
