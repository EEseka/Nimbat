package com.eeseka.nimbat.lab.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface LabGraphRoutes {
    @Serializable
    data object Graph : LabGraphRoutes

    @Serializable
    data object Lab : LabGraphRoutes

    @Serializable
    data object Spectrogram : LabGraphRoutes

    @Serializable
    data object HearingTest : LabGraphRoutes

    @Serializable
    data class Lesson(val lessonName: String) : LabGraphRoutes
}
