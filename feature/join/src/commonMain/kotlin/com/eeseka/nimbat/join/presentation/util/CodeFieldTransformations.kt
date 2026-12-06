package com.eeseka.nimbat.join.presentation.util

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.then
import com.eeseka.nimbat.core.domain.pairing.PairingConstants.CODE_LENGTH

val codeInput = InputTransformation { keepDigitsOnly() }
    .then(InputTransformation.maxLengthTrim(CODE_LENGTH))

val codeOutput = OutputTransformation { spaceDigits() }

private fun TextFieldBuffer.keepDigitsOnly() {
    val original = asCharSequence().toString()
    val digitsOnly = original.filter { it.isDigit() }
    if (digitsOnly != original) replace(0, length, digitsOnly)
}

private fun TextFieldBuffer.spaceDigits() {
    for (insertAt in length - 1 downTo 1) {
        replace(insertAt, insertAt, " ")
    }
}
