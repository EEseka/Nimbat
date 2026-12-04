package com.eeseka.nimbat.di

import com.eeseka.nimbat.beam.presentation.di.beamPresentationModule
import com.eeseka.nimbat.breathe.presentation.di.breathePresentationModule
import com.eeseka.nimbat.core.data.di.coreDataModule
import com.eeseka.nimbat.core.presentation.di.corePresentationModule
import com.eeseka.nimbat.find_it.presentation.di.findItPresentationModule
import com.eeseka.nimbat.guard.presentation.di.guardPresentationModule
import com.eeseka.nimbat.home.presentation.di.homePresentationModule
import com.eeseka.nimbat.how_far.presentation.di.howFarPresentationModule
import com.eeseka.nimbat.join.presentation.di.joinPresentationModule
import com.eeseka.nimbat.lab.presentation.di.labPresentationModule
import com.eeseka.nimbat.onboarding.presentation.di.onboardingPresentationModule
import com.eeseka.nimbat.settings.presentation.di.settingsPresentationModule
import com.eeseka.nimbat.wave.presentation.di.wavePresentationModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(
            appModule,
            coreDataModule,
            corePresentationModule,
            onboardingPresentationModule,
            homePresentationModule,
            wavePresentationModule,
            guardPresentationModule,
            breathePresentationModule,
            joinPresentationModule,
            howFarPresentationModule,
            findItPresentationModule,
            beamPresentationModule,
            labPresentationModule,
            settingsPresentationModule
        )
    }
}
