package com.eeseka.nimbat.find_it.presentation.di

import com.eeseka.nimbat.find_it.presentation.FindItViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val findItPresentationModule = module {
    viewModelOf(::FindItViewModel)
}
