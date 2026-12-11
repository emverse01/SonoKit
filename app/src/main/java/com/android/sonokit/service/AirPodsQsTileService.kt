package com.android.sonokit.service

import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.android.sonokit.R
import com.android.sonokit.driver.AncMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android Quick Settings Tile that displays the active AirPods Listening Mode
 * and cycles through Off / Transparency / Adaptive / Noise Cancellation when tapped.
 */
class AirPodsQsTileService : TileService() {

    companion object {
        private const val TAG = "AirPodsQsTileService"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        collectorJob?.cancel()
        collectorJob = scope.launch {
            AirPodsQsStateBridge.snapshot.collect { snap ->
                updateTile(snap)
            }
        }
    }

    override fun onStopListening() {
        collectorJob?.cancel()
        collectorJob = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val snap = AirPodsQsStateBridge.snapshot.value
        val driver = AirPodsQsStateBridge.getActiveDriver()
        if (!snap.isConnected || !snap.supportsAnc || driver == null) {
            Log.d(TAG, "QS tile tapped while AirPods disconnected or ANC unsupported")
            updateTile(snap)
            return
        }

        val modes = buildList {
            if (snap.allowOffMode) add(AncMode.OFF)
            add(AncMode.TRANSPARENCY)
            if (snap.supportsAdaptive) add(AncMode.ADAPTIVE)
            add(AncMode.ANC)
        }
        val currentIdx = modes.indexOf(snap.ancMode)
        val nextMode = modes[(currentIdx + 1) % modes.size]

        scope.launch {
            driver.setAncMode(nextMode)
        }
    }

    private fun updateTile(snap: AirPodsQsSnapshot) {
        val tile = qsTile ?: return
        if (snap.isConnected && snap.supportsAnc) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = modeLabel(snap.ancMode)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = snap.deviceName.ifBlank { "AirPods" }
            }
        } else if (snap.isConnected) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = snap.deviceName.ifBlank { "AirPods" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "Connected"
            }
        } else {
            tile.state = Tile.STATE_UNAVAILABLE
            tile.label = "AirPods"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "Disconnected"
            }
        }
        try {
            tile.icon = Icon.createWithResource(this, R.drawable.ic_airpods_qs_tile)
        } catch (_: Throwable) {
        }
        try {
            tile.updateTile()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed updating QS tile: ${e.message}")
        }
    }

    private fun modeLabel(mode: AncMode): String = when (mode) {
        AncMode.OFF -> "Off"
        AncMode.TRANSPARENCY -> "Transparency"
        AncMode.ADAPTIVE -> "Adaptive"
        AncMode.ANC -> "Noise Cancellation"
    }

    override fun onDestroy() {
        collectorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
