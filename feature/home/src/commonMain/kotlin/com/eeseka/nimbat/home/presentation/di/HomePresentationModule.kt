package com.eeseka.nimbat.home.presentation.di

import com.eeseka.nimbat.home.presentation.HomeViewModel
import com.eeseka.nimbat.home.presentation.placeholder.FeaturePlaceholderViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val homePresentationModule = module {
    viewModelOf(::HomeViewModel)
    viewModelOf(::FeaturePlaceholderViewModel)
}
