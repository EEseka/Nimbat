package com.eeseka.nimbat.home.presentation.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.eeseka.nimbat.beam.presentation.BeamRoot
import com.eeseka.nimbat.breathe.presentation.BreatheRoot
import com.eeseka.nimbat.find_it.presentation.FindItRoot
import com.eeseka.nimbat.guard.presentation.GuardRoot
import com.eeseka.nimbat.home.presentation.HomeRoot
import com.eeseka.nimbat.home.presentation.model.HomeFeature
import com.eeseka.nimbat.home.presentation.placeholder.FeaturePlaceholderRoot
import com.eeseka.nimbat.how_far.presentation.HowFarRoot
import com.eeseka.nimbat.wave.presentation.WaveRoot

fun NavGraphBuilder.homeGraph(
    navController: NavController,
    mainShellPadding: PaddingValues,
    openJoin: Boolean
) {
    navigation<HomeGraphRoutes.Graph>(
        startDestination = HomeGraphRoutes.Home
    ) {
        composable<HomeGraphRoutes.Home> {
            HomeRoot(
                mainShellPadding = mainShellPadding,
                openJoin = openJoin,
                navigateToFeature = { feature ->
                    when (feature) {
                        HomeFeature.WAVE -> navController.navigate(HomeGraphRoutes.Wave)
                        HomeFeature.GUARD -> navController.navigate(HomeGraphRoutes.Guard)
                        HomeFeature.BREATHE -> navController.navigate(HomeGraphRoutes.Breathe)
                        HomeFeature.HOW_FAR -> navController.navigate(HomeGraphRoutes.HowFar())
                        HomeFeature.FIND_IT -> navController.navigate(HomeGraphRoutes.FindIt())
                        HomeFeature.BEAM -> navController.navigate(HomeGraphRoutes.Beam())
                        else -> navController.navigate(HomeGraphRoutes.FeaturePlaceholder(featureName = feature.name))
                    }
                },
                navigateToJoinedFeature = { feature, hostName ->
                    when (feature) {
                        HomeFeature.HOW_FAR -> navController.navigate(HomeGraphRoutes.HowFar(hostName = hostName))
                        HomeFeature.FIND_IT -> navController.navigate(HomeGraphRoutes.FindIt(hostName = hostName))
                        HomeFeature.BEAM -> navController.navigate(HomeGraphRoutes.Beam(hostName = hostName))
                        else -> navController.navigate(
                            HomeGraphRoutes.FeaturePlaceholder(featureName = feature.name, hostName = hostName)
                        )
                    }
                }
            )
        }

        composable<HomeGraphRoutes.Wave> {
            WaveRoot(
                navigateBack = { navController.navigateUp() }
            )
        }

        composable<HomeGraphRoutes.Guard> {
            GuardRoot(
                navigateBack = { navController.navigateUp() }
            )
        }

        composable<HomeGraphRoutes.Breathe> {
            BreatheRoot(
                navigateBack = { navController.navigateUp() }
            )
        }

        composable<HomeGraphRoutes.HowFar> { backStackEntry ->
            val route = backStackEntry.toRoute<HomeGraphRoutes.HowFar>()

            HowFarRoot(
                hostName = route.hostName,
                navigateBack = { navController.navigateUp() }
            )
        }

        composable<HomeGraphRoutes.FindIt> { backStackEntry ->
            val route = backStackEntry.toRoute<HomeGraphRoutes.FindIt>()

            FindItRoot(
                hostName = route.hostName,
                navigateBack = { navController.navigateUp() }
            )
        }

        composable<HomeGraphRoutes.Beam> { backStackEntry ->
            val route = backStackEntry.toRoute<HomeGraphRoutes.Beam>()

            BeamRoot(
                hostName = route.hostName,
                navigateBack = { navController.navigateUp() }
            )
        }

        composable<HomeGraphRoutes.FeaturePlaceholder> { backStackEntry ->
            val route = backStackEntry.toRoute<HomeGraphRoutes.FeaturePlaceholder>()

            FeaturePlaceholderRoot(
                feature = HomeFeature.valueOf(route.featureName),
                hostName = route.hostName,
                navigateBack = { navController.navigateUp() }
            )
        }
    }
}
