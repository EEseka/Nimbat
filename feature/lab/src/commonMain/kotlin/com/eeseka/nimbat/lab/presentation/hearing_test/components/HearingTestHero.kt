package com.eeseka.nimbat.lab.presentation.hearing_test.components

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
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.hearing_test_hero_body
import nimbat.feature.lab.generated.resources.hearing_test_hero_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun HearingTestHero(
    configuration: DeviceConfiguration,
    modifier: Modifier = Modifier
) {
    val yellow = MaterialTheme.colorScheme.extended.yellowContainer
    val onYellow = MaterialTheme.colorScheme.extended.onYellowContainer

    NimbatCard(
        containerColor = yellow,
        contentColor = onYellow,
        modifier = modifier
    ) {
        if (configuration == DeviceConfiguration.MOBILE_LANDSCAPE) {
            Row(modifier = Modifier.fillMaxSize()) {
                HearingTestScene(
                    configuration = configuration,
                    color = onYellow,
                    screenColor = yellow,
                    modifier = Modifier.weight(0.6f).fillMaxHeight()
                )
                HeroWords(
                    color = onYellow,
                    isCompact = true,
                    modifier = Modifier
                        .weight(1.4f)
                        .fillMaxHeight()
                        .padding(top = 24.dp, end = 24.dp, bottom = 24.dp)
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                HearingTestScene(
                    configuration = configuration,
                    color = onYellow,
                    screenColor = yellow,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                HeroWords(color = onYellow, isCompact = false)
            }
        }
    }
}

@Composable
private fun HeroWords(
    color: Color,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.then(if (isCompact) Modifier.verticalScroll(rememberScrollState()) else Modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        NimbatText(
            text = stringResource(Res.string.hearing_test_hero_title),
            style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        NimbatText(
            text = stringResource(Res.string.hearing_test_hero_body),
            style = if (isCompact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
            color = color
        )
    }
}

@PreviewLightDark
@Composable
private fun HearingTestHeroPreview() {
    NimbatTheme {
        HearingTestHero(
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .height(420.dp)
        )
    }
}
