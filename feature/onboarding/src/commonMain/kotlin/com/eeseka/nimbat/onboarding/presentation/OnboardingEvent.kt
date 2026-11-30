package com.eeseka.nimbat.onboarding.presentation

sealed interface OnboardingEvent {
    data object SkipToMicrophone : OnboardingEvent
    data object MicrophoneGranted : OnboardingEvent
    data object ResumeAtMicrophone : OnboardingEvent
    data class SoundCheckFinished(val isHeard: Boolean) : OnboardingEvent
    data class Success(val openJoin: Boolean) : OnboardingEvent
}
