package com.eeseka.nimbat.how_far.presentation

import com.eeseka.nimbat.core.domain.settings.MeasurementUnits
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class HowFarState(
    val microphonePermission: PermissionState? = null,
    val isRequestingMicrophone: Boolean = false,

    val isHost: Boolean = true,
    val code: String = "",
    val partnerName: String? = null,

    val pings: Int = 0,
    val meters: Double? = null,
    val readings: ImmutableList<Double> = persistentListOf(),
    val isContactLost: Boolean = false,
    val isHostGone: Boolean = false,
    val hasStopped: Boolean = false,
    val units: MeasurementUnits = MeasurementUnits.METRIC
)
