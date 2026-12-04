package com.eeseka.nimbat.lab.presentation.mappers

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.AudioWaveform
import com.composables.icons.lucide.Ear
import com.composables.icons.lucide.Lucide
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.lab.presentation.model.LabTool
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.hearing_test
import nimbat.feature.lab.generated.resources.hearing_test_description
import nimbat.feature.lab.generated.resources.spectrogram
import nimbat.feature.lab.generated.resources.spectrogram_description
import org.jetbrains.compose.resources.stringResource

@Composable
fun LabTool.getTitle(): String = stringResource(
    when (this) {
        LabTool.SPECTROGRAM -> Res.string.spectrogram
        LabTool.HEARING_TEST -> Res.string.hearing_test
    }
)

@Composable
fun LabTool.getDescription(): String = stringResource(
    when (this) {
        LabTool.SPECTROGRAM -> Res.string.spectrogram_description
        LabTool.HEARING_TEST -> Res.string.hearing_test_description
    }
)

fun LabTool.getIcon(): ImageVector = when (this) {
    LabTool.SPECTROGRAM -> Lucide.AudioWaveform
    LabTool.HEARING_TEST -> Lucide.Ear
}

fun LabTool.getPulseMillis(): Int = 2_400 + ordinal * 180

@Composable
fun LabTool.getAccentColor(): Color = when (this) {
    LabTool.SPECTROGRAM -> MaterialTheme.colorScheme.primaryContainer
    LabTool.HEARING_TEST -> MaterialTheme.colorScheme.extended.yellowContainer
}

@Composable
fun LabTool.getOnAccentColor(): Color = when (this) {
    LabTool.SPECTROGRAM -> MaterialTheme.colorScheme.onPrimaryContainer
    LabTool.HEARING_TEST -> MaterialTheme.colorScheme.extended.onYellowContainer
}
