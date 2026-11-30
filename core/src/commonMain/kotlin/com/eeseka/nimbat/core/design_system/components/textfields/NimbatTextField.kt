package com.eeseka.nimbat.core.design_system.components.textfields

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Laptop
import com.composables.icons.lucide.Lucide
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme

@Composable
fun NimbatTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    errorMessage: String? = null,
    helperText: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = 5,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge
) {
    val isError = errorMessage != null
    val scheme = MaterialTheme.colorScheme

    val fieldInputTransformation = remember(singleLine, inputTransformation) {
        when {
            !singleLine -> inputTransformation
            inputTransformation == null -> SingleLineInputTransformation
            else -> SingleLineInputTransformation.then(inputTransformation)
        }
    }

    NimbatTextFieldLayout(
        title = label,
        errorMessage = errorMessage,
        helperText = helperText,
        enabled = enabled,
        modifier = modifier
    ) { styleModifier, interactionSource ->

        BasicTextField(
            state = state,
            enabled = enabled,
            lineLimits = if (singleLine) {
                TextFieldLineLimits.SingleLine
            } else {
                TextFieldLineLimits.MultiLine(maxHeightInLines = maxLines)
            },
            textStyle = textStyle.copy(
                color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.5f)
            ),
            keyboardOptions = keyboardOptions,
            inputTransformation = fieldInputTransformation,
            outputTransformation = outputTransformation,
            cursorBrush = SolidColor(if (isError) scheme.error else scheme.primary),
            interactionSource = interactionSource,
            modifier = styleModifier,
            decorator = { innerBox ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (state.text.isEmpty() && placeholder != null) {
                            NimbatText(
                                text = placeholder,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                                style = textStyle,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        innerBox()
                    }

                    if (trailingIcon != null) {
                        Spacer(modifier = Modifier.width(12.dp))
                        trailingIcon()
                    }
                }
            }
        )
    }
}

@PreviewLightDark
@Composable
private fun NimbatTextFieldPreview() {
    NimbatTheme {
        NimbatTextField(
            state = TextFieldState("Living room laptop"),
            label = "Device name",
            leadingIcon = {
                Icon(
                    imageVector = Lucide.Laptop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )
    }
}

@PreviewLightDark
@Composable
private fun NimbatErrorTextFieldPreview() {
    NimbatTheme {
        NimbatTextField(
            state = TextFieldState(""),
            label = "Device name",
            leadingIcon = {
                Icon(
                    imageVector = Lucide.Laptop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            errorMessage = "Give this device a name"
        )
    }
}
