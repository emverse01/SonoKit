package com.android.sonokit.bluetooth

import android.os.Build
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Ensures HiddenApiBypass exemptions for Android Bluetooth internal APIs
 * are registered at most once per process in a thread-safe manner.
 */
object HiddenApiInit {
    private val exempted = AtomicBoolean(false)

    fun ensureBluetoothExempted() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        if (exempted.compareAndSet(false, true)) {
            try {
                HiddenApiBypass.addHiddenApiExemptions(
                    "Landroid/bluetooth/",
                    "Landroid/media/"
                )
            } catch (_: Throwable) {
                // Non-Android / unit-test JVM environments do not have libart hidden API checks
            }
        }
    }
}
