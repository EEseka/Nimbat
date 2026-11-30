package com.eeseka.nimbat.core.presentation.pairing.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import nimbat.core.generated.resources.Res
import nimbat.core.generated.resources.pairing_code_instructions
import nimbat.core.generated.resources.pairing_connected_to
import nimbat.core.generated.resources.pairing_listening
import org.jetbrains.compose.resources.stringResource

@Composable
fun HostWaiting(
    code: String,
    guestNames: ImmutableList<String>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PairingStage(
            isSending = false,
            isOtherSending = false,
            isOtherReached = guestNames.isNotEmpty(),
            modifier = Modifier.size(160.dp)
        )

        NimbatText(
            text = code,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 8.sp,
            color = MaterialTheme.colorScheme.onSurface
        )

        NimbatText(
            text = stringResource(Res.string.pairing_code_instructions),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        AnimatedContent(
            targetState = guestNames,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "host_waiting_guests"
        ) { names ->
            NimbatText(
                text = if (names.isEmpty()) {
                    stringResource(Res.string.pairing_listening)
                } else {
                    stringResource(Res.string.pairing_connected_to, names.joinToString())
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun HostWaitingPreview() {
    NimbatTheme {
        HostWaiting(
            code = "4821",
            guestNames = persistentListOf("Emma's iPhone"),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp)
        )
    }
}
