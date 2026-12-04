package com.eeseka.nimbat.wave.presentation.mappers

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.Hand
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Radar
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.Wind
import com.eeseka.nimbat.wave.presentation.model.WaveSlide
import nimbat.feature.wave.generated.resources.Res
import nimbat.feature.wave.generated.resources.slide_beam_body
import nimbat.feature.wave.generated.resources.slide_beam_title
import nimbat.feature.wave.generated.resources.slide_breathe_body
import nimbat.feature.wave.generated.resources.slide_breathe_title
import nimbat.feature.wave.generated.resources.slide_find_it_body
import nimbat.feature.wave.generated.resources.slide_find_it_title
import nimbat.feature.wave.generated.resources.slide_guard_body
import nimbat.feature.wave.generated.resources.slide_guard_title
import nimbat.feature.wave.generated.resources.slide_hello_body
import nimbat.feature.wave.generated.resources.slide_hello_title
import nimbat.feature.wave.generated.resources.slide_how_far_body
import nimbat.feature.wave.generated.resources.slide_how_far_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun WaveSlide.getTitle(): String = stringResource(
    when (this) {
        WaveSlide.HELLO -> Res.string.slide_hello_title
        WaveSlide.GUARD -> Res.string.slide_guard_title
        WaveSlide.BREATHE -> Res.string.slide_breathe_title
        WaveSlide.HOW_FAR -> Res.string.slide_how_far_title
        WaveSlide.FIND_IT -> Res.string.slide_find_it_title
        WaveSlide.BEAM -> Res.string.slide_beam_title
    }
)

@Composable
fun WaveSlide.getBody(): String = stringResource(
    when (this) {
        WaveSlide.HELLO -> Res.string.slide_hello_body
        WaveSlide.GUARD -> Res.string.slide_guard_body
        WaveSlide.BREATHE -> Res.string.slide_breathe_body
        WaveSlide.HOW_FAR -> Res.string.slide_how_far_body
        WaveSlide.FIND_IT -> Res.string.slide_find_it_body
        WaveSlide.BEAM -> Res.string.slide_beam_body
    }
)

fun WaveSlide.getIcon(): ImageVector = when (this) {
    WaveSlide.HELLO -> Lucide.Hand
    WaveSlide.GUARD -> Lucide.ShieldCheck
    WaveSlide.BREATHE -> Lucide.Wind
    WaveSlide.HOW_FAR -> Lucide.ArrowLeftRight
    WaveSlide.FIND_IT -> Lucide.Radar
    WaveSlide.BEAM -> Lucide.Send
}
