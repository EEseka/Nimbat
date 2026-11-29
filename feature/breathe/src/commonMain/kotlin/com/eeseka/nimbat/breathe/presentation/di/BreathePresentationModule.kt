package com.eeseka.nimbat.breathe.presentation.di

import com.eeseka.nimbat.breathe.presentation.BreatheViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val breathePresentationModule = module {
    viewModelOf(::BreatheViewModel)
}
