package com.eeseka.nimbat.join.presentation.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatTextField
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.eeseka.nimbat.core.presentation.util.FocusOnOpenEffect
import com.eeseka.nimbat.join.presentation.util.codeInput
import com.eeseka.nimbat.join.presentation.util.codeOutput
import nimbat.feature.join.generated.resources.Res
import nimbat.feature.join.generated.resources.code
import nimbat.feature.join.generated.resources.code_placeholder
import org.jetbrains.compose.resources.stringResource

@Composable
fun CodeField(
    state: TextFieldState,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val codeLabel = stringResource(Res.string.code)

    FocusOnOpenEffect(focusRequester)

    NimbatTextField(
        state = state,
        placeholder = stringResource(Res.string.code_placeholder),
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        inputTransformation = codeInput,
        outputTransformation = codeOutput,
        textStyle = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        ),
        modifier = modifier
            .focusRequester(focusRequester)
            .semantics { contentDescription = codeLabel }
    )
}

@PreviewLightDark
@Composable
private fun CodeFieldPreview() {
    NimbatTheme {
        CodeField(state = TextFieldState("48"), enabled = true)
    }
}
