package com.eeseka.nimbat.lab.presentation.hearing_test.mappers

import androidx.compose.runtime.Composable
import com.eeseka.nimbat.core.domain.lab.model.HearingResult
import com.eeseka.nimbat.lab.presentation.hearing_test.model.HearingResultUi
import com.eeseka.nimbat.lab.presentation.util.formatPitch
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.result_low_message
import nimbat.feature.lab.generated.resources.result_none_message
import nimbat.feature.lab.generated.resources.result_none_title
import nimbat.feature.lab.generated.resources.result_typical_message
import nimbat.feature.lab.generated.resources.result_young_message
import nimbat.feature.lab.generated.resources.you_hear_up_to
import org.jetbrains.compose.resources.stringResource

private const val YOUNG_EARS_HZ = 18_000.0
private const val TYPICAL_EARS_HZ = 15_000.0

fun HearingResult.toHearingResultUi(): HearingResultUi = HearingResultUi(
    highestHeardHz = highestHeardHz,
    testedAtMillis = testedAtMillis
)

fun HearingResultUi.toHearingResult(): HearingResult = HearingResult(
    highestHeardHz = highestHeardHz,
    testedAtMillis = testedAtMillis
)

@Composable
fun HearingResultUi.getTitle(): String = when (val highest = highestHeardHz) {
    null -> stringResource(Res.string.result_none_title)
    else -> stringResource(Res.string.you_hear_up_to, formatPitch(highest))
}

@Composable
fun HearingResultUi.getMessage(): String {
    val highest = highestHeardHz
    return stringResource(
        when {
            highest == null -> Res.string.result_none_message
            highest >= YOUNG_EARS_HZ -> Res.string.result_young_message
            highest >= TYPICAL_EARS_HZ -> Res.string.result_typical_message
            else -> Res.string.result_low_message
        }
    )
}
