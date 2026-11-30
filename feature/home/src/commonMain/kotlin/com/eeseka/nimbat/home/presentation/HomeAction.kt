package com.eeseka.nimbat.home.presentation

sealed interface HomeAction {
    data object OnRunSoundCheckClick : HomeAction
    data object OnOpenedWithCode : HomeAction
    data object OnJoinClick : HomeAction
    data object OnJoinSheetDismissed : HomeAction
}
