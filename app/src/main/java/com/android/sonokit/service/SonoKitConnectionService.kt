package com.android.sonokit.service

import android.Manifest
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.AppleAirPodsDriver
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.notifications.SonoKitNotifications
import com.android.sonokit.runtime.SonoKitRuntime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Persistent Foreground Service (type: connectedDevice) that keeps configured audio drivers,
 * BR/EDR L2CAP 0x1001 AAP channel, Conversation Awareness, Head Gestures, Voice Assistant stem
 * interception, and DynamicsProcessing DSP active even when the SonoKit UI is closed.
 */
class SonoKitConnectionService : Service() {

    companion object {
        private const val TAG = "SonoKitConnectionSvc"
        private const val NOTIFICATION_ID = 4102
        private const val ACTION_STOP = "com.android.sonokit.action.STOP_CONNECTION_SERVICE"

        fun start(context: Context) {
            if (!hasConnectedDevicePermission(context)) {
                Log.d(TAG, "Skipping foreground service start: Bluetooth runtime permission not granted")
                return
            }
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, SonoKitConnectionService::class.java)
            try {
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (e: Throwable) {
                Log.w(TAG, "Unable to start SonoKitConnectionService: ${e.message}")
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            try {
                appCtx.stopService(Intent(appCtx, SonoKitConnectionService::class.java))
            } catch (e: Throwable) {
                Log.w(TAG, "Unable to stop SonoKitConnectionService: ${e.message}")
            }
        }

        private fun hasConnectedDevicePermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.BLUETOOTH_SCAN
                ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null
    private var refreshLoopJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        SonoKitNotifications.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        if (!hasConnectedDevicePermission(this)) {
            Log.w(TAG, "BLUETOOTH_CONNECT/SCAN missing; stopping service")
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotif = SonoKitNotifications.buildStatusNotification(
            context = this,
            title = "SonoKit Audio Active",
            body = "Managing configured audio devices in background"
        )
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                initialNotif,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                } else {
                    0
                }
            )
        } catch (e: Throwable) {
            Log.e(TAG, "Failed entering foreground state: ${e.message}")
            stopSelf()
            return START_NOT_STICKY
        }

        val runtime = SonoKitRuntime.getInstance(application)
        runtime.audioSessionMonitor.startMonitoring()
        runtime.scanner.startScan()
        startObservingRuntime(runtime)

        return START_STICKY
    }

    private fun startObservingRuntime(runtime: SonoKitRuntime) {
        if (monitorJob?.isActive != true) {
            monitorJob = serviceScope.launch {
                combine(
                    runtime.audioDeviceRepository.allDevices,
                    runtime.scanner.scannedDevices,
                    AirPodsQsStateBridge.snapshot
                ) { configured, scanned, qsSnap ->
                    Triple(configured, scanned, qsSnap)
                }.collect { (configured, scanned, qsSnap) ->
                    if (configured.isEmpty() && !runtime.configuredSettingsStore.hasAnyConfiguredDevices()) {
                        Log.i(TAG, "No configured devices remain; stopping background service")
                        stopForegroundCompat()
                        stopSelf()
                        return@collect
                    }

                    val activeConfigured = configured.firstOrNull { cfg ->
                        scanned.any { s ->
                            s.address.equals(cfg.address, ignoreCase = true) &&
                                s.connectionState == ConnectionState.CONNECTED
                        }
                    }

                    val title: String
                    val body: String
                    val activeDriver = runtime.driverRegistry.activeDriver.value
                    if (activeConfigured != null) {
                        if (activeDriver is AppleAirPodsDriver && activeDriver.macAddress.equals(activeConfigured.address, ignoreCase = true)) {
                            val bat = activeDriver.batteryStatus.value
                            val modeLabel = when (qsSnap.ancMode) {
                                AncMode.OFF -> "Off"
                                AncMode.ANC -> "Noise Cancellation"
                                AncMode.TRANSPARENCY -> "Transparency"
                                AncMode.ADAPTIVE -> "Adaptive"
                            }
                            title = "${activeDriver.deviceDisplayName.value} · $modeLabel"
                            body = buildString {
                                append(bat.displayString)
                                if (activeDriver.isHardwareLinkActive.value) {
                                    append(" · AAP Active")
                                }
                            }
                        } else {
                            val live = scanned.find { it.address.equals(activeConfigured.address, ignoreCase = true) }
                            title = "${activeConfigured.name} · Connected"
                            body = live?.batteryState?.displayString ?: "Audio controls & DSP active"
                        }
                    } else {
                        val firstCfg = configured.firstOrNull()
                        title = firstCfg?.let { "${it.name} · Standby" } ?: "SonoKit Audio Standby"
                        val airPodsDrv = activeDriver as? AppleAirPodsDriver
                        val caseBat = airPodsDrv?.batteryStatus?.value?.case
                        body = if (caseBat != null) {
                            "Case $caseBat% · Waiting for reconnect"
                        } else {
                            "Waiting for configured device to connect"
                        }
                    }

                    val notif = SonoKitNotifications.buildStatusNotification(
                        context = this@SonoKitConnectionService,
                        title = title,
                        body = body
                    )
                    try {
                        val nm = getSystemService(NotificationManager::class.java)
                        nm?.notify(NOTIFICATION_ID, notif)
                    } catch (_: Throwable) {
                    }
                }
            }
        }

        if (refreshLoopJob?.isActive != true) {
            refreshLoopJob = serviceScope.launch {
                while (isActive) {
                    delay(15_000L)
                    if (!runtime.configuredSettingsStore.hasAnyConfiguredDevices()) continue
                    runtime.scanner.refreshDevices()
                    val activeDrv = runtime.driverRegistry.activeDriver.value
                    if (activeDrv is AppleAirPodsDriver &&
                        runtime.configuredSettingsStore.isConfigured(activeDrv.macAddress) &&
                        !activeDrv.isHardwareLinkActive.value &&
                        runtime.scanner.isDeviceConnectedAtOsLevel(activeDrv.macAddress)
                    ) {
                        activeDrv.connect()
                    }
                }
            }
        }
    }

    private fun stopForegroundCompat() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        refreshLoopJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
        Log.i(TAG, "SonoKitConnectionService destroyed")
    }
}
