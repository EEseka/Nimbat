package com.eeseka.nimbat.lab.presentation.mappers

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.AudioWaveform
import com.composables.icons.lucide.Ear
import com.composables.icons.lucide.Hand
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Radar
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.Wind
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.UiText
import com.eeseka.nimbat.lab.presentation.model.Lesson
import com.eeseka.nimbat.lab.presentation.model.LessonSection
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.lesson_breath
import nimbat.feature.lab.generated.resources.lesson_breath_1_body
import nimbat.feature.lab.generated.resources.lesson_breath_1_heading
import nimbat.feature.lab.generated.resources.lesson_breath_2_body
import nimbat.feature.lab.generated.resources.lesson_breath_2_heading
import nimbat.feature.lab.generated.resources.lesson_breath_3_body
import nimbat.feature.lab.generated.resources.lesson_breath_3_heading
import nimbat.feature.lab.generated.resources.lesson_breath_summary
import nimbat.feature.lab.generated.resources.lesson_data
import nimbat.feature.lab.generated.resources.lesson_data_1_body
import nimbat.feature.lab.generated.resources.lesson_data_1_heading
import nimbat.feature.lab.generated.resources.lesson_data_2_body
import nimbat.feature.lab.generated.resources.lesson_data_2_heading
import nimbat.feature.lab.generated.resources.lesson_data_3_body
import nimbat.feature.lab.generated.resources.lesson_data_3_heading
import nimbat.feature.lab.generated.resources.lesson_data_summary
import nimbat.feature.lab.generated.resources.lesson_echoes
import nimbat.feature.lab.generated.resources.lesson_echoes_1_body
import nimbat.feature.lab.generated.resources.lesson_echoes_1_heading
import nimbat.feature.lab.generated.resources.lesson_echoes_2_body
import nimbat.feature.lab.generated.resources.lesson_echoes_2_heading
import nimbat.feature.lab.generated.resources.lesson_echoes_3_body
import nimbat.feature.lab.generated.resources.lesson_echoes_3_heading
import nimbat.feature.lab.generated.resources.lesson_echoes_summary
import nimbat.feature.lab.generated.resources.lesson_following
import nimbat.feature.lab.generated.resources.lesson_following_1_body
import nimbat.feature.lab.generated.resources.lesson_following_1_heading
import nimbat.feature.lab.generated.resources.lesson_following_2_body
import nimbat.feature.lab.generated.resources.lesson_following_2_heading
import nimbat.feature.lab.generated.resources.lesson_following_3_body
import nimbat.feature.lab.generated.resources.lesson_following_3_heading
import nimbat.feature.lab.generated.resources.lesson_following_summary
import nimbat.feature.lab.generated.resources.lesson_seeing_sound
import nimbat.feature.lab.generated.resources.lesson_seeing_sound_1_body
import nimbat.feature.lab.generated.resources.lesson_seeing_sound_1_heading
import nimbat.feature.lab.generated.resources.lesson_seeing_sound_2_body
import nimbat.feature.lab.generated.resources.lesson_seeing_sound_2_heading
import nimbat.feature.lab.generated.resources.lesson_seeing_sound_3_body
import nimbat.feature.lab.generated.resources.lesson_seeing_sound_3_heading
import nimbat.feature.lab.generated.resources.lesson_seeing_sound_summary
import nimbat.feature.lab.generated.resources.lesson_timing
import nimbat.feature.lab.generated.resources.lesson_timing_1_body
import nimbat.feature.lab.generated.resources.lesson_timing_1_heading
import nimbat.feature.lab.generated.resources.lesson_timing_2_body
import nimbat.feature.lab.generated.resources.lesson_timing_2_heading
import nimbat.feature.lab.generated.resources.lesson_timing_3_body
import nimbat.feature.lab.generated.resources.lesson_timing_3_heading
import nimbat.feature.lab.generated.resources.lesson_timing_summary
import nimbat.feature.lab.generated.resources.lesson_too_high
import nimbat.feature.lab.generated.resources.lesson_too_high_1_body
import nimbat.feature.lab.generated.resources.lesson_too_high_1_heading
import nimbat.feature.lab.generated.resources.lesson_too_high_2_body
import nimbat.feature.lab.generated.resources.lesson_too_high_2_heading
import nimbat.feature.lab.generated.resources.lesson_too_high_3_body
import nimbat.feature.lab.generated.resources.lesson_too_high_3_heading
import nimbat.feature.lab.generated.resources.lesson_too_high_summary
import nimbat.feature.lab.generated.resources.lesson_watching
import nimbat.feature.lab.generated.resources.lesson_watching_1_body
import nimbat.feature.lab.generated.resources.lesson_watching_1_heading
import nimbat.feature.lab.generated.resources.lesson_watching_2_body
import nimbat.feature.lab.generated.resources.lesson_watching_2_heading
import nimbat.feature.lab.generated.resources.lesson_watching_3_body
import nimbat.feature.lab.generated.resources.lesson_watching_3_heading
import nimbat.feature.lab.generated.resources.lesson_watching_summary
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun Lesson.getTitle(): String = stringResource(
    when (this) {
        Lesson.TOO_HIGH_TO_HEAR -> Res.string.lesson_too_high
        Lesson.SEEING_SOUND -> Res.string.lesson_seeing_sound
        Lesson.ECHOES_CHANGE_PITCH -> Res.string.lesson_echoes
        Lesson.WATCHING_A_ROOM -> Res.string.lesson_watching
        Lesson.FEELING_A_BREATH -> Res.string.lesson_breath
        Lesson.TIMING_IS_DISTANCE -> Res.string.lesson_timing
        Lesson.FOLLOWING_A_SOUND -> Res.string.lesson_following
        Lesson.SENDING_DATA -> Res.string.lesson_data
    }
)

@Composable
fun Lesson.getSummary(): String = stringResource(
    when (this) {
        Lesson.TOO_HIGH_TO_HEAR -> Res.string.lesson_too_high_summary
        Lesson.SEEING_SOUND -> Res.string.lesson_seeing_sound_summary
        Lesson.ECHOES_CHANGE_PITCH -> Res.string.lesson_echoes_summary
        Lesson.WATCHING_A_ROOM -> Res.string.lesson_watching_summary
        Lesson.FEELING_A_BREATH -> Res.string.lesson_breath_summary
        Lesson.TIMING_IS_DISTANCE -> Res.string.lesson_timing_summary
        Lesson.FOLLOWING_A_SOUND -> Res.string.lesson_following_summary
        Lesson.SENDING_DATA -> Res.string.lesson_data_summary
    }
)

fun Lesson.getSections(): List<LessonSection> = when (this) {
    Lesson.TOO_HIGH_TO_HEAR -> listOf(
        section(Res.string.lesson_too_high_1_heading, Res.string.lesson_too_high_1_body),
        section(Res.string.lesson_too_high_2_heading, Res.string.lesson_too_high_2_body),
        section(Res.string.lesson_too_high_3_heading, Res.string.lesson_too_high_3_body)
    )
    Lesson.SEEING_SOUND -> listOf(
        section(Res.string.lesson_seeing_sound_1_heading, Res.string.lesson_seeing_sound_1_body),
        section(Res.string.lesson_seeing_sound_2_heading, Res.string.lesson_seeing_sound_2_body),
        section(Res.string.lesson_seeing_sound_3_heading, Res.string.lesson_seeing_sound_3_body)
    )
    Lesson.ECHOES_CHANGE_PITCH -> listOf(
        section(Res.string.lesson_echoes_1_heading, Res.string.lesson_echoes_1_body),
        section(Res.string.lesson_echoes_2_heading, Res.string.lesson_echoes_2_body),
        section(Res.string.lesson_echoes_3_heading, Res.string.lesson_echoes_3_body)
    )
    Lesson.WATCHING_A_ROOM -> listOf(
        section(Res.string.lesson_watching_1_heading, Res.string.lesson_watching_1_body),
        section(Res.string.lesson_watching_2_heading, Res.string.lesson_watching_2_body),
        section(Res.string.lesson_watching_3_heading, Res.string.lesson_watching_3_body)
    )
    Lesson.FEELING_A_BREATH -> listOf(
        section(Res.string.lesson_breath_1_heading, Res.string.lesson_breath_1_body),
        section(Res.string.lesson_breath_2_heading, Res.string.lesson_breath_2_body),
        section(Res.string.lesson_breath_3_heading, Res.string.lesson_breath_3_body)
    )
    Lesson.TIMING_IS_DISTANCE -> listOf(
        section(Res.string.lesson_timing_1_heading, Res.string.lesson_timing_1_body),
        section(Res.string.lesson_timing_2_heading, Res.string.lesson_timing_2_body),
        section(Res.string.lesson_timing_3_heading, Res.string.lesson_timing_3_body)
    )
    Lesson.FOLLOWING_A_SOUND -> listOf(
        section(Res.string.lesson_following_1_heading, Res.string.lesson_following_1_body),
        section(Res.string.lesson_following_2_heading, Res.string.lesson_following_2_body),
        section(Res.string.lesson_following_3_heading, Res.string.lesson_following_3_body)
    )
    Lesson.SENDING_DATA -> listOf(
        section(Res.string.lesson_data_1_heading, Res.string.lesson_data_1_body),
        section(Res.string.lesson_data_2_heading, Res.string.lesson_data_2_body),
        section(Res.string.lesson_data_3_heading, Res.string.lesson_data_3_body)
    )
}

private fun section(heading: StringResource, body: StringResource): LessonSection =
    LessonSection(heading = UiText.Resource(heading), body = UiText.Resource(body))

fun Lesson.getIcon(): ImageVector = when (this) {
    Lesson.TOO_HIGH_TO_HEAR -> Lucide.Ear
    Lesson.SEEING_SOUND -> Lucide.AudioWaveform
    Lesson.ECHOES_CHANGE_PITCH -> Lucide.Hand
    Lesson.WATCHING_A_ROOM -> Lucide.ShieldCheck
    Lesson.FEELING_A_BREATH -> Lucide.Wind
    Lesson.TIMING_IS_DISTANCE -> Lucide.ArrowLeftRight
    Lesson.FOLLOWING_A_SOUND -> Lucide.Radar
    Lesson.SENDING_DATA -> Lucide.Send
}

@Composable
fun Lesson.getAccentColor(): Color {
    val scheme = MaterialTheme.colorScheme

    return when (this) {
        Lesson.TOO_HIGH_TO_HEAR -> scheme.extended.yellowContainer
        Lesson.SEEING_SOUND -> scheme.primaryContainer
        Lesson.ECHOES_CHANGE_PITCH -> scheme.extended.skyContainer
        Lesson.WATCHING_A_ROOM -> scheme.extended.coralContainer
        Lesson.FEELING_A_BREATH -> scheme.extended.greenContainer
        Lesson.TIMING_IS_DISTANCE -> scheme.extended.tealContainer
        Lesson.FOLLOWING_A_SOUND -> scheme.extended.amberContainer
        Lesson.SENDING_DATA -> scheme.tertiaryContainer
    }
}

@Composable
fun Lesson.getOnAccentColor(): Color {
    val scheme = MaterialTheme.colorScheme

    return when (this) {
        Lesson.TOO_HIGH_TO_HEAR -> scheme.extended.onYellowContainer
        Lesson.SEEING_SOUND -> scheme.onPrimaryContainer
        Lesson.ECHOES_CHANGE_PITCH -> scheme.extended.onSkyContainer
        Lesson.WATCHING_A_ROOM -> scheme.extended.onCoralContainer
        Lesson.FEELING_A_BREATH -> scheme.extended.onGreenContainer
        Lesson.TIMING_IS_DISTANCE -> scheme.extended.onTealContainer
        Lesson.FOLLOWING_A_SOUND -> scheme.extended.onAmberContainer
        Lesson.SENDING_DATA -> scheme.onTertiaryContainer
    }
}
