package com.eeseka.nimbat.lab.presentation.hearing_test

sealed interface HearingTestAction {
    data object OnScreenStopped : HearingTestAction

    data object OnStartClick : HearingTestAction
    data class OnSlotClick(val slot: Int) : HearingTestAction
    data object OnReplayClick : HearingTestAction
    data object OnHeardNothingClick : HearingTestAction
    data object OnStopClick : HearingTestAction
    data object OnDoneClick : HearingTestAction

    data object OnClearResultClick : HearingTestAction
    data object OnClearResultConfirmed : HearingTestAction
    data object OnClearResultDismissed : HearingTestAction
}
