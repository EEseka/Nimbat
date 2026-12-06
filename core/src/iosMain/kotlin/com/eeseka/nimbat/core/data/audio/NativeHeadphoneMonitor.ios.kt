package com.eeseka.nimbat.core.data.audio

import com.eeseka.nimbat.core.domain.audio.HeadphoneMonitor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionPortBluetoothA2DP
import platform.AVFAudio.AVAudioSessionPortBluetoothHFP
import platform.AVFAudio.AVAudioSessionPortBluetoothLE
import platform.AVFAudio.AVAudioSessionPortDescription
import platform.AVFAudio.AVAudioSessionPortHeadphones
import platform.AVFAudio.AVAudioSessionPortHeadsetMic
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonNewDeviceAvailable
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.AVFAudio.availableInputs
import platform.AVFAudio.currentRoute
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber

actual class NativeHeadphoneMonitor : HeadphoneMonitor {
    private companion object {
        val HEADPHONE_PORTS = setOf(
            AVAudioSessionPortHeadphones,
            AVAudioSessionPortHeadsetMic,
            AVAudioSessionPortBluetoothA2DP,
            AVAudioSessionPortBluetoothHFP,
            AVAudioSessionPortBluetoothLE
        )
        val PLUG_REASONS = setOf(
            AVAudioSessionRouteChangeReasonNewDeviceAvailable,
            AVAudioSessionRouteChangeReasonOldDeviceUnavailable
        )
    }

    // Only plugging in or out counts: the speaker override also changes the route
    actual override val isConnected: Flow<Boolean> = callbackFlow {
        trySend(hasHeadphones())
        val center = NSNotificationCenter.defaultCenter
        val observer = center.addObserverForName(AVAudioSessionRouteChangeNotification, `object` = null, queue = null) {
            val reason = (it?.userInfo?.get(AVAudioSessionRouteChangeReasonKey) as? NSNumber)?.unsignedLongValue
            if (reason in PLUG_REASONS) trySend(hasHeadphones())
        }
        awaitClose { center.removeObserver(observer) }
    }

    /** A wired headset's mic stays available after the override sends sound to the speaker. */
    private fun hasHeadphones(): Boolean {
        val session = AVAudioSession.sharedInstance()
        val ports = buildList {
            addAll(session.currentRoute.outputs)
            addAll(session.currentRoute.inputs)
            addAll(session.availableInputs.orEmpty())
        }
        return ports.filterIsInstance<AVAudioSessionPortDescription>().any { it.portType in HEADPHONE_PORTS }
    }
}
