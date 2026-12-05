package com.eeseka.nimbat.howFar.presentation.di

import com.eeseka.nimbat.howFar.presentation.HowFarViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val howFarPresentationModule = module {
    viewModelOf(::HowFarViewModel)
}
