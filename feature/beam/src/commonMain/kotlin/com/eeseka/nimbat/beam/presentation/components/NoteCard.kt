package com.eeseka.nimbat.beam.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCw
import com.eeseka.nimbat.beam.presentation.model.NoteStatus
import com.eeseka.nimbat.beam.presentation.model.NoteUi
import com.eeseka.nimbat.beam.presentation.util.linksIn
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import nimbat.feature.beam.generated.resources.Res
import nimbat.feature.beam.generated.resources.status_delivered
import nimbat.feature.beam.generated.resources.status_no_answer
import nimbat.feature.beam.generated.resources.status_retrying
import nimbat.feature.beam.generated.resources.status_sending
import nimbat.feature.beam.generated.resources.try_again
import org.jetbrains.compose.resources.stringResource

@Composable
fun NoteCard(
    note: NoteUi,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = rememberAppHaptic()
    val uriHandler = LocalUriHandler.current
    val isReceived = note.status == NoteStatus.RECEIVED
    val corner = 24.dp
    val tail = 8.dp
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline
        )
    )

    NimbatCard(
        containerColor = if (isReceived) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
                .copy(alpha = 0.18f)
                .compositeOver(MaterialTheme.colorScheme.surfaceContainer)
        },
        shape = if (isReceived) {
            RoundedCornerShape(topStart = corner, topEnd = corner, bottomEnd = corner, bottomStart = tail)
        } else {
            RoundedCornerShape(topStart = corner, topEnd = corner, bottomEnd = tail, bottomStart = corner)
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SelectionContainer {
                NimbatText(
                    text = buildAnnotatedString {
                        append(note.text)
                        note.links.forEach { link ->
                            addLink(
                                LinkAnnotation.Url(url = link.url, styles = linkStyles) {
                                    hapticFeedback(AppHaptic.ImpactLight)
                                    uriHandler.openUri(link.url)
                                },
                                start = link.start,
                                end = link.end
                            )
                        }
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!isReceived) {
                NimbatText(
                    text = when (note.status) {
                        NoteStatus.SENDING -> stringResource(Res.string.status_sending)
                        NoteStatus.RETRYING -> stringResource(Res.string.status_retrying)
                        NoteStatus.NO_ANSWER -> stringResource(Res.string.status_no_answer)
                        else -> stringResource(Res.string.status_delivered)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (note.status == NoteStatus.NO_ANSWER) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun NoteRetryButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val hapticFeedback = rememberAppHaptic()
    val tint = MaterialTheme.colorScheme.error

    Icon(
        imageVector = Lucide.RotateCw,
        contentDescription = stringResource(Res.string.try_again),
        tint = if (enabled) tint else tint.copy(alpha = 0.38f),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button) {
                hapticFeedback(AppHaptic.ImpactMedium)
                onClick()
            }
            .padding(8.dp)
            .size(20.dp)
    )
}

@PreviewLightDark
@Composable
private fun NoteCardPreview() {
    NimbatTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            val received = "Tickets are on www.kotlinconf.com, see you there!"
            NoteCard(note = NoteUi(id = 1, text = received, status = NoteStatus.RECEIVED, links = linksIn(received)))
            NoteCard(note = NoteUi(id = 0, text = "Dinner at 8?", status = NoteStatus.NO_ANSWER))
        }
    }
}
