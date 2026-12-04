package com.eeseka.nimbat.lab.presentation.lesson

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatIconButton
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatScaffold
import com.eeseka.nimbat.core.design_system.components.navigation.NimbatIosBarButtonItem
import com.eeseka.nimbat.core.design_system.components.navigation.NimbatTopAppBar
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.util.currentDeviceConfiguration
import com.eeseka.nimbat.lab.presentation.lesson.components.LessonSlides
import com.eeseka.nimbat.lab.presentation.mappers.getTitle
import com.eeseka.nimbat.lab.presentation.model.Lesson
import kotlinx.collections.immutable.persistentListOf
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.back
import org.jetbrains.compose.resources.stringResource

@Composable
fun LessonScreen(
    lesson: Lesson,
    navigateBack: () -> Unit,
    onNextLessonClick: (Lesson) -> Unit
) {
    val config = currentDeviceConfiguration()
    val hapticFeedback = rememberAppHaptic()

    NimbatScaffold(
        topBar = {
            val backLabel = stringResource(Res.string.back)

            NimbatTopAppBar(
                title = lesson.getTitle(),
                navigationIcon = {
                    NimbatIconButton(
                        onClick = {
                            hapticFeedback(AppHaptic.ImpactLight)
                            navigateBack()
                        }
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronLeft,
                            contentDescription = backLabel
                        )
                    }
                },
                iosLeadingItems = persistentListOf(
                    NimbatIosBarButtonItem(
                        sfSymbol = "chevron.left",
                        onClick = {
                            hapticFeedback(AppHaptic.ImpactLight)
                            navigateBack()
                        }
                    )
                )
            )
        }
    ) { scaffoldPadding ->
        val topInset = scaffoldPadding.calculateTopPadding() + 16.dp
        val bottomInset = scaffoldPadding.calculateBottomPadding() + 24.dp

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LessonSlides(
                lesson = lesson,
                configuration = config,
                topInset = topInset,
                bottomInset = bottomInset,
                onNextLessonClick = onNextLessonClick,
                onDoneClick = navigateBack
            )
        }
    }
}

@PreviewLightDark
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800)
@Composable
private fun LessonScreenPreview() {
    NimbatTheme {
        LessonScreen(
            lesson = Lesson.ECHOES_CHANGE_PITCH,
            navigateBack = {},
            onNextLessonClick = {}
        )
    }
}
