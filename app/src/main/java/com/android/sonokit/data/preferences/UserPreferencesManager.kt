package com.android.sonokit.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sonokit_user_prefs")

class UserPreferencesManager(private val context: Context) {
    companion object {
        val ACTIVE_DSP_PROFILE_KEY = stringPreferencesKey("active_dsp_profile")
        val AUTO_CONNECT_KEY = booleanPreferencesKey("auto_connect_enabled")
        val MASTER_LIMITER_THRESHOLD_KEY = floatPreferencesKey("master_limiter_threshold")
        val MASTER_LIMITER_ENABLED_KEY = booleanPreferencesKey("master_limiter_enabled")
        val AUDIO_BALANCE_KEY = floatPreferencesKey("audio_balance")
        val SELECTED_DEVICE_ADDRESS_KEY = stringPreferencesKey("selected_device_address")
        val DSP_ENABLED_KEY = booleanPreferencesKey("dsp_enabled")
    }

    val activeDspProfile: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[ACTIVE_DSP_PROFILE_KEY] ?: "DEFAULT"
    }

    val autoConnectEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[AUTO_CONNECT_KEY] ?: true
    }

    val masterLimiterThreshold: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[MASTER_LIMITER_THRESHOLD_KEY] ?: -1.0f
    }

    val masterLimiterEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[MASTER_LIMITER_ENABLED_KEY] ?: true
    }

    val audioBalance: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[AUDIO_BALANCE_KEY] ?: 0.0f
    }

    val selectedDeviceAddress: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[SELECTED_DEVICE_ADDRESS_KEY]
    }

    val dspEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[DSP_ENABLED_KEY] ?: true
    }

    suspend fun setActiveDspProfile(profileName: String) {
        context.dataStore.edit { prefs ->
            prefs[ACTIVE_DSP_PROFILE_KEY] = profileName
        }
    }

    suspend fun setAutoConnectEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[AUTO_CONNECT_KEY] = enabled
        }
    }

    suspend fun setMasterLimiterThreshold(thresholdDb: Float) {
        context.dataStore.edit { prefs ->
            prefs[MASTER_LIMITER_THRESHOLD_KEY] = thresholdDb
        }
    }

    suspend fun setMasterLimiterEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[MASTER_LIMITER_ENABLED_KEY] = enabled
        }
    }

    suspend fun setAudioBalance(balance: Float) {
        context.dataStore.edit { prefs ->
            prefs[AUDIO_BALANCE_KEY] = balance
        }
    }

    suspend fun setSelectedDeviceAddress(address: String?) {
        context.dataStore.edit { prefs ->
            if (address == null) {
                prefs.remove(SELECTED_DEVICE_ADDRESS_KEY)
            } else {
                prefs[SELECTED_DEVICE_ADDRESS_KEY] = address
            }
        }
    }

    suspend fun setDspEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[DSP_ENABLED_KEY] = enabled
        }
    }
}
