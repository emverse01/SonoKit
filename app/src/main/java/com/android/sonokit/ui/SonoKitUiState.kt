package com.android.sonokit.ui

import com.android.sonokit.data.db.EqPresetEntity
import com.android.sonokit.driver.AirPodPlacementState
import com.android.sonokit.driver.AirPodsCustomEqState
import com.android.sonokit.driver.AirPodsHardwareInfo
import com.android.sonokit.driver.AirPodsHeadGestureEngine
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.BatteryState
import com.android.sonokit.driver.CodecType
import com.android.sonokit.driver.AppleModelSpec
import com.android.sonokit.driver.DeviceCapability
import com.android.sonokit.driver.SonyMdrCapabilities
import com.android.sonokit.dsp.SpatialAudioMode
import com.android.sonokit.scanner.AudioDeviceMetadata

/**
 * Unified reactive UI State for SonoKit Audio Control Dashboard.
 */
data class SonoKitUiState(
    val activeConnectedDevice: AudioDeviceMetadata? = null,
    val discoveredDevices: List<AudioDeviceMetadata> = emptyList(),
    val configuredDevices: List<AudioDeviceMetadata> = emptyList(),
    val configuredDeviceAddresses: Set<String> = emptySet(),
    val selectedDeviceAddress: String? = null,
    val selectedDeviceAddresses: Set<String> = emptySet(),
    val batteryState: BatteryState = BatteryState(),
    val rssi: Int? = null,
    val activeCodec: CodecType = CodecType.UNKNOWN,
    val peqGains: List<Float> = List(31) { 0.0f },
    val audioBalance: Float = 0.0f,
    val masterLimiterEnabled: Boolean = true,
    val masterLimiterThreshold: Float = -1.0f,
    val dspIsSupported: Boolean = true,
    val dspIsEnabled: Boolean = true,
    val dspAttachedSessionIds: Set<Int> = emptySet(),
    val dspErrorMessage: String? = null,
    val dspSpatialAudioMode: SpatialAudioMode = SpatialAudioMode.OFF,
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
    val navigateToDetail: String? = null,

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
    val airPodsPersonalizedVolume: Boolean = true,
    val airPodsSleepDetection: Boolean = true,
    val airPodsAdaptiveAudioSlider: Float = 50.0f,
    val airPodsAutomaticHeadDetection: Boolean = true,
    val airPodsLeftStemAction: String = "Listening Modes",
    val airPodsRightStemAction: String = "Listening Modes",
    val airPodsListeningModeCycle: Set<AncMode> = setOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE),
    val airPodsOneBudAnc: Boolean = false,
    val airPodsMicrophoneSelection: String = "Automatic",
    val airPodsPressHoldSpeed: String = "Default",
    val airPodsPressHoldDuration: String = "Default",
    val airPodsToneVolume: Int = 80,
    val airPodsCaseChargingSounds: Boolean = true,
    val airPodsConnectAutomatically: Boolean = true,
    val airPodsEarDetectionStatus: Pair<Boolean, Boolean> = false to false,
    val airPodsBudPlacementStatus: Pair<AirPodPlacementState, AirPodPlacementState> =
        AirPodPlacementState.OUT_OF_EAR to AirPodPlacementState.OUT_OF_EAR,
    val airPodsAnnounceCalls: Boolean = true,
    val airPodsCallMicMuted: Boolean = false,
    val airPodsHardwareSerial: String? = null,
    val airPodsHardwareFirmware: String? = null,
    val airPodsHardwareModelNumber: String? = null,
    val airPodsAccommodationTone: String = "Balanced",
    val sonyLdacHighRes: Boolean = true,
    val sonyAncLevel: Float = 15.0f,
    val sonySpeakToChat: Boolean = false,
    val sonySpeakToChatSensitivity: String = "Auto",
    val sonySpeakToChatPauseTime: String = "10s",
    val sonyAdaptiveSoundControl: Boolean = true,
    val sonyAdaptiveSoundControlMode: String = "Adaptive",
    val sonyWearingDetection: Boolean = true,
    val sonyQuickAttention: Boolean = false,
    val sonyAutoNCOptimizer: Boolean = true,
    val sonyDseeEnabled: Boolean = true,
    val sonyDseeMode: String = "Auto",
    val sonySpatialSoundMode: String = "Off",
    val sonyHeadTracking: Boolean = false,
    val sonyEqPreset: String = "Clear Bass",
    val sonyMultipointEnabled: Boolean = true,
    val sonyActiveMultipointDevice: Int = 0,
    val sonyCodecPriority: String = "Auto",
    val sonyButtonLeftAction: String = "NC/Ambient",
    val sonyButtonRightAction: String = "Voice Assistant",
    val sonyAutoPowerOff: String = "30m",
    val sonyVoiceGuidance: Boolean = true,
    val sonyVoiceGuidanceLanguage: String = "English",
    val sonyNCAlert: Boolean = false,
    val sonyWindNoiseReduction: Boolean = true,
    val sonyCapabilities: SonyMdrCapabilities? = null,
    val airPodsModelSpec: AppleModelSpec? = null,
    val airPodsCapabilities: Set<DeviceCapability> = emptySet(),
    val airPodsBatteryStatus: BatteryState? = null,
    val airPodsHardwareLinkActive: Boolean = false,
    val airPodsLinkStatus: String = "Disconnected",
    val airPodsConversationDucking: Boolean = false,
    val airPodsHeadTrackingStatus: String = "Idle",
    val airPodsLastHeadGesture: String? = null,
    val airPodsSpatializerStatus: String = "Unavailable",
    val airPodsDisplayName: String? = null,
    val airPodsAllowOffListeningMode: Boolean = true,
    val airPodsCallControlFlipped: Boolean = false,
    val airPodsVolumeSwipeDuration: String = "Default",
    val airPodsOptimizedCharging: Boolean = false,
    val airPodsCustomEq: AirPodsCustomEqState = AirPodsCustomEqState(),
    val airPodsHardwareInfo: AirPodsHardwareInfo = AirPodsHardwareInfo(),
    val airPodsCaDuckTargetPercent: Int = 44,
    val airPodsCaRelativeVolume: Boolean = true,
    val airPodsCaPauseMedia: Boolean = false,
    val airPodsHeadGestureTesting: Boolean = false,
    val airPodsStemSingleLeft: String = "Default",
    val airPodsStemSingleRight: String = "Default",
    val airPodsStemDoubleLeft: String = "Default",
    val airPodsStemDoubleRight: String = "Default",
    val airPodsStemTripleLeft: String = "Default",
    val airPodsStemTripleRight: String = "Default",
    val airPodsHeadOrientation: AirPodsHeadGestureEngine.HeadOrientationSample = AirPodsHeadGestureEngine.HeadOrientationSample(),
    val airPodsCaseLidOpen: Boolean? = null,
    val airPodsCaseLastSeenMs: Long? = null,
    val airPodsBleRssi: Int? = null,
    val airPodsLastLocationLabel: String? = null,
    val airPodsLastLocationCoords: Pair<Double, Double>? = null,
    val airPodsHasProximityKeys: Boolean = false,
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
        get() = configuredDevices.find { it.address == selectedDeviceAddress }
            ?: discoveredDevices.find { it.address == selectedDeviceAddress }
            ?: activeConnectedDevice

    fun isDeviceConfigured(address: String?): Boolean {
        if (address.isNullOrBlank()) return false
        return configuredDeviceAddresses.any { it.equals(address, ignoreCase = true) }
    }
}
