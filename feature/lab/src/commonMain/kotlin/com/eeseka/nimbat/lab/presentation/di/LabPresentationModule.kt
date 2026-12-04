package com.eeseka.nimbat.lab.presentation.di

import com.eeseka.nimbat.lab.presentation.hearing_test.HearingTestViewModel
import com.eeseka.nimbat.lab.presentation.spectrogram.SpectrogramViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val labPresentationModule = module {
    viewModelOf(::SpectrogramViewModel)
    viewModel { HearingTestViewModel(audioEngine = get(), hearingTestStorage = get()) }
}
