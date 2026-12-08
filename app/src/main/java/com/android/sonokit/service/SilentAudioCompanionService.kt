package com.android.sonokit.service

import android.companion.AssociationInfo
import android.companion.CompanionDeviceService
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class CompanionAutoConnectState {
    object Idle : CompanionAutoConnectState()
    data class Connecting(val address: String) : CompanionAutoConnectState()
    data class Connected(val address: String) : CompanionAutoConnectState()
    data class Disconnected(val address: String) : CompanionAutoConnectState()
    data class Failed(val address: String, val reason: String) : CompanionAutoConnectState()
}

/**
 * Background Companion Device Service for SonoKit.
 *
 * Extends [CompanionDeviceService] to listen for device connection/disconnection
 * events from the Android system's Companion Device Manager.
 *
 * Implements a silent auto-connect lifecycle to preserve air-gapped background
 * audio connections without showing unnecessary UI alerts or system notifications.
 */
@RequiresApi(Build.VERSION_CODES.S)
class SilentAudioCompanionService : CompanionDeviceService() {

    companion object {
        private const val TAG = "SilentAudioCompanionService"

        private val _appearedDevices = MutableStateFlow<Set<String>>(emptySet())
        val appearedDevices: StateFlow<Set<String>> = _appearedDevices.asStateFlow()

        private val _autoConnectState = MutableStateFlow<CompanionAutoConnectState>(CompanionAutoConnectState.Idle)
        val autoConnectState: StateFlow<CompanionAutoConnectState> = _autoConnectState.asStateFlow()

        private val _lastEvent = MutableStateFlow<String?>(null)
        val lastEvent: StateFlow<String?> = _lastEvent.asStateFlow()

        /**
         * Optional custom auto-connect action handler invoked silently during background re-connection.
         */
        var autoConnectHandler: (suspend (address: String) -> Unit)? = null

        fun clearState() {
            _appearedDevices.value = emptySet()
            _autoConnectState.value = CompanionAutoConnectState.Idle
            _lastEvent.value = null
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "SilentAudioCompanionService started in background")
        return START_STICKY
    }

    @Deprecated("Deprecated in Java", ReplaceWith("onDeviceAppeared(AssociationInfo)"))
    @Suppress("DEPRECATION")
    override fun onDeviceAppeared(address: String) {
        Log.i(TAG, "Companion device appeared (string address): $address")
        handleDeviceAppearedInternal(address)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onDeviceAppeared(associationInfo: AssociationInfo) {
        val address = getAddressFromAssociation(associationInfo)
        Log.i(TAG, "Companion device appeared (AssociationInfo): $address")
        if (!address.isNullOrBlank()) {
            handleDeviceAppearedInternal(address)
        } else {
            val assocId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                associationInfo.id.toString()
            } else {
                "unknown_assoc"
            }
            handleDeviceAppearedInternal("association_$assocId")
        }
    }

    @Deprecated("Deprecated in Java", ReplaceWith("onDeviceDisappeared(AssociationInfo)"))
    @Suppress("DEPRECATION")
    override fun onDeviceDisappeared(address: String) {
        Log.i(TAG, "Companion device disappeared (string address): $address")
        handleDeviceDisappearedInternal(address)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onDeviceDisappeared(associationInfo: AssociationInfo) {
        val address = getAddressFromAssociation(associationInfo)
        Log.i(TAG, "Companion device disappeared (AssociationInfo): $address")
        if (!address.isNullOrBlank()) {
            handleDeviceDisappearedInternal(address)
        } else {
            val assocId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                associationInfo.id.toString()
            } else {
                "unknown_assoc"
            }
            handleDeviceDisappearedInternal("association_$assocId")
        }
    }

    private fun getAddressFromAssociation(info: AssociationInfo): String? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            info.deviceMacAddress?.toString()
        } else {
            null
        }
    }

    /**
     * Internal method to process device appeared event and initiate silent auto-connect.
     */
    fun handleDeviceAppearedInternal(address: String) {
        _appearedDevices.update { it + address }
        _lastEvent.value = "APPEARED: $address"
        performSilentAutoConnect(address)
    }

    /**
     * Internal method to process device disappeared event.
     */
    fun handleDeviceDisappearedInternal(address: String) {
        _appearedDevices.update { it - address }
        _lastEvent.value = "DISAPPEARED: $address"
        _autoConnectState.update { currentState ->
            if ((currentState is CompanionAutoConnectState.Connected) && currentState.address == address) {
                CompanionAutoConnectState.Disconnected(address)
            } else {
                currentState
            }
        }
    }

    /**
     * Silently auto-connects to the appeared audio companion device.
     * Does NOT post system notifications or launch foreground activity popups.
     */
    private fun performSilentAutoConnect(address: String) {
        _autoConnectState.value = CompanionAutoConnectState.Connecting(address)

        serviceScope.launch {
            try {
                autoConnectHandler?.invoke(address)
                _autoConnectState.value = CompanionAutoConnectState.Connected(address)
                Log.i(TAG, "Silent background auto-connect successful for: $address")
            } catch (e: Exception) {
                Log.e(TAG, "Silent auto-connect failed for $address: ${e.message}", e)
                _autoConnectState.value = CompanionAutoConnectState.Failed(address, e.message ?: "Silent connect failed")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.i(TAG, "SilentAudioCompanionService destroyed")
    }
}
