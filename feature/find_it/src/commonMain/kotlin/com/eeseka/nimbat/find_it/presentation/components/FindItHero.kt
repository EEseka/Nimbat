package com.eeseka.nimbat.find_it.presentation.components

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
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.design_system.theme.extended
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.find_it.presentation.FindItState
import nimbat.feature.find_it.generated.resources.Res
import nimbat.feature.find_it.generated.resources.cant_hear_it
import nimbat.feature.find_it.generated.resources.cant_hear_it_ready_message
import nimbat.feature.find_it.generated.resources.hide_it_first
import nimbat.feature.find_it.generated.resources.hide_it_first_message
import nimbat.feature.find_it.generated.resources.hide_this_device
import nimbat.feature.find_it.generated.resources.hide_this_device_message
import org.jetbrains.compose.resources.stringResource

@Composable
fun FindItHero(
    state: FindItState,
    configuration: DeviceConfiguration,
    modifier: Modifier = Modifier
) {
    val amber = MaterialTheme.colorScheme.extended.amberContainer
    val onAmber = MaterialTheme.colorScheme.extended.onAmberContainer

    NimbatCard(
        containerColor = amber,
        contentColor = onAmber,
        modifier = modifier
    ) {
        val scene = @Composable { sceneModifier: Modifier ->
            FindItScene(
                configuration = configuration,
                heat = if (state.isHost) 1f else 0f,
                isSpotted = false,
                isToneHeard = state.isHost || state.isToneHeard,
                color = onAmber,
                screenColor = amber,
                modifier = sceneModifier
            )
        }

        if (configuration == DeviceConfiguration.MOBILE_LANDSCAPE) {
            Row(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                scene(Modifier.weight(1f).fillMaxHeight())
                HeroWords(
                    state = state,
                    color = onAmber,
                    isCompact = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                scene(Modifier.weight(1f).fillMaxWidth())
                HeroWords(state = state, color = onAmber, isCompact = false)
            }
        }
    }
}

@Composable
private fun HeroWords(
    state: FindItState,
    color: Color,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    val partnerName = state.partnerName.orEmpty()
    val title = when {
        state.isHost -> stringResource(Res.string.hide_this_device)
        !state.isToneHeard -> stringResource(Res.string.cant_hear_it)
        else -> stringResource(Res.string.hide_it_first)
    }
    val body = when {
        state.isHost -> stringResource(Res.string.hide_this_device_message, partnerName)
        !state.isToneHeard -> stringResource(Res.string.cant_hear_it_ready_message, partnerName)
        else -> stringResource(Res.string.hide_it_first_message, partnerName)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        AnimatedContent(
            targetState = title,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "find_it_title"
        ) { shown ->
            NimbatText(
                text = shown,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = color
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
private fun FindItHeroPreview() {
    NimbatTheme {
        FindItHero(
            state = FindItState(isHost = false, partnerName = "Emma's iPhone"),
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .height(420.dp)
        )
    }
}
