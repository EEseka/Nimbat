package com.eeseka.nimbat.mainShell.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.eeseka.nimbat.mainShell.presentation.MainShellScreen

fun NavGraphBuilder.mainShellGraph(
    onNavigateToOnboarding: () -> Unit
) {
    navigation<MainShellGraphRoutes.Graph>(
        startDestination = MainShellGraphRoutes.MainShell()
    ) {
        composable<MainShellGraphRoutes.MainShell> { backStackEntry ->
            val route = backStackEntry.toRoute<MainShellGraphRoutes.MainShell>()

            MainShellScreen(
                openJoin = route.openJoin,
                navigateToOnboarding = onNavigateToOnboarding
            )
        }
    }
}
