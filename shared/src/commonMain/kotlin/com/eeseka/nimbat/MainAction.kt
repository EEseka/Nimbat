package com.eeseka.nimbat

sealed interface MainAction {
    data object OnHeadphonesWarningDismissed : MainAction
}
