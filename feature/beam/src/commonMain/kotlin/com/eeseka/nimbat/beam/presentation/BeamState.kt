package com.eeseka.nimbat.beam.presentation

import androidx.compose.foundation.text.input.TextFieldState
import com.eeseka.nimbat.beam.presentation.model.BeamPhase
import com.eeseka.nimbat.beam.presentation.model.NoteUi
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class BeamState(
    val microphonePermission: PermissionState? = null,
    val isRequestingMicrophone: Boolean = false,

    val isHost: Boolean = true,
    val code: String = "",
    val partnerName: String? = null,
    val hasStopped: Boolean = false,

    val noteTextState: TextFieldState = TextFieldState(),
    val noteFill: Float = 0f,
    val airtimeSeconds: Int = 0,

    val phase: BeamPhase = BeamPhase.READY,
    val notes: ImmutableList<NoteUi> = persistentListOf()
)
