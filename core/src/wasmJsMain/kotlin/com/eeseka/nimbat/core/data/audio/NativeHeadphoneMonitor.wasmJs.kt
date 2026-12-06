@file:OptIn(ExperimentalWasmJsInterop::class)

package com.eeseka.nimbat.core.data.audio

import com.eeseka.nimbat.core.domain.audio.HeadphoneMonitor
import kotlinx.coroutines.await
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.js.Promise
import kotlin.time.Duration.Companion.seconds

actual class NativeHeadphoneMonitor : HeadphoneMonitor {
    private companion object {
        val CHECK_EVERY = 3.seconds
    }

    // Device names only appear once the mic is allowed, which no event announces
    actual override val isConnected: Flow<Boolean> = flow {
        while (true) {
            emit(defaultDeviceIsHeadphones(HEADPHONE_NAME_PATTERN).await<JsBoolean>().toBoolean())
            delay(CHECK_EVERY)
        }
    }
}

// Chrome names the default "Default - …"; other browsers list it first
private fun defaultDeviceIsHeadphones(pattern: String): Promise<JsBoolean> = js(
    """{
        if (!navigator.mediaDevices || !navigator.mediaDevices.enumerateDevices) return Promise.resolve(false);
        const name = new RegExp(pattern, 'i');
        return navigator.mediaDevices.enumerateDevices().then((devices) => {
            const inputs = devices.filter((device) => device.kind === 'audioinput');
            const outputs = devices.filter((device) => device.kind === 'audiooutput');
            const defaults = [
                inputs.find((device) => device.deviceId === 'default') || inputs[0],
                outputs.find((device) => device.deviceId === 'default') || outputs[0]
            ];
            return defaults.some((device) => device && name.test(device.label));
        }).catch(() => false);
    }"""
)
