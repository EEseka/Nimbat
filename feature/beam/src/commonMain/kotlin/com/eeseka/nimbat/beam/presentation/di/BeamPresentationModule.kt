package com.eeseka.nimbat.beam.presentation.di

import com.eeseka.nimbat.beam.presentation.BeamViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val beamPresentationModule = module {
    viewModelOf(::BeamViewModel)
}
