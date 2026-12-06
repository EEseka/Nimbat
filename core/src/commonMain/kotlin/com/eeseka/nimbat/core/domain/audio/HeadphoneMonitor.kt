package com.eeseka.nimbat.core.domain.audio

import kotlinx.coroutines.flow.Flow

interface HeadphoneMonitor {
    /** Whether wired or Bluetooth earphones seem connected; web and desktop can only guess from device names. */
    val isConnected: Flow<Boolean>
}
