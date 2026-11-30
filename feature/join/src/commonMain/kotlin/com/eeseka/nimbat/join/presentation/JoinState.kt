package com.eeseka.nimbat.join.presentation

import androidx.compose.foundation.text.input.TextFieldState
import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.join.presentation.model.JoinStatus

data class JoinState(
    val codeState: TextFieldState = TextFieldState(),
    val status: JoinStatus = JoinStatus.ENTERING_CODE,
    val attempt: Int = 1,
    val hostName: String = "",
    val microphonePermission: PermissionState? = null,
    val isRequestingMicrophone: Boolean = false
)
