package com.eeseka.nimbat.wave.presentation.util

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/** Moves to [page] when the ViewModel changes it, and reports where a swipe settles through [onPageSettled]. */
@Composable
fun rememberSyncedPagerState(
    page: Int,
    pageCount: Int,
    onPageSettled: (Int) -> Unit
): PagerState {
    val pagerState = rememberPagerState(initialPage = page) { pageCount }
    val currentOnPageSettled by rememberUpdatedState(onPageSettled)

    LaunchedEffect(page) {
        if (pagerState.currentPage != page) pagerState.animateScrollToPage(page)
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { currentOnPageSettled(it) }
    }

    return pagerState
}
