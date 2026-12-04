package com.eeseka.nimbat.beam.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.beam.presentation.BeamAction
import com.eeseka.nimbat.beam.presentation.BeamState
import com.eeseka.nimbat.beam.presentation.model.BeamPhase
import com.eeseka.nimbat.beam.presentation.model.NoteStatus
import com.eeseka.nimbat.core.presentation.pairing.components.HostWaiting
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import kotlinx.collections.immutable.persistentListOf

private val HERO_HEIGHT = 416.dp

private val NOTE_GUTTER = 48.dp

@Composable
fun BeamHosting(
    state: BeamState,
    canOpenAppSettings: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (BeamAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, top = topInset, end = 24.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BeamProblemMessage(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
        if (state.microphonePermission == PermissionState.GRANTED && !state.hasStopped) {
            HostWaiting(
                code = state.code,
                guestNames = persistentListOf(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun BeamConnected(
    state: BeamState,
    configuration: DeviceConfiguration,
    canOpenAppSettings: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onAction: (BeamAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val newest = state.notes.firstOrNull()

    LaunchedEffect(newest?.id) {
        if (newest == null) return@LaunchedEffect
        if (newest.status != NoteStatus.RECEIVED || listState.firstVisibleItemIndex <= 1) {
            listState.animateScrollToItem(0)
        }
    }

    if (configuration.isBeamTwoPane()) {
        val edgePadding = if (configuration.isMobile) 16.dp else 24.dp

        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(edgePadding)
        ) {
            BeamHero(
                state = state,
                configuration = configuration,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = edgePadding, top = topInset, bottom = bottomInset)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = edgePadding, bottom = bottomInset),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    contentPadding = PaddingValues(top = topInset),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    notes(state = state, onAction = onAction)
                }
                BeamControls(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
            }
        }
    } else {
        LazyColumn(
            state = listState,
            reverseLayout = true,
            contentPadding = PaddingValues(start = 16.dp, top = topInset, end = 16.dp, bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top),
            modifier = modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            notes(state = state, onAction = onAction)
            item(key = "hero") {
                BeamHero(
                    state = state,
                    configuration = configuration,
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .fillMaxWidth()
                        .height(HERO_HEIGHT)
                )
            }
        }
    }
}

fun DeviceConfiguration.isBeamTwoPane(): Boolean = this == DeviceConfiguration.MOBILE_LANDSCAPE || isWideScreen

@Composable
fun BeamBottomBar(
    state: BeamState,
    canOpenAppSettings: Boolean,
    onAction: (BeamAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BeamControls(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)
    }
}

private fun LazyListScope.notes(state: BeamState, onAction: (BeamAction) -> Unit) {
    val canSendAgain = state.phase != BeamPhase.SENDING && state.phase != BeamPhase.INCOMING
    items(items = state.notes, key = { it.id }) { note ->
        val isReceived = note.status == NoteStatus.RECEIVED

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (isReceived) 0.dp else NOTE_GUTTER, end = if (isReceived) NOTE_GUTTER else 0.dp)
                .animateItem(),
            horizontalArrangement = if (isReceived) Arrangement.Start else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (note.status == NoteStatus.NO_ANSWER) {
                NoteRetryButton(
                    enabled = canSendAgain,
                    onClick = { onAction(BeamAction.OnSendAgainClick(note.id)) }
                )
            }
            NoteCard(note = note, modifier = Modifier.weight(1f, fill = false))
        }
    }
}

@Composable
private fun BeamControls(
    state: BeamState,
    canOpenAppSettings: Boolean,
    onAction: (BeamAction) -> Unit
) {
    BeamProblemMessage(state = state, canOpenAppSettings = canOpenAppSettings, onAction = onAction)

    if (state.microphonePermission != PermissionState.GRANTED || state.hasStopped) return

    NoteComposer(state = state, onAction = onAction)
}
