package com.android.sonokit.ui

import com.android.sonokit.data.db.EqPresetEntity
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.BatteryState
import com.android.sonokit.driver.CodecType
import com.android.sonokit.scanner.AudioDeviceMetadata

/**
 * Unified reactive UI State for SonoKit Audio Control Dashboard.
 */
data class SonoKitUiState(
    val activeConnectedDevice: AudioDeviceMetadata? = null,
    val discoveredDevices: List<AudioDeviceMetadata> = emptyList(),
    val selectedDeviceAddress: String? = null,
    val selectedDeviceAddresses: Set<String> = emptySet(),
    val batteryState: BatteryState = BatteryState(),
    val rssi: Int? = null,
    val activeCodec: CodecType = CodecType.UNKNOWN,
    val peqGains: List<Float> = List(31) { 0.0f },
    val audioBalance: Float = 0.0f,
    val masterLimiterEnabled: Boolean = true,
    val masterLimiterThreshold: Float = -1.0f,
    val activeEqPreset: EqPresetEntity? = null,
    val allPresets: List<EqPresetEntity> = emptyList(),
    val ancMode: AncMode = AncMode.OFF,
    val spatialAudioEnabled: Boolean = false,
    val isScanning: Boolean = false,
    val isRssiBottomSheetOpen: Boolean = false,
    val isConnectDeviceSheetOpen: Boolean = false,
    val isBrandCatalogOpen: Boolean = false,
    val selectedBrandId: String? = null,
    val currentNavigationTab: Int = 0,
    val lastRoutingEvent: String? = null,

    // Brand-Specific Controls State
    val airPodsStemSqueezeAction: String = "ANC Toggle",
    val airPodsConversationAwareness: Boolean = true,
    val airPodsInEarDetection: Boolean = true,
    val airPodsHeadTracking: Boolean = true,
    val airPodsVoiceIsolation: Boolean = true,
    val airPodsLoudSoundReduction: Boolean = true,
    val airPodsDigitalCrownRotation: String = "Clockwise Up",
    val airPodsHeadGestures: Boolean = true,
    val airPodsVolumeSwipe: Boolean = true,
    val airPodsAmbientSlider: Float = 1.0f,
    val sonyLdacHighRes: Boolean = true,
    val sonyAncLevel: Float = 15.0f,
    val sonySpeakToChat: Boolean = false,
    val sonySpeakToChatSensitivity: String = "Auto",
    val sonyAdaptiveSoundControl: Boolean = true,
    val boseAncLevel: Float = 8.0f,
    val boseQuietMode: Boolean = true,
    val boseMultiPointEnabled: Boolean = true,
    val jblAmbientAware: Boolean = false,
    val jblTalkThru: Boolean = false,
    val jblGamingMode: Boolean = false,
    val jblFindMyRingerActive: Boolean = false,
    val genericVolumeTrim: Float = 0.0f,

    // Indian Brand Controls State
    val boatBeastMode: Boolean = false,
    val boatEnxMode: Boolean = true,
    val noiseHyperSync: Boolean = true,
    val noiseQuadMicEnc: Boolean = true,
    val noiseGamingMode: Boolean = false,
    val boultCombatMode: Boolean = false,
    val boultZenEnc: Boolean = true,
    val indianBrandLowLatency: Boolean = false,
    val indianBrandEnc: Boolean = true,

    // Product-Type Specific Controls State
    val earbudsGestureAction: String = "ANC Toggle",
    val earbudsConversationAwareness: Boolean = true,
    val earbudsInEarDetection: Boolean = true,
    val earbudsGameMode: Boolean = false,

    val headphonesAncLevel: Float = 15.0f,
    val headbandWearingSensor: Boolean = true,
    val highResLdacAptx: Boolean = true,
    val speakToChatEnabled: Boolean = false,
    val speakToChatSensitivity: String = "Auto",

    val speakerStereoPairLinked: Boolean = false,
    val speakerBassBoost: Boolean = false,
    val speakerLedMode: String = "Spectrum",
    val speakerGainTrim: Float = 0.0f,
    val speakerMultiHostEnabled: Boolean = false
) {
    val selectedDeviceMetadata: AudioDeviceMetadata?
        get() = discoveredDevices.find { it.address == selectedDeviceAddress }
            ?: activeConnectedDevice
}
