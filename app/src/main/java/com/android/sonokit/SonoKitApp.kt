package com.android.sonokit

import android.app.Application
import com.android.sonokit.notifications.SonoKitNotifications
import com.android.sonokit.runtime.SonoKitRuntime

class SonoKitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SonoKitNotifications.ensureChannel(this)
        val runtime = SonoKitRuntime.getInstance(this)
        runtime.ensureBackgroundServiceRunning()
    }
}
