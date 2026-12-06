package com.eeseka.nimbat

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.eeseka.nimbat.core.designSystem.components.modalsAndOverlays.NimbatDialog
import com.eeseka.nimbat.core.designSystem.components.util.LocalHapticsEnabled
import com.eeseka.nimbat.core.designSystem.theme.ApplyNativeTheme
import com.eeseka.nimbat.core.designSystem.theme.NimbatTheme
import com.eeseka.nimbat.core.domain.settings.AppTheme
import com.eeseka.nimbat.mainShell.presentation.navigation.MainShellGraphRoutes
import com.eeseka.nimbat.navigation.NavigationRoot
import com.eeseka.nimbat.onboarding.presentation.navigation.OnboardingGraphRoutes
import nimbat.shared.generated.resources.Res
import nimbat.shared.generated.resources.headphones_message
import nimbat.shared.generated.resources.headphones_title
import nimbat.shared.generated.resources.ok
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App(
    onOnboardingChecked: () -> Unit = {},
    viewModel: MainViewModel = koinViewModel()
) {
    val navController = rememberNavController()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isDarkTheme = when (state.theme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }

    LaunchedEffect(state.isCheckingOnboarding) {
        if (!state.isCheckingOnboarding) {
            onOnboardingChecked()
        }
    }

    ApplyNativeTheme(theme = state.theme)

    NimbatTheme(darkTheme = isDarkTheme, pureBlack = state.isPureBlackEnabled) {
        CompositionLocalProvider(LocalHapticsEnabled provides state.areHapticsEnabled) {
            if (!state.isCheckingOnboarding) {
                val startDestination = if (state.hasSeenOnboarding) {
                    MainShellGraphRoutes.Graph
                } else {
                    OnboardingGraphRoutes.Graph
                }

                NavigationRoot(
                    navController = navController,
                    startDestination = startDestination
                )
            }

            if (state.isHeadphonesWarningVisible) {
                NimbatDialog(
                    onDismissRequest = { viewModel.onAction(MainAction.OnHeadphonesWarningDismissed) },
                    title = stringResource(Res.string.headphones_title),
                    message = stringResource(Res.string.headphones_message),
                    confirmText = stringResource(Res.string.ok),
                    onConfirm = {}
                )
            }
        }
    }
}
