package com.eeseka.nimbat.core.data.audio

import com.eeseka.nimbat.core.domain.audio.HeadphoneMonitor
import kotlinx.coroutines.flow.Flow

expect class NativeHeadphoneMonitor : HeadphoneMonitor {
    override val isConnected: Flow<Boolean>
}

internal const val HEADPHONE_NAME_PATTERN = "^(?!.*earpiece).*(headphone|headset|earphone|earbud|airpods|buds|bluetooth|hands-free)"
