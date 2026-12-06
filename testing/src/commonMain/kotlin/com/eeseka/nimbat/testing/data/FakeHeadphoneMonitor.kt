package com.eeseka.nimbat.testing.data

import com.eeseka.nimbat.core.domain.audio.HeadphoneMonitor
import kotlinx.coroutines.flow.MutableStateFlow

class FakeHeadphoneMonitor : HeadphoneMonitor {
    override val isConnected = MutableStateFlow(false)
}
