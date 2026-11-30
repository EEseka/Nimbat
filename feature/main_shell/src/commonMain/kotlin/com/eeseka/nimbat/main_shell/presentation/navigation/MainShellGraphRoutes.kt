package com.eeseka.nimbat.main_shell.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface MainShellGraphRoutes {
    @Serializable
    data object Graph : MainShellGraphRoutes

    @Serializable
    data class MainShell(val openJoin: Boolean = false) : MainShellGraphRoutes
}
