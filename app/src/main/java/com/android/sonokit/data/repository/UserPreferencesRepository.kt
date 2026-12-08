package com.android.sonokit.data.repository

import com.android.sonokit.data.preferences.UserPreferencesManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

open class UserPreferencesRepository(private val preferencesManager: UserPreferencesManager? = null) {

    private val _activeDspProfile = MutableStateFlow("DEFAULT")
    open val activeDspProfile: Flow<String> = preferencesManager?.activeDspProfile ?: _activeDspProfile

    private val _autoConnectEnabled = MutableStateFlow(true)
    open val autoConnectEnabled: Flow<Boolean> = preferencesManager?.autoConnectEnabled ?: _autoConnectEnabled

    private val _masterLimiterThreshold = MutableStateFlow(-1.0f)
    open val masterLimiterThreshold: Flow<Float> = preferencesManager?.masterLimiterThreshold ?: _masterLimiterThreshold

    private val _masterLimiterEnabled = MutableStateFlow(true)
    open val masterLimiterEnabled: Flow<Boolean> = preferencesManager?.masterLimiterEnabled ?: _masterLimiterEnabled

    private val _audioBalance = MutableStateFlow(0.0f)
    open val audioBalance: Flow<Float> = preferencesManager?.audioBalance ?: _audioBalance

    private val _selectedDeviceAddress = MutableStateFlow<String?>(null)
    open val selectedDeviceAddress: Flow<String?> = preferencesManager?.selectedDeviceAddress ?: _selectedDeviceAddress

    private val _dspEnabled = MutableStateFlow(true)
    open val dspEnabled: Flow<Boolean> = preferencesManager?.dspEnabled ?: _dspEnabled

    open suspend fun setActiveDspProfile(profileName: String) {
        _activeDspProfile.value = profileName
        preferencesManager?.setActiveDspProfile(profileName)
    }

    open suspend fun setAutoConnectEnabled(enabled: Boolean) {
        _autoConnectEnabled.value = enabled
        preferencesManager?.setAutoConnectEnabled(enabled)
    }

    open suspend fun setMasterLimiterThreshold(thresholdDb: Float) {
        _masterLimiterThreshold.value = thresholdDb
        preferencesManager?.setMasterLimiterThreshold(thresholdDb)
    }

    open suspend fun setMasterLimiterEnabled(enabled: Boolean) {
        _masterLimiterEnabled.value = enabled
        preferencesManager?.setMasterLimiterEnabled(enabled)
    }

    open suspend fun setAudioBalance(balance: Float) {
        _audioBalance.value = balance
        preferencesManager?.setAudioBalance(balance)
    }

    open suspend fun setSelectedDeviceAddress(address: String?) {
        _selectedDeviceAddress.value = address
        preferencesManager?.setSelectedDeviceAddress(address)
    }

    open suspend fun setDspEnabled(enabled: Boolean) {
        _dspEnabled.value = enabled
        preferencesManager?.setDspEnabled(enabled)
    }
}
