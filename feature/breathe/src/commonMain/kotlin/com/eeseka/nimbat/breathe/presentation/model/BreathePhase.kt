package com.eeseka.nimbat.breathe.presentation.model

enum class BreathePhase {
    IDLE,
    CALIBRATING,
    MEASURING,
    FAILED;

    val isRunning: Boolean
        get() = this == CALIBRATING || this == MEASURING
}
