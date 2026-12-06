@file:OptIn(ExperimentalWasmJsInterop::class)

package com.eeseka.nimbat.core.presentation.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.await
import kotlin.js.Promise

actual class PermissionController {

    /** Web pages can't open the browser's settings; the person changes it from the address bar's site menu. */
    actual val canOpenAppSettings = false

    actual suspend fun requestPermission(permission: Permission): PermissionState {
        if (getPermissionState(permission) == PermissionState.GRANTED) return PermissionState.GRANTED
        if (askForMicrophone().await<JsBoolean>().toBoolean()) return PermissionState.GRANTED
        // A blocked site stays blocked until it's changed in the browser's site settings
        return if (getPermissionState(permission) == PermissionState.PERMANENTLY_DENIED) PermissionState.PERMANENTLY_DENIED
        else PermissionState.DENIED
    }

    actual suspend fun getPermissionState(permission: Permission): PermissionState =
        when (queryMicrophonePermission().await<JsString>().toString()) {
            "granted" -> PermissionState.GRANTED
            "denied" -> PermissionState.PERMANENTLY_DENIED
            else -> PermissionState.NOT_DETERMINED
        }

    actual fun openAppSettings() = Unit
}

@Composable
actual fun rememberPermissionController(): PermissionController = remember { PermissionController() }

private fun queryMicrophonePermission(): Promise<JsString> = js(
    """{
        try {
            return navigator.permissions.query({ name: 'microphone' }).then((status) => status.state, () => 'prompt');
        } catch (error) {
            return Promise.resolve('prompt');
        }
    }"""
)

private fun askForMicrophone(): Promise<JsBoolean> = js(
    "navigator.mediaDevices.getUserMedia({ audio: true }).then((stream) => { stream.getTracks().forEach((track) => track.stop()); return true; }, () => false)"
)
