package com.eeseka.nimbat.lab.presentation.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.eeseka.nimbat.lab.presentation.hearing_test.HearingTestRoot
import com.eeseka.nimbat.lab.presentation.lab.LabScreen
import com.eeseka.nimbat.lab.presentation.lesson.LessonScreen
import com.eeseka.nimbat.lab.presentation.model.LabTool
import com.eeseka.nimbat.lab.presentation.model.Lesson
import com.eeseka.nimbat.lab.presentation.spectrogram.SpectrogramRoot

fun NavGraphBuilder.labGraph(
    navController: NavController,
    mainShellPadding: PaddingValues
) {
    navigation<LabGraphRoutes.Graph>(
        startDestination = LabGraphRoutes.Lab
    ) {
        composable<LabGraphRoutes.Lab> {
            LabScreen(
                mainShellPadding = mainShellPadding,
                onToolClick = { tool ->
                    when (tool) {
                        LabTool.SPECTROGRAM -> navController.navigate(LabGraphRoutes.Spectrogram)
                        LabTool.HEARING_TEST -> navController.navigate(LabGraphRoutes.HearingTest)
                    }
                },
                onLessonClick = { lesson ->
                    navController.navigate(LabGraphRoutes.Lesson(lessonName = lesson.name))
                }
            )
        }

        composable<LabGraphRoutes.Spectrogram> {
            SpectrogramRoot(
                navigateBack = { navController.navigateUp() }
            )
        }

        composable<LabGraphRoutes.HearingTest> {
            HearingTestRoot(
                navigateBack = { navController.navigateUp() }
            )
        }

        composable<LabGraphRoutes.Lesson> { backStackEntry ->
            val route = backStackEntry.toRoute<LabGraphRoutes.Lesson>()
            val lesson = Lesson.valueOf(route.lessonName)

            LessonScreen(
                lesson = lesson,
                navigateBack = { navController.navigateUp() },
                onNextLessonClick = { next ->
                    navController.navigate(LabGraphRoutes.Lesson(lessonName = next.name)) {
                        popUpTo<LabGraphRoutes.Lesson> { inclusive = true }
                    }
                }
            )
        }
    }
}
