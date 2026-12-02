package com.eeseka.nimbat.find_it.presentation

import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.find_it.presentation.model.HeatBand
import com.eeseka.nimbat.find_it.presentation.model.HuntPhase

data class FindItState(
    val microphonePermission: PermissionState? = null,
    val isRequestingMicrophone: Boolean = false,

    val isHost: Boolean = true,
    val code: String = "",
    val partnerName: String? = null,

    val isToneHeard: Boolean = true,
    val heat: Float = 0f,
    val hasStopped: Boolean = false,

    val huntPhase: HuntPhase = HuntPhase.READY,
    val heatBand: HeatBand = HeatBand.COLD,
    val huntSeconds: Int = 0,
    val isBeepOn: Boolean = true
)
