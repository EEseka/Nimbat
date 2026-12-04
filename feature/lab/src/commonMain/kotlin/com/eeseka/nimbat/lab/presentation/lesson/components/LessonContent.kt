package com.eeseka.nimbat.lab.presentation.lesson.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButton
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatButtonStyle
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatTonalIconButton
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.AppHaptic
import com.eeseka.nimbat.core.design_system.components.util.pageDepth
import com.eeseka.nimbat.core.design_system.components.util.rememberAppHaptic
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.util.DeviceConfiguration
import com.eeseka.nimbat.lab.presentation.mappers.getAccentColor
import com.eeseka.nimbat.lab.presentation.mappers.getOnAccentColor
import com.eeseka.nimbat.lab.presentation.mappers.getSections
import com.eeseka.nimbat.lab.presentation.mappers.getTitle
import com.eeseka.nimbat.lab.presentation.model.Lesson
import com.eeseka.nimbat.lab.presentation.model.LessonSection
import kotlinx.coroutines.launch
import nimbat.feature.lab.generated.resources.Res
import nimbat.feature.lab.generated.resources.done
import nimbat.feature.lab.generated.resources.next
import nimbat.feature.lab.generated.resources.next_lesson
import nimbat.feature.lab.generated.resources.previous
import nimbat.feature.lab.generated.resources.slide_count
import org.jetbrains.compose.resources.stringResource

@Composable
fun LessonSlides(
    lesson: Lesson,
    configuration: DeviceConfiguration,
    topInset: Dp,
    bottomInset: Dp,
    onNextLessonClick: (Lesson) -> Unit,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompactHeight = configuration == DeviceConfiguration.MOBILE_LANDSCAPE
    val sections = lesson.getSections()
    val pagerState = rememberPagerState { sections.size }

    Column(
        modifier = modifier
            .widthIn(max = if (isCompactHeight) Dp.Unspecified else 640.dp)
            .fillMaxSize()
            .padding(top = topInset, bottom = bottomInset)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 24.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { page ->
            LessonSlideCard(
                lesson = lesson,
                section = sections[page],
                configuration = configuration,
                count = stringResource(Res.string.slide_count, page + 1, sections.size),
                isCompactHeight = isCompactHeight,
                modifier = Modifier
                    .fillMaxSize()
                    .pageDepth(pagerState, page)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        SlideControls(
            lesson = lesson,
            page = pagerState.currentPage,
            pageCount = sections.size,
            onPageClick = { pagerState.animateScrollToPage(it) },
            onNextLessonClick = onNextLessonClick,
            onDoneClick = onDoneClick,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun LessonSlideCard(
    lesson: Lesson,
    section: LessonSection,
    configuration: DeviceConfiguration,
    count: String,
    isCompactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = lesson.getAccentColor()
    val onAccent = lesson.getOnAccentColor()

    NimbatCard(
        containerColor = accent,
        contentColor = onAccent,
        modifier = modifier
    ) {
        if (isCompactHeight) {
            Row(modifier = Modifier.fillMaxSize()) {
                LessonDiagram(
                    lesson = lesson,
                    configuration = configuration,
                    color = onAccent,
                    screenColor = accent,
                    modifier = Modifier
                        .weight(0.8f)
                        .fillMaxHeight()
                        .padding(24.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                ) {
                    SlideCount(count = count, color = onAccent, modifier = Modifier.align(Alignment.End))
                    SlideWords(section = section, color = onAccent)
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val diagramHeight = (maxHeight * 0.45f).coerceIn(112.dp, 280.dp)

                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    SlideCount(count = count, color = onAccent, modifier = Modifier.align(Alignment.End))
                    LessonDiagram(
                        lesson = lesson,
                        configuration = configuration,
                        color = onAccent,
                        screenColor = accent,
                        modifier = Modifier
                            .height(diagramHeight)
                            .fillMaxWidth()
                    )
                    SlideWords(section = section, color = onAccent)
                }
            }
        }
    }
}

@Composable
private fun SlideCount(count: String, color: Color, modifier: Modifier = Modifier) {
    NimbatText(
        text = count,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = modifier
    )
}

@Composable
private fun SlideWords(section: LessonSection, color: Color) {
    Column {
        NimbatText(
            text = section.heading.asString(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )

        Spacer(modifier = Modifier.height(8.dp))

        NimbatText(
            text = section.body.asString(),
            style = MaterialTheme.typography.bodyLarge,
            color = color
        )
    }
}

@Composable
private fun SlideControls(
    lesson: Lesson,
    page: Int,
    pageCount: Int,
    onPageClick: suspend (Int) -> Unit,
    onNextLessonClick: (Lesson) -> Unit,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = rememberAppHaptic()
    val scope = rememberCoroutineScope()
    val isLastPage = page == pageCount - 1
    val nextLesson = Lesson.entries.getOrNull(lesson.ordinal + 1)

    val nextText = when {
        !isLastPage -> stringResource(Res.string.next)
        nextLesson != null -> stringResource(Res.string.next_lesson, nextLesson.getTitle())
        else -> stringResource(Res.string.done)
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NimbatTonalIconButton(
            onClick = {
                hapticFeedback(AppHaptic.ImpactLight)
                scope.launch { onPageClick(page - 1) }
            },
            enabled = page > 0
        ) {
            Icon(
                imageVector = Lucide.ChevronLeft,
                contentDescription = stringResource(Res.string.previous)
            )
        }
        NimbatButton(
            text = nextText,
            onClick = {
                hapticFeedback(AppHaptic.ImpactLight)
                when {
                    !isLastPage -> scope.launch { onPageClick(page + 1) }
                    nextLesson != null -> onNextLessonClick(nextLesson)
                    else -> onDoneClick()
                }
            },
            style = NimbatButtonStyle.CONTRAST_PRIMARY,
            modifier = Modifier.weight(1f)
        )
    }
}

@PreviewLightDark
@Composable
private fun LessonSlidesPreview() {
    NimbatTheme {
        LessonSlides(
            lesson = Lesson.ECHOES_CHANGE_PITCH,
            configuration = DeviceConfiguration.MOBILE_PORTRAIT,
            topInset = 16.dp,
            bottomInset = 16.dp,
            onNextLessonClick = {},
            onDoneClick = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background)
        )
    }
}
