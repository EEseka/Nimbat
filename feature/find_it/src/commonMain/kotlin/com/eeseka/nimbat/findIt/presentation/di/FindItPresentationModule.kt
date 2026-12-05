package com.eeseka.nimbat.findIt.presentation.di

import com.eeseka.nimbat.findIt.presentation.FindItViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val findItPresentationModule = module {
    viewModelOf(::FindItViewModel)
}
