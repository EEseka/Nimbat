package com.eeseka.nimbat

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.eeseka.nimbat.core.designSystem.components.modalsAndOverlays.NimbatFlashMessageHost
import com.eeseka.nimbat.core.designSystem.components.modalsAndOverlays.NimbatFlashType
import com.eeseka.nimbat.core.designSystem.components.modalsAndOverlays.showFlashMessage
import com.eeseka.nimbat.core.designSystem.components.util.LocalHapticsEnabled
import com.eeseka.nimbat.core.designSystem.theme.ApplyNativeTheme
import com.eeseka.nimbat.core.designSystem.theme.NimbatTheme
import com.eeseka.nimbat.core.domain.settings.AppTheme
import com.eeseka.nimbat.core.presentation.util.ObserveAsEvents
import com.eeseka.nimbat.mainShell.presentation.navigation.MainShellGraphRoutes
import com.eeseka.nimbat.navigation.NavigationRoot
import com.eeseka.nimbat.onboarding.presentation.navigation.OnboardingGraphRoutes
import nimbat.shared.generated.resources.Res
import nimbat.shared.generated.resources.headphones_connected
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App(
    onOnboardingChecked: () -> Unit = {},
    viewModel: MainViewModel = koinViewModel()
) {
    val navController = rememberNavController()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val flashHostState = remember { SnackbarHostState() }
    val headphonesMessage = stringResource(Res.string.headphones_connected)

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            MainEvent.HeadphonesConnected -> flashHostState.showFlashMessage(
                message = headphonesMessage,
                type = NimbatFlashType.Warning,
                duration = SnackbarDuration.Long
            )
        }
    }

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
            Box(modifier = Modifier.fillMaxSize()) {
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

                NimbatFlashMessageHost(
                    hostState = flashHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                )
            }
        }
    }
}
