package com.eeseka.nimbat.findIt.presentation.components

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
import com.eeseka.nimbat.core.designSystem.components.buttons.NimbatButton
import com.eeseka.nimbat.core.designSystem.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.designSystem.components.textfields.NimbatText
import com.eeseka.nimbat.core.designSystem.components.util.AppHaptic
import com.eeseka.nimbat.core.designSystem.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.designSystem.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.findIt.presentation.FindItAction
import com.eeseka.nimbat.findIt.presentation.FindItState
import nimbat.feature.findit.generated.resources.Res
import nimbat.feature.findit.generated.resources.allow_microphone
import nimbat.feature.findit.generated.resources.microphone_blocked
import nimbat.feature.findit.generated.resources.microphone_blocked_browser_message
import nimbat.feature.findit.generated.resources.microphone_blocked_message
import nimbat.feature.findit.generated.resources.open_settings
import nimbat.feature.findit.generated.resources.stopped_listening
import nimbat.feature.findit.generated.resources.stopped_listening_message
import nimbat.feature.findit.generated.resources.try_again
import org.jetbrains.compose.resources.stringResource

private enum class FindItProblem { MICROPHONE_BLOCKED, STOPPED }

@Composable
fun FindItProblemMessage(
    state: FindItState,
    canOpenAppSettings: Boolean,
    onAction: (FindItAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = rememberAppHaptic()
    val permission = state.microphonePermission
    val problem = when {
        permission != null && permission != PermissionState.GRANTED -> FindItProblem.MICROPHONE_BLOCKED
        state.hasStopped -> FindItProblem.STOPPED
        else -> null
    }

    AnimatedContent(
        targetState = problem,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "find_it_problem",
        modifier = modifier
    ) { shown ->
        if (shown == null) return@AnimatedContent

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val isBlockedInBrowser = permission == PermissionState.PERMANENTLY_DENIED && !canOpenAppSettings
            val title = when (shown) {
                FindItProblem.MICROPHONE_BLOCKED -> stringResource(Res.string.microphone_blocked)
                FindItProblem.STOPPED -> stringResource(Res.string.stopped_listening)
            }
            val body = when (shown) {
                FindItProblem.MICROPHONE_BLOCKED -> stringResource(
                    if (isBlockedInBrowser) Res.string.microphone_blocked_browser_message
                    else Res.string.microphone_blocked_message
                )
                FindItProblem.STOPPED -> stringResource(Res.string.stopped_listening_message)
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

            val buttonText = when {
                shown == FindItProblem.STOPPED -> stringResource(Res.string.try_again)
                isBlockedInBrowser -> null
                permission == PermissionState.PERMANENTLY_DENIED -> stringResource(Res.string.open_settings)
                else -> stringResource(Res.string.allow_microphone)
            }
            if (buttonText != null) {
                NimbatButton(
                    text = buttonText,
                    onClick = {
                        hapticFeedback(AppHaptic.ImpactMedium)
                        onAction(
                            if (shown == FindItProblem.STOPPED) FindItAction.OnTryAgainClick
                            else FindItAction.OnAllowMicrophoneClick
                        )
                    },
                    style = NimbatButtonStyle.CONTRAST_PRIMARY,
                    isLoading = shown == FindItProblem.MICROPHONE_BLOCKED && state.isRequestingMicrophone,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun FindItProblemMessagePreview() {
    NimbatTheme {
        FindItProblemMessage(
            state = FindItState(microphonePermission = PermissionState.DENIED),
            canOpenAppSettings = true,
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)
        )
    }
}
