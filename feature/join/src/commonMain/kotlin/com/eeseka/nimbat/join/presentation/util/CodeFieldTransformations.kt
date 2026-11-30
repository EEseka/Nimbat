package com.eeseka.nimbat.join.presentation.util

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import com.eeseka.nimbat.core.domain.pairing.PairingConstants.CODE_LENGTH

val codeInput = InputTransformation { keepDigitsOnly() }
    .then(InputTransformation.maxLength(CODE_LENGTH))

private fun TextFieldBuffer.keepDigitsOnly() {
    val original = asCharSequence().toString()
    val digitsOnly = original.filter { it.isDigit() }
    if (digitsOnly != original) replace(0, length, digitsOnly)
}
