package com.eeseka.nimbat.lab.presentation.lab.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.layouts.NimbatCard
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.components.util.cardEntrance
import com.eeseka.nimbat.core.design_system.components.util.rememberCardEntrance
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.lab.presentation.mappers.getAccentColor
import com.eeseka.nimbat.lab.presentation.mappers.getIcon
import com.eeseka.nimbat.lab.presentation.mappers.getOnAccentColor
import com.eeseka.nimbat.lab.presentation.mappers.getSummary
import com.eeseka.nimbat.lab.presentation.mappers.getTitle
import com.eeseka.nimbat.lab.presentation.model.Lesson

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LessonCard(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    playEntrance: Boolean = false,
    enterDelayMillis: Long = 0L
) {
    val entrance = rememberCardEntrance(playEntrance = playEntrance, delayMillis = enterDelayMillis)

    NimbatCard(
        onClick = onClick,
        modifier = modifier.cardEntrance { entrance.value }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(lesson.getAccentColor()),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = lesson.getIcon(),
                    contentDescription = null,
                    tint = lesson.getOnAccentColor(),
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NimbatText(
                    text = lesson.getTitle(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                NimbatText(
                    text = lesson.getSummary(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun LessonCardPreview() {
    NimbatTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LessonCard(lesson = Lesson.TOO_HIGH_TO_HEAR, onClick = {})
            LessonCard(lesson = Lesson.ECHOES_CHANGE_PITCH, onClick = {})
        }
    }
}
