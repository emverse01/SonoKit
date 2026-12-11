package com.android.sonokit.service

import android.app.Application
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.android.sonokit.data.preferences.ConfiguredDeviceSettingsStore
import com.android.sonokit.runtime.SonoKitRuntime
import kotlinx.coroutines.launch

/**
 * Wakes SonoKit background runtime when a configured Bluetooth device connects or after reboot,
 * ensuring AirPods/headphone controls and DSP settings re-apply without needing to open the UI.
 */
class BluetoothConnectionReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BtConnectionReceiver"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context?.applicationContext ?: return
        val action = intent?.action ?: return

        val store = ConfiguredDeviceSettingsStore(ctx)
        if (!store.hasAnyConfiguredDevices()) return

        val app = ctx as? Application ?: return

        when (action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                val runtime = SonoKitRuntime.getInstance(app)
                runtime.scanner.refreshDevices()
                val anyConfiguredConnected = store.getConfiguredAddresses().any { addr ->
                    runtime.scanner.isDeviceConnectedAtOsLevel(addr)
                }
                if (anyConfiguredConnected) {
                    SonoKitConnectionService.start(ctx)
                }
            }

            BluetoothDevice.ACTION_ACL_CONNECTED,
            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                val btDevice = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }
                val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, BluetoothProfile.STATE_CONNECTED)
                val address = try { btDevice?.address } catch (_: SecurityException) { null }

                if (action != BluetoothDevice.ACTION_ACL_CONNECTED && state != BluetoothProfile.STATE_CONNECTED) {
                    return
                }
                if (address != null && !store.isConfigured(address)) {
                    return
                }

                Log.i(TAG, "Configured Bluetooth device connected ($address via $action); starting SonoKit service")
                SonoKitConnectionService.start(ctx)
                val runtime = SonoKitRuntime.getInstance(app)
                runtime.scope.launch {
                    runtime.scanner.refreshDevices()
                    if (address != null) {
                        runtime.onCompanionDeviceAppeared(address)
                    }
                }
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                val runtime = SonoKitRuntime.getInstance(app)
                runtime.scanner.refreshDevices()
            }
        }
    }
}
