package com.eeseka.nimbat.lab.presentation.lab

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatScaffold
import com.eeseka.nimbat.core.design_system.components.navigation.NimbatTopAppBar
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.util.currentDeviceConfiguration
import com.eeseka.nimbat.lab.presentation.lab.components.LabContent
import com.eeseka.nimbat.lab.presentation.model.LabTool
import com.eeseka.nimbat.lab.presentation.model.Lesson
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.lab
import org.jetbrains.compose.resources.stringResource

@Composable
fun LabScreen(
    mainShellPadding: PaddingValues,
    onToolClick: (LabTool) -> Unit,
    onLessonClick: (Lesson) -> Unit
) {
    val config = currentDeviceConfiguration()

    NimbatScaffold(
        topBar = {
            NimbatTopAppBar(title = stringResource(Res.string.lab))
        }
    ) { scaffoldPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LabContent(
                configuration = config,
                topInset = scaffoldPadding.calculateTopPadding() + 16.dp,
                bottomInset = mainShellPadding.calculateBottomPadding() + 24.dp,
                onToolClick = onToolClick,
                onLessonClick = onLessonClick
            )
        }
    }
}

@PreviewLightDark
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800)
@Composable
private fun LabScreenPreview() {
    NimbatTheme {
        LabScreen(
            mainShellPadding = PaddingValues(0.dp),
            onToolClick = {},
            onLessonClick = {}
        )
    }
}
