package com.eeseka.nimbat.breathe.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.breathe.presentation.BreatheAction
import com.eeseka.nimbat.breathe.presentation.BreatheState
import com.eeseka.nimbat.breathe.presentation.model.BreathePhase
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import nimbat.feature.breathe.generated.resources.Res
import nimbat.feature.breathe.generated.resources.allow_microphone
import nimbat.feature.breathe.generated.resources.microphone_blocked
import nimbat.feature.breathe.generated.resources.microphone_blocked_browser_message
import nimbat.feature.breathe.generated.resources.microphone_blocked_message
import nimbat.feature.breathe.generated.resources.not_in_safari
import nimbat.feature.breathe.generated.resources.not_in_safari_message
import nimbat.feature.breathe.generated.resources.open_settings
import nimbat.feature.breathe.generated.resources.stopped_listening
import nimbat.feature.breathe.generated.resources.stopped_listening_message
import org.jetbrains.compose.resources.stringResource

private enum class BreatheProblem { UNSUPPORTED, MICROPHONE_BLOCKED, STOPPED }

@Composable
fun BreatheProblemMessage(
    state: BreatheState,
    canOpenAppSettings: Boolean,
    onAction: (BreatheAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val permission = state.microphonePermission
    val problem = when {
        !state.canHearOwnTone -> BreatheProblem.UNSUPPORTED
        permission != null && permission != PermissionState.GRANTED -> BreatheProblem.MICROPHONE_BLOCKED
        state.phase == BreathePhase.FAILED -> BreatheProblem.STOPPED
        else -> null
    }

    AnimatedContent(
        targetState = problem,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "breathe_problem",
        modifier = modifier
    ) { shown ->
        if (shown == null) return@AnimatedContent

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val isBlockedInBrowser = permission == PermissionState.PERMANENTLY_DENIED && !canOpenAppSettings
            val title = when (shown) {
                BreatheProblem.UNSUPPORTED -> stringResource(Res.string.not_in_safari)
                BreatheProblem.MICROPHONE_BLOCKED -> stringResource(Res.string.microphone_blocked)
                BreatheProblem.STOPPED -> stringResource(Res.string.stopped_listening)
            }
            val body = when (shown) {
                BreatheProblem.UNSUPPORTED -> stringResource(Res.string.not_in_safari_message)
                BreatheProblem.MICROPHONE_BLOCKED -> stringResource(
                    if (isBlockedInBrowser) Res.string.microphone_blocked_browser_message
                    else Res.string.microphone_blocked_message
                )
                BreatheProblem.STOPPED -> stringResource(Res.string.stopped_listening_message)
            }

            NimbatText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            NimbatText(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (shown == BreatheProblem.MICROPHONE_BLOCKED && !isBlockedInBrowser) {
                NimbatButton(
                    text = stringResource(
                        if (permission == PermissionState.PERMANENTLY_DENIED) Res.string.open_settings
                        else Res.string.allow_microphone
                    ),
                    onClick = { onAction(BreatheAction.OnAllowMicrophoneClick) },
                    style = NimbatButtonStyle.CONTRAST_PRIMARY,
                    isLoading = state.isRequestingMicrophone,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BreatheProblemMessagePreview() {
    NimbatTheme {
        BreatheProblemMessage(
            state = BreatheState(microphonePermission = PermissionState.DENIED),
            canOpenAppSettings = true,
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)
        )
    }
}
