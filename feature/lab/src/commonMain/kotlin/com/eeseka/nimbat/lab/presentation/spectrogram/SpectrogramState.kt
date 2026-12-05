package com.eeseka.nimbat.lab.presentation.spectrogram

import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class SpectrogramState(
    val microphonePermission: PermissionState? = null,
    val isRequestingMicrophone: Boolean = false,
    val canHearOwnTone: Boolean = true,

    val isFailed: Boolean = false,
    val isTonePlaying: Boolean = false,
    val recentColumns: ImmutableList<ImmutableList<Float>> = persistentListOf(),
    val columnCount: Long = 0L,
    val loudestHz: Double? = null
)
