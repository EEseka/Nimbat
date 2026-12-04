package com.eeseka.nimbat.lab.presentation.spectrogram

import com.eeseka.nimbat.core.presentation.util.UiText

sealed interface SpectrogramEvent {
    data class Error(val message: UiText) : SpectrogramEvent
    data object OpenMicrophoneSettings : SpectrogramEvent
}
