package com.eeseka.nimbat.breathe.presentation

import com.eeseka.nimbat.breathe.presentation.model.BreatheMeasureUi
import com.eeseka.nimbat.breathe.presentation.model.BreathePhase
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class BreatheState(
    val microphonePermission: PermissionState? = null,
    val isRequestingMicrophone: Boolean = false,
    val canHearOwnTone: Boolean = true,

    val phase: BreathePhase = BreathePhase.IDLE,
    val calibrationProgress: Float = 0f,
    val isToneClear: Boolean = true,
    val isMoving: Boolean = false,
    val breathsPerMinute: Int? = null,
    val isRhythmUnclear: Boolean = false,
    val chestLevels: ImmutableList<Float> = persistentListOf(),

    val measures: ImmutableList<BreatheMeasureUi> = persistentListOf(),
    val showClearMeasuresDialog: Boolean = false
)
