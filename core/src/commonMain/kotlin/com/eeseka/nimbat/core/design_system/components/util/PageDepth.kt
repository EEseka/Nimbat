package com.eeseka.nimbat.core.design_system.components.util

import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import kotlin.math.absoluteValue

fun Modifier.pageDepth(pagerState: PagerState, page: Int): Modifier = graphicsLayer {
    val distance = pagerState.getOffsetDistanceInPages(page).absoluteValue.coerceAtMost(1f)
    val scale = lerp(1f, 0.88f, distance)
    scaleX = scale
    scaleY = scale
    alpha = lerp(1f, 0.6f, distance)
}
