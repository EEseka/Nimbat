package com.eeseka.nimbat

sealed interface MainEvent {
    data object HeadphonesConnected : MainEvent
}
