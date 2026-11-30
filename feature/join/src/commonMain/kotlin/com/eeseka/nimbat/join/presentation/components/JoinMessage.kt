package com.eeseka.nimbat.join.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.join.presentation.model.JoinStatus
import nimbat.feature.join.generated.resources.Res
import nimbat.feature.join.generated.resources.connected_to
import nimbat.feature.join.generated.resources.entering_code
import nimbat.feature.join.generated.resources.full
import nimbat.feature.join.generated.resources.full_message
import nimbat.feature.join.generated.resources.listening
import nimbat.feature.join.generated.resources.microphone_blocked
import nimbat.feature.join.generated.resources.microphone_blocked_browser_message
import nimbat.feature.join.generated.resources.microphone_blocked_message
import nimbat.feature.join.generated.resources.no_answer
import nimbat.feature.join.generated.resources.no_answer_message
import nimbat.feature.join.generated.resources.sending_again
import nimbat.feature.join.generated.resources.sending_code
import nimbat.feature.join.generated.resources.stopped_listening
import nimbat.feature.join.generated.resources.stopped_listening_message
import org.jetbrains.compose.resources.stringResource

private data class Message(val title: String?, val body: String?)

@Composable
fun JoinMessage(
    status: JoinStatus,
    attempt: Int,
    hostName: String,
    isMicrophoneBlocked: Boolean,
    isBlockedInBrowser: Boolean,
    modifier: Modifier = Modifier
) {
    val message = when {
        isMicrophoneBlocked -> Message(
            title = stringResource(Res.string.microphone_blocked),
            body = stringResource(
                if (isBlockedInBrowser) Res.string.microphone_blocked_browser_message
                else Res.string.microphone_blocked_message
            )
        )
        else -> when (status) {
            JoinStatus.ENTERING_CODE -> Message(title = null, body = stringResource(Res.string.entering_code))
            JoinStatus.SENDING -> Message(
                title = null,
                body = stringResource(if (attempt > 1) Res.string.sending_again else Res.string.sending_code)
            )
            JoinStatus.LISTENING -> Message(title = null, body = stringResource(Res.string.listening))
            JoinStatus.CONNECTED -> Message(title = stringResource(Res.string.connected_to, hostName), body = null)
            JoinStatus.FULL -> Message(
                title = stringResource(Res.string.full),
                body = stringResource(Res.string.full_message)
            )
            JoinStatus.NO_ANSWER -> Message(
                title = stringResource(Res.string.no_answer),
                body = stringResource(Res.string.no_answer_message)
            )
            JoinStatus.STOPPED -> Message(
                title = stringResource(Res.string.stopped_listening),
                body = stringResource(Res.string.stopped_listening_message)
            )
        }
    }

    AnimatedContent(
        targetState = message,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        contentAlignment = Alignment.Center,
        label = "join_message",
        modifier = modifier
    ) { shown ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            shown.title?.let {
                NimbatText(
                    text = it,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
            shown.body?.let {
                NimbatText(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun JoinMessagePreview() {
    NimbatTheme {
        JoinMessage(
            status = JoinStatus.NO_ANSWER,
            attempt = 3,
            hostName = "",
            isMicrophoneBlocked = false,
            isBlockedInBrowser = false,
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
        )
    }
}
