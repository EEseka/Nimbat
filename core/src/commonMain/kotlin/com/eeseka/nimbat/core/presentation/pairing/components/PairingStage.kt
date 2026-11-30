package com.eeseka.nimbat.core.presentation.pairing.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eeseka.nimbat.core.design_system.components.illustrations.drawDevice
import com.eeseka.nimbat.core.design_system.components.illustrations.drawPhone
import com.eeseka.nimbat.core.design_system.components.illustrations.drawWave
import com.eeseka.nimbat.core.design_system.components.illustrations.rememberLoopProgress
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.util.currentDeviceConfiguration

private const val WAVE_COUNT = 3

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PairingStage(
    isSending: Boolean,
    isOtherSending: Boolean,
    isOtherReached: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val configuration = currentDeviceConfiguration()
    val backdropShape = MaterialShapes.Cookie12Sided.toShape()
    val turn by rememberLoopProgress(durationMillis = 40_000, label = "pairing_stage")
    val pulse by rememberLoopProgress(durationMillis = 2_400, label = "pairing_stage_waves")
    val otherColor by animateColorAsState(
        targetValue = if (isOtherReached) scheme.tertiary else scheme.outline,
        label = "pairing_other_color"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = turn * 360f }
                .clip(backdropShape)
                .background(scheme.primaryContainer.copy(alpha = 0.22f))
        )

        Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            val side = size.minDimension
            val deviceHeight = side * 0.34f
            val ours = Offset(side * 0.27f, size.height / 2)
            val theirs = Offset(side * 0.8f, size.height / 2)
            val strokeWidth = 3.dp.toPx()

            repeat(WAVE_COUNT) { i ->
                val progress = (pulse + i.toFloat() / WAVE_COUNT) % 1f
                val radius = side * (0.14f + progress * 0.2f)
                if (isSending) {
                    drawWave(
                        center = ours,
                        radius = radius,
                        facingDegrees = 0f,
                        color = scheme.tertiary.copy(alpha = 1f - progress),
                        strokeWidth = strokeWidth,
                        sweepDegrees = 64f
                    )
                }
                if (isOtherSending) {
                    drawWave(
                        center = theirs,
                        radius = radius,
                        facingDegrees = 180f,
                        color = scheme.secondary.copy(alpha = 1f - progress),
                        strokeWidth = strokeWidth,
                        sweepDegrees = 64f
                    )
                }
            }

            drawDevice(configuration, ours, deviceHeight, body = scheme.primary, screen = scheme.surface)
            drawPhone(theirs, deviceHeight, body = otherColor, screen = scheme.surface)
        }
    }
}

@PreviewLightDark
@Composable
private fun PairingStagePreview() {
    NimbatTheme {
        PairingStage(
            isSending = false,
            isOtherSending = true,
            isOtherReached = true,
            modifier = Modifier.size(160.dp)
        )
    }
}
