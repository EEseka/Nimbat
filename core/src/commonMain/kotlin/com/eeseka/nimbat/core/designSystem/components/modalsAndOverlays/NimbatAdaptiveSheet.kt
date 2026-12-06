package com.eeseka.nimbat.core.designSystem.components.modalsAndOverlays

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.eeseka.nimbat.core.domain.util.PlatformUtils
import com.eeseka.nimbat.core.presentation.util.currentDeviceConfiguration
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NimbatAdaptiveSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    skipBottomSheetPartiallyExpanded: Boolean = true,
    isDismissibleByGesture: Boolean = true,
    initialFocusRequester: FocusRequester? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val configuration = currentDeviceConfiguration()
    val focusRequester = initialFocusRequester?.takeUnless { PlatformUtils.isWeb() && !PlatformUtils.isComputer() }

    if (configuration.isMobile) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = if (skipBottomSheetPartiallyExpanded) {
                setOf(SheetValue.Hidden, SheetValue.Expanded)
            } else {
                setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded)
            }
        )

        if (focusRequester != null) {
            LaunchedEffect(sheetState, focusRequester) {
                snapshotFlow { sheetState.currentValue }.first { it != SheetValue.Hidden }
                focusRequester.requestFocus()
            }
        }

        NimbatBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            modifier = modifier,
            isDismissibleByGesture = isDismissibleByGesture
        ) {
            // The sheet can hand its content an unbounded height, which crashes any scroller inside; the weight bounds it
            Column(
                modifier = Modifier.weight(1f, fill = false),
                content = content
            )
        }
    } else {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                dismissOnBackPress = isDismissibleByGesture,
                dismissOnClickOutside = isDismissibleByGesture
            )
        ) {
            if (focusRequester != null) {
                LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
            }

            Box(
                modifier = modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    content()
                }
            }
        }
    }
}
