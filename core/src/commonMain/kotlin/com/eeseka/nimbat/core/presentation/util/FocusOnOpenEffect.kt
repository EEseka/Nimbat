package com.eeseka.nimbat.core.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import com.eeseka.nimbat.core.domain.util.PlatformUtils
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun FocusOnOpenEffect(focusRequester: FocusRequester) {
    LaunchedEffect(focusRequester) {
        if (PlatformUtils.isWeb() && !PlatformUtils.isComputer()) return@LaunchedEffect
        delay(100.milliseconds)
        focusRequester.requestFocus()
    }
}
