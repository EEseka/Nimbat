package com.eeseka.nimbat.find_it.presentation.mappers

import androidx.compose.runtime.Composable
import com.eeseka.nimbat.find_it.presentation.model.HeatBand
import nimbat.feature.find_it.generated.resources.Res
import nimbat.feature.find_it.generated.resources.cold
import nimbat.feature.find_it.generated.resources.cool
import nimbat.feature.find_it.generated.resources.hot
import nimbat.feature.find_it.generated.resources.very_hot
import nimbat.feature.find_it.generated.resources.warm
import org.jetbrains.compose.resources.stringResource

@Composable
fun HeatBand.getTitle(): String = stringResource(
    when (this) {
        HeatBand.COLD -> Res.string.cold
        HeatBand.COOL -> Res.string.cool
        HeatBand.WARM -> Res.string.warm
        HeatBand.HOT -> Res.string.hot
        HeatBand.VERY_HOT -> Res.string.very_hot
    }
)
