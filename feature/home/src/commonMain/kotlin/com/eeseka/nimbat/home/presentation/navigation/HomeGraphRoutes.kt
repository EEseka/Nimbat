package com.eeseka.nimbat.home.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface HomeGraphRoutes {
    @Serializable
    data object Graph : HomeGraphRoutes

    @Serializable
    data object Home : HomeGraphRoutes

    @Serializable
    data object Wave : HomeGraphRoutes

    @Serializable
    data object Guard : HomeGraphRoutes

    @Serializable
    data object Breathe : HomeGraphRoutes

    @Serializable
    data class HowFar(val hostName: String? = null) : HomeGraphRoutes

    @Serializable
    data class FindIt(val hostName: String? = null) : HomeGraphRoutes

    @Serializable
    data class Beam(val hostName: String? = null) : HomeGraphRoutes

    @Serializable
    data class FeaturePlaceholder(val featureName: String, val hostName: String? = null) : HomeGraphRoutes
}
