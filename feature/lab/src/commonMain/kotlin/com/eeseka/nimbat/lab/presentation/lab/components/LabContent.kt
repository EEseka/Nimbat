package com.eeseka.nimbat.lab.presentation.lab.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.lab.presentation.model.LabTool
import com.eeseka.nimbat.lab.presentation.model.Lesson
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.lessons
import nimbat.feature.lab.generated.resources.tools
import org.jetbrains.compose.resources.stringResource

private const val ENTER_STAGGER_MILLIS = 50L

@Composable
fun LabContent(
    configuration: DeviceConfiguration,
    topInset: Dp,
    bottomInset: Dp,
    onToolClick: (LabTool) -> Unit,
    onLessonClick: (Lesson) -> Unit,
    modifier: Modifier = Modifier
) {
    val lessonColumns = if (configuration.isMobile && configuration != DeviceConfiguration.MOBILE_LANDSCAPE) 1 else 2
    val horizontalPadding = if (configuration.isMobile) 16.dp else 24.dp

    var hasPlayedEntrance by rememberSaveable { mutableStateOf(false) }
    val playEntrance = remember { !hasPlayedEntrance }
    LaunchedEffect(Unit) { hasPlayedEntrance = true }

    Column(
        modifier = modifier
            .widthIn(max = 1080.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                top = topInset,
                bottom = bottomInset,
                start = horizontalPadding,
                end = horizontalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(text = stringResource(Res.string.tools))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LabTool.entries.forEachIndexed { index, tool ->
                    ToolCard(
                        tool = tool,
                        onClick = { onToolClick(tool) },
                        playEntrance = playEntrance,
                        enterDelayMillis = index * ENTER_STAGGER_MILLIS,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(text = stringResource(Res.string.lessons))

            Lesson.entries.chunked(lessonColumns).forEachIndexed { rowIndex, rowLessons ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowLessons.forEachIndexed { index, lesson ->
                        val enterIndex = LabTool.entries.size + rowIndex * lessonColumns + index

                        LessonCard(
                            lesson = lesson,
                            onClick = { onLessonClick(lesson) },
                            playEntrance = playEntrance,
                            enterDelayMillis = enterIndex * ENTER_STAGGER_MILLIS,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    NimbatText(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 4.dp)
    )
}
