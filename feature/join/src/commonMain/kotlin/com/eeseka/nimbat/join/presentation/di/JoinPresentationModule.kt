package com.eeseka.nimbat.join.presentation.di

import com.eeseka.nimbat.join.presentation.JoinViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val joinPresentationModule = module {
    viewModelOf(::JoinViewModel)
}
