package com.eeseka.nimbat.home.presentation.placeholder

import com.eeseka.nimbat.core.presentation.permissions.PermissionState
import com.eeseka.nimbat.home.presentation.model.HomeFeature
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class FeaturePlaceholderState(
    val feature: HomeFeature? = null,
    val hostName: String? = null,
    val code: String = "",
    val guestNames: ImmutableList<String> = persistentListOf(),
    val microphonePermission: PermissionState? = null,
    val isRequestingMicrophone: Boolean = false
)
