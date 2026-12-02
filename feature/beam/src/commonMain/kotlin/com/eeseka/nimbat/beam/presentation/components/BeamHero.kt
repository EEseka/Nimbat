package com.eeseka.nimbat.beam.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.beam.presentation.BeamState
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import nimbat.feature.beam.generated.resources.Res
import nimbat.feature.beam.generated.resources.write_a_note
import nimbat.feature.beam.generated.resources.write_a_note_message
import org.jetbrains.compose.resources.stringResource

@Composable
fun BeamHero(
    state: BeamState,
    configuration: DeviceConfiguration,
    modifier: Modifier = Modifier
) {
    val container = MaterialTheme.colorScheme.tertiaryContainer
    val onContainer = MaterialTheme.colorScheme.onTertiaryContainer

    NimbatCard(
        containerColor = container,
        contentColor = onContainer,
        modifier = modifier
    ) {
        val scene = @Composable { sceneModifier: Modifier ->
            BeamScene(
                configuration = configuration,
                phase = state.phase,
                color = onContainer,
                screenColor = container,
                modifier = sceneModifier
            )
        }

        if (configuration == DeviceConfiguration.MOBILE_LANDSCAPE) {
            Row(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                scene(Modifier.weight(1f).fillMaxHeight())
                HeroWords(
                    partnerName = state.partnerName.orEmpty(),
                    color = onContainer,
                    isCompact = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                scene(Modifier.weight(1f).fillMaxWidth())
                HeroWords(partnerName = state.partnerName.orEmpty(), color = onContainer, isCompact = false)
            }
        }
    }
}

@Composable
private fun HeroWords(
    partnerName: String,
    color: Color,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = if (isCompact) modifier.verticalScroll(rememberScrollState()) else modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        NimbatText(
            text = stringResource(Res.string.write_a_note),
            style = if (isCompact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        NimbatText(
            text = stringResource(Res.string.write_a_note_message, partnerName),
            style = if (isCompact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
            color = color
        )
    }
}

@PreviewLightDark
@Composable
private fun BeamHeroPreview() {
    NimbatTheme {
        BeamHero(
            state = BeamState(isHost = false, partnerName = "Kitchen MacBook"),
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .height(420.dp)
        )
    }
}
