package com.android.sonokit.service

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.TileService
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.AppleAirPodsDriver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

data class AirPodsQsSnapshot(
    val isConnected: Boolean = false,
    val deviceName: String = "AirPods",
    val ancMode: AncMode = AncMode.OFF,
    val supportsAnc: Boolean = false,
    val supportsAdaptive: Boolean = false,
    val allowOffMode: Boolean = true
)

/**
 * Process-level bridge between the active [AppleAirPodsDriver] and [AirPodsQsTileService]
 * so the Android Quick Settings Tile displays live ANC state and cycles modes seamlessly.
 */
object AirPodsQsStateBridge {
    @Volatile
    private var activeDriverRef: WeakReference<AppleAirPodsDriver>? = null

    private val _snapshot = MutableStateFlow(AirPodsQsSnapshot())
    val snapshot: StateFlow<AirPodsQsSnapshot> = _snapshot.asStateFlow()

    fun updateDriverState(
        driver: AppleAirPodsDriver,
        context: Context,
        isConnected: Boolean,
        deviceName: String,
        ancMode: AncMode,
        supportsAnc: Boolean,
        supportsAdaptive: Boolean,
        allowOffMode: Boolean
    ) {
        if (isConnected) {
            activeDriverRef = WeakReference(driver)
        } else if (activeDriverRef?.get() === driver) {
            activeDriverRef = null
        }

        _snapshot.value = AirPodsQsSnapshot(
            isConnected = isConnected,
            deviceName = deviceName,
            ancMode = ancMode,
            supportsAnc = supportsAnc,
            supportsAdaptive = supportsAdaptive,
            allowOffMode = allowOffMode
        )
        requestTileRefresh(context)
    }

    fun getActiveDriver(): AppleAirPodsDriver? = activeDriverRef?.get()

    fun requestTileRefresh(context: Context) {
        try {
            TileService.requestListeningState(
                context.applicationContext,
                ComponentName(context.applicationContext, AirPodsQsTileService::class.java)
            )
        } catch (_: Throwable) {
            // Safe no-op in Robolectric / unit-test environments
        }
    }
}
