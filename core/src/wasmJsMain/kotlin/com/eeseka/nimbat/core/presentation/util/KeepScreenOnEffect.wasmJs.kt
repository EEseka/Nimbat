@file:OptIn(ExperimentalWasmJsInterop::class)

package com.eeseka.nimbat.core.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Composable
actual fun KeepScreenOnEffect() {
    DisposableEffect(Unit) {
        val wakeLock = holdScreenWakeLock()
        onDispose { letScreenSleep(wakeLock) }
    }
}

// Safari on iPhone only keeps the screen on if asked during a tap, so each tap asks again until one works
private fun holdScreenWakeLock(): JsAny = js(
    """(() => {
        const holder = { lock: null, isHeld: true };
        holder.request = () => {
            if (!holder.isHeld || holder.lock || document.visibilityState !== 'visible' || !navigator.wakeLock) return;
            navigator.wakeLock.request('screen')
                .then((lock) => {
                    if (!holder.isHeld) { lock.release(); return; }
                    holder.lock = lock;
                    lock.addEventListener('release', () => { holder.lock = null; });
                })
                .catch(() => {});
        };
        document.addEventListener('visibilitychange', holder.request);
        document.addEventListener('pointerup', holder.request, true);
        holder.request();
        return holder;
    })()"""
)

private fun letScreenSleep(holder: JsAny): Unit = js(
    """{
        holder.isHeld = false;
        document.removeEventListener('visibilitychange', holder.request);
        document.removeEventListener('pointerup', holder.request, true);
        if (holder.lock) holder.lock.release();
    }"""
)
