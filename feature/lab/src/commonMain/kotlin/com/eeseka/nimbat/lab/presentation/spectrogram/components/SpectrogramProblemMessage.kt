package com.eeseka.nimbat.lab.presentation.spectrogram.components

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
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.lab.presentation.spectrogram.SpectrogramAction
import com.eeseka.nimbat.lab.presentation.spectrogram.SpectrogramState
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.allow_microphone
import nimbat.feature.lab.generated.resources.microphone_blocked
import nimbat.feature.lab.generated.resources.open_settings
import nimbat.feature.lab.generated.resources.spectrogram_microphone_browser_message
import nimbat.feature.lab.generated.resources.spectrogram_microphone_message
import nimbat.feature.lab.generated.resources.spectrogram_stopped
import nimbat.feature.lab.generated.resources.spectrogram_stopped_message
import org.jetbrains.compose.resources.stringResource

private enum class SpectrogramProblem { MICROPHONE_BLOCKED, STOPPED }

@Composable
fun SpectrogramProblemMessage(
    state: SpectrogramState,
    canOpenAppSettings: Boolean,
    onAction: (SpectrogramAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val permission = state.microphonePermission
    val problem = when {
        permission != null && permission != PermissionState.GRANTED -> SpectrogramProblem.MICROPHONE_BLOCKED
        state.isFailed -> SpectrogramProblem.STOPPED
        else -> null
    }

    AnimatedContent(
        targetState = problem,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "spectrogram_problem",
        modifier = modifier
    ) { shown ->
        if (shown == null) return@AnimatedContent

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val isBlockedInBrowser = permission == PermissionState.PERMANENTLY_DENIED && !canOpenAppSettings
            val title = when (shown) {
                SpectrogramProblem.MICROPHONE_BLOCKED -> stringResource(Res.string.microphone_blocked)
                SpectrogramProblem.STOPPED -> stringResource(Res.string.spectrogram_stopped)
            }
            val body = when (shown) {
                SpectrogramProblem.MICROPHONE_BLOCKED -> stringResource(
                    if (isBlockedInBrowser) Res.string.spectrogram_microphone_browser_message
                    else Res.string.spectrogram_microphone_message
                )
                SpectrogramProblem.STOPPED -> stringResource(Res.string.spectrogram_stopped_message)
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

            if (shown == SpectrogramProblem.MICROPHONE_BLOCKED && !isBlockedInBrowser) {
                NimbatButton(
                    text = stringResource(
                        if (permission == PermissionState.PERMANENTLY_DENIED) Res.string.open_settings
                        else Res.string.allow_microphone
                    ),
                    onClick = { onAction(SpectrogramAction.OnAllowMicrophoneClick) },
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
private fun SpectrogramProblemMessagePreview() {
    NimbatTheme {
        SpectrogramProblemMessage(
            state = SpectrogramState(microphonePermission = PermissionState.DENIED),
            canOpenAppSettings = true,
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)
        )
    }
}
