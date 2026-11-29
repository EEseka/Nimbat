package com.eeseka.nimbat.breathe.presentation.components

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
import nimbat.feature.breathe.generated.resources.Res
import nimbat.feature.breathe.generated.resources.hero_body
import nimbat.feature.breathe.generated.resources.hero_body_upright
import nimbat.feature.breathe.generated.resources.hero_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun BreatheHero(
    configuration: DeviceConfiguration,
    isScreenUpright: Boolean,
    modifier: Modifier = Modifier
) {
    val green = MaterialTheme.colorScheme.extended.greenContainer
    val onGreen = MaterialTheme.colorScheme.extended.onGreenContainer

    NimbatCard(
        containerColor = green,
        contentColor = onGreen,
        modifier = modifier
    ) {
        if (configuration == DeviceConfiguration.MOBILE_LANDSCAPE) {
            Row(modifier = Modifier.fillMaxSize()) {
                BreatheScene(
                    configuration = configuration,
                    color = onGreen,
                    screenColor = green,
                    modifier = Modifier.weight(0.6f).fillMaxHeight()
                )
                HeroWords(
                    isScreenUpright = isScreenUpright,
                    color = onGreen,
                    isCompact = true,
                    modifier = Modifier
                        .weight(1.4f)
                        .fillMaxHeight()
                        .padding(top = 24.dp, end = 24.dp, bottom = 24.dp)
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                BreatheScene(
                    configuration = configuration,
                    color = onGreen,
                    screenColor = green,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                HeroWords(isScreenUpright = isScreenUpright, color = onGreen, isCompact = false)
            }
        }
    }
}

@Composable
private fun HeroWords(
    isScreenUpright: Boolean,
    color: Color,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.then(if (isCompact) Modifier.verticalScroll(rememberScrollState()) else Modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        NimbatText(
            text = stringResource(Res.string.hero_title),
            style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        NimbatText(
            text = stringResource(if (isScreenUpright) Res.string.hero_body_upright else Res.string.hero_body),
            style = if (isCompact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
            color = color
        )
    }
}

@PreviewLightDark
@Composable
private fun BreatheHeroPreview() {
    NimbatTheme {
        BreatheHero(
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            isScreenUpright = false,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .height(420.dp)
        )
    }
}
