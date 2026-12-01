package com.eeseka.nimbat.how_far.presentation.di

import com.eeseka.nimbat.how_far.presentation.HowFarViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val howFarPresentationModule = module {
    viewModelOf(::HowFarViewModel)
}
