package com.eeseka.nimbat.how_far.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.how_far.presentation.HowFarState
import com.eeseka.nimbat.how_far.presentation.util.formatDistance
import nimbat.feature.how_far.generated.resources.Res
import nimbat.feature.how_far.generated.resources.connected_to
import nimbat.feature.how_far.generated.resources.contact_lost
import nimbat.feature.how_far.generated.resources.contact_lost_message
import nimbat.feature.how_far.generated.resources.first_reading
import nimbat.feature.how_far.generated.resources.host_gone_message
import org.jetbrains.compose.resources.stringResource

@Composable
fun HowFarHero(
    state: HowFarState,
    configuration: DeviceConfiguration,
    modifier: Modifier = Modifier
) {
    val teal = MaterialTheme.colorScheme.extended.tealContainer
    val onTeal = MaterialTheme.colorScheme.extended.onTealContainer

    NimbatCard(
        containerColor = teal,
        contentColor = onTeal,
        modifier = modifier
    ) {
        val scene = @Composable { sceneModifier: Modifier ->
            HowFarScene(
                configuration = configuration,
                meters = state.meters,
                pings = state.pings,
                isContactLost = state.isContactLost,
                color = onTeal,
                screenColor = teal,
                modifier = sceneModifier
            )
        }

        if (configuration == DeviceConfiguration.MOBILE_LANDSCAPE) {
            Row(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                scene(Modifier.weight(1f).fillMaxHeight())
                HeroWords(
                    state = state,
                    color = onTeal,
                    isCompact = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                scene(Modifier.weight(1f).fillMaxWidth())
                HeroWords(state = state, color = onTeal, isCompact = false)
            }
        }
    }
}

@Composable
private fun HeroWords(
    state: HowFarState,
    color: Color,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    val meters = state.meters
    val title = when {
        state.isContactLost -> stringResource(Res.string.contact_lost)
        meters != null -> formatDistance(meters, state.units)
        else -> stringResource(Res.string.first_reading)
    }
    val body = when {
        state.isHostGone -> stringResource(Res.string.host_gone_message, state.partnerName.orEmpty())
        state.isContactLost -> stringResource(Res.string.contact_lost_message)
        else -> stringResource(Res.string.connected_to, state.partnerName.orEmpty())
    }
    val isDistance = !state.isContactLost && meters != null

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        AnimatedContent(
            targetState = title,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "how_far_title"
        ) { shown ->
            NimbatText(
                text = shown,
                style = when {
                    !isDistance -> MaterialTheme.typography.headlineMedium
                    isCompact -> MaterialTheme.typography.labelMedium.copy(fontSize = 40.sp, lineHeight = 48.sp)
                    else -> MaterialTheme.typography.labelMedium.copy(fontSize = 56.sp, lineHeight = 64.sp)
                },
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = if (isDistance) 1 else Int.MAX_VALUE
            )
        }
        NimbatText(
            text = body,
            style = if (isCompact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
            color = color
        )
    }
}

@PreviewLightDark
@Composable
private fun HowFarHeroPreview() {
    NimbatTheme {
        HowFarHero(
            state = HowFarState(partnerName = "Emma's iPhone", meters = 1.2),
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .height(420.dp)
        )
    }
}
