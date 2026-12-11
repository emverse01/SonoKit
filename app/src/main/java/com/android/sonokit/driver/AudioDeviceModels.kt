package com.android.sonokit.driver

enum class DeviceType {
    AIRPODS4,
    SONY_MDR,
    BOSE,
    JBL_GALAXY,
    BOAT,
    NOISE,
    BOULT,
    INDIAN_BRAND,
    GENERIC_BLUETOOTH,
    WIRED,
    SAMSUNG,
    SENNHEISER,
    JBL_HARMAN,
    SOUNDCORE,
    NOTHING_CMF,
    ONEPLUS_OPPO,
    REALME,
    AUDIO_TECHNICA_MARSHALL_SKULLCANDY,
    LG
}

enum class FormFactor {
    EARBUDS,
    HEADPHONES,
    SPEAKERS;

    companion object {
        val Earbuds get() = EARBUDS
        val Headphones get() = HEADPHONES
        val Speaker get() = SPEAKERS
        val Speakers get() = SPEAKERS
    }
}

sealed class DeviceCapability {
    data class BatteryMatrix(
        val leftPercent: Int? = 95,
        val rightPercent: Int? = 92,
        val casePercent: Int? = 80,
        val isLeftCharging: Boolean = false,
        val isRightCharging: Boolean = false,
        val isCaseCharging: Boolean = false
    ) : DeviceCapability()

    data class SingleBattery(
        val percent: Int? = 95,
        val isCharging: Boolean = false
    ) : DeviceCapability()

    object NoiseControl : DeviceCapability()
    object ConversationAwareness : DeviceCapability()
    object EarDetection : DeviceCapability()
    object HeadGestures : DeviceCapability()
    object StemTouchControls : DeviceCapability()
    object StemSqueezeVolumeSwipe : DeviceCapability()
    object VoiceIsolation : DeviceCapability()
    object LoudSoundReduction : DeviceCapability()
    object DigitalCrownRotation : DeviceCapability()
    object Bridge31BandEq : DeviceCapability()
    object AmbientSlider : DeviceCapability()
    object PersonalizedVolume : DeviceCapability()
    object SleepDetection : DeviceCapability()
    object AutomaticHeadDetection : DeviceCapability()
    object SpatialAudio : DeviceCapability()

    // Sony-specific capabilities
    object SpeakToChat : DeviceCapability()
    object AdaptiveSoundControl : DeviceCapability()
    object WearingDetection : DeviceCapability()
    object QuickAttention : DeviceCapability()
    object AutoNCOptimizer : DeviceCapability()
    object NCLevelControl : DeviceCapability()
    object MultipointManagement : DeviceCapability()
    object CodecSelection : DeviceCapability()
    object ButtonCustomization : DeviceCapability()
    object DSEEExtreme : DeviceCapability()
    object SpatialSound : DeviceCapability()
    object HeadTracking : DeviceCapability()
    object EQPresets : DeviceCapability()
    object AutoPowerOff : DeviceCapability()
    object VoiceGuidance : DeviceCapability()
    object NCAlert : DeviceCapability()
    object AmbientSoundControl : DeviceCapability()
    object WindNoiseReduction : DeviceCapability()

    // LG Soundbar-specific capabilities
    data class SoundMode(val mode: String) : DeviceCapability()
    data class NightMode(val enabled: Boolean) : DeviceCapability()
    data class AIRoomCalibration(val supported: Boolean, val available: Boolean = true) : DeviceCapability()
    data class SpeakerLevels(val levels: Map<String, Int>) : DeviceCapability()  // per-channel trim
    data class InputSelection(val input: String) : DeviceCapability()
    data class SubwooferLevel(val level: Int) : DeviceCapability()  // -15..+6 dB
    data class AVSync(val ms: Int) : DeviceCapability()  // 0-300ms
    data class RearLevel(val level: Int) : DeviceCapability()
    data class TopLevel(val level: Int) : DeviceCapability()   // up-firing channels
    data class CenterLevel(val level: Int) : DeviceCapability()
    object AVC : DeviceCapability()
    object DRC : DeviceCapability()
    object NeuralX : DeviceCapability()
    object AutoPower : DeviceCapability()
    object AutoDisplay : DeviceCapability()
    object BTStandby : DeviceCapability()
    object BTRestrict : DeviceCapability()
    object SleepTimer : DeviceCapability()
    object DeviceName : DeviceCapability()
}

enum class ProductCategory(val displayName: String) {
    ALL("All"),
    EARBUDS("Earbuds (TWS)"),
    HEADPHONES("Headphones"),
    SPEAKERS("Speakers")
}

fun cleanModelName(rawName: String): String {
    return rawName
        .replace(Regex("""\s*\((In-Ear Canal Earbuds|Open-Ear Wireless Earbuds|Over-Ear Wireless Headphones|Earbuds / TWS|Earbuds|Speaker|Headphones)\)""", RegexOption.IGNORE_CASE), "")
        .trim()
}

data class DeviceModel(
    val name: String,
    val category: ProductCategory,
    val keywords: List<String> = listOf(cleanModelName(name).uppercase())
) {
    val cleanName: String
        get() = cleanModelName(name)

    fun matchesDevice(deviceName: String): Boolean {
        val upperName = deviceName.uppercase()
        val upperClean = cleanName.uppercase()
        return keywords.any { upperName.contains(it) } || upperName.contains(upperClean) || upperName.contains(name.uppercase())
    }
}

enum class AncMode {
    OFF,
    ANC,
    TRANSPARENCY,
    ADAPTIVE
}

enum class CodecType {
    SBC,
    AAC,
    APTX,
    APTX_HD,
    LDAC,
    LC3,
    PCM_HIRES,
    UNKNOWN
}

data class BatteryState(
    val leftEarbud: Int? = null,
    val rightEarbud: Int? = null,
    val case: Int? = null,
    val singleBattery: Int? = null,
    val isLeftCharging: Boolean = false,
    val isRightCharging: Boolean = false,
    val isCaseCharging: Boolean = false,
    val isLeftOptimizedCharging: Boolean = false,
    val isRightOptimizedCharging: Boolean = false,
    val isCaseOptimizedCharging: Boolean = false
) {
    val displayString: String
        get() = when {
            leftEarbud != null && rightEarbud != null -> "L: $leftEarbud% | R: $rightEarbud%" + (case?.let { " | Case: $it%" } ?: "")
            singleBattery != null -> "$singleBattery%"
            else -> "Unknown"
        }
}

data class AirPodsCustomEqState(
    val enabled: Boolean = false,
    val low: Int = 50,
    val mid: Int = 50,
    val high: Int = 50
)

data class AirPodsHardwareInfo(
    val name: String = "",
    val modelNumber: String = "",
    val manufacturer: String = "Apple Inc.",
    val serialNumber: String = "",
    val version1: String = "",
    val version2: String = "",
    val hardwareRevision: String = "",
    val updaterIdentifier: String = "",
    val leftSerialNumber: String = "",
    val rightSerialNumber: String = "",
    val version3: String = ""
)

data class DriverDeviceInfo(
    val id: String,
    val name: String,
    val address: String,
    val type: DeviceType,
    val serialNumber: String = "N/A",
    val firmwareVersion: String = "1.0.0",
    val supportedAncModes: List<AncMode> = listOf(AncMode.OFF)
)

/**
 * LG Soundbar tier classification based on feature support.
 * Determines which UI controls are shown for each model.
 */
enum class LgSoundbarTier(
    val hasWirelessRears: Boolean,
    val hasUpFiring: Boolean,
    val hasCenterChannel: Boolean,
    val aiCalibrationLevel: AiCalibrationLevel,
    val supportsSpeakerLevels: Boolean,
    val supportsUserEq: Boolean
) {
    FLAGSHIP_2024(true, true, true, AiCalibrationLevel.PRO, true, true),     // S95TR, S90TY
    PREMIUM_2024(false, true, true, AiCalibrationLevel.PRO, false, false),   // S77S, S75S
    MID_2024_REARS(true, true, false, AiCalibrationLevel.STANDARD, false, false), // S60TR
    MID_2024(false, true, false, AiCalibrationLevel.STANDARD, false, false),  // S65S
    ENTRY_2024(false, false, false, AiCalibrationLevel.NONE, false, false),   // S40T, S40Q
    FLAGSHIP_2023(true, true, true, AiCalibrationLevel.PRO, false, false),    // S95QR, S90QY, S80QY
    MID_2023(false, false, false, AiCalibrationLevel.STANDARD, false, false), // S75Q, S65Q
    SP_SERIES_FLAGSHIP(true, true, true, AiCalibrationLevel.PRO, false, false), // SP11RA, SP9YA, SP8YA
    SP_SERIES_MID(false, true, false, AiCalibrationLevel.PRO, false, false),   // SP7Y
    DSN_SN_FLAGSHIP(true, true, true, AiCalibrationLevel.PRO, false, false),   // DSN10YG, SN11RG, SN10YG
    DSN_SN_MID(false, true, false, AiCalibrationLevel.PRO, false, false),      // SN9YG, SN8YG
    SK_SERIES(false, true, false, AiCalibrationLevel.BASIC, false, false);     // SK10Y, SK9Y

    enum class AiCalibrationLevel { NONE, BASIC, STANDARD, PRO }
}

/**
 * Model-to-tier mapping for all 23 catalog LG soundbar models.
 */
object LgSoundbarModelRegistry {
    private val modelToTier = mapOf<String, LgSoundbarTier>(
        // 2024 Flagship
        "S95TR" to LgSoundbarTier.FLAGSHIP_2024,
        "S90TY" to LgSoundbarTier.FLAGSHIP_2024,
        // 2024 Premium
        "S77S" to LgSoundbarTier.PREMIUM_2024,
        "S75S" to LgSoundbarTier.PREMIUM_2024,
        // 2024 Mid
        "S65S" to LgSoundbarTier.MID_2024,
        "S60TR" to LgSoundbarTier.MID_2024_REARS,
        // 2024 Entry
        "S40T" to LgSoundbarTier.ENTRY_2024,
        "S40Q" to LgSoundbarTier.ENTRY_2024,
        // 2023 Flagship
        "S95QR" to LgSoundbarTier.FLAGSHIP_2023,
        "S90QY" to LgSoundbarTier.FLAGSHIP_2023,
        "S80QY" to LgSoundbarTier.FLAGSHIP_2023,
        // 2023 Mid
        "S75Q" to LgSoundbarTier.MID_2023,
        "S65Q" to LgSoundbarTier.MID_2023,
        // 2022 SP Series
        "SP11RA" to LgSoundbarTier.SP_SERIES_FLAGSHIP,
        "SP9YA" to LgSoundbarTier.SP_SERIES_FLAGSHIP,
        "SP8YA" to LgSoundbarTier.SP_SERIES_FLAGSHIP,
        "SP7Y" to LgSoundbarTier.SP_SERIES_MID,
        // 2022 DSN/SN
        "DSN10YG" to LgSoundbarTier.DSN_SN_FLAGSHIP,
        "SN11RG" to LgSoundbarTier.DSN_SN_FLAGSHIP,
        "SN10YG" to LgSoundbarTier.DSN_SN_FLAGSHIP,
        "SN9YG" to LgSoundbarTier.DSN_SN_MID,
        "SN8YG" to LgSoundbarTier.DSN_SN_MID,
        // 2021 SK Series
        "SK10Y" to LgSoundbarTier.SK_SERIES,
        "SK9Y" to LgSoundbarTier.SK_SERIES
    )

    fun getTier(modelName: String): LgSoundbarTier? {
        val upper = modelName.uppercase()
        return modelToTier.entries.find { (key, _) -> upper.contains(key.uppercase()) }?.value
    }

    fun getCapabilities(modelName: String): LgSoundbarCapabilities {
        val tier = getTier(modelName) ?: LgSoundbarTier.ENTRY_2024
        return LgSoundbarCapabilities(tier)
    }
}

/**
 * Aggregated capabilities for a specific LG soundbar model tier.
 */
data class LgSoundbarCapabilities(
    val tier: LgSoundbarTier,
    // Universal (all models)
    val supportsVolume: Boolean = true,
    val supportsMute: Boolean = true,
    val supportsInputSelect: Boolean = true,
    val supportsEqPresets: Boolean = true,
    val supportsNightMode: Boolean = true,
    val supportsWooferLevel: Boolean = true,
    val supportsAVSync: Boolean = true,
    val supportsAVC: Boolean = true,
    val supportsDRC: Boolean = true,
    val supportsNeuralX: Boolean = true,
    val supportsAutoPower: Boolean = true,
    val supportsAutoDisplay: Boolean = true,
    val supportsBTStandby: Boolean = true,
    val supportsBTRestrict: Boolean = true,
    val supportsSleepTimer: Boolean = true,
    val supportsDeviceName: Boolean = true,
    // Tier-dependent
    val supportsRearLevel: Boolean = tier.hasWirelessRears,
    val supportsRearControl: Boolean = tier.hasWirelessRears,
    val supportsTopLevel: Boolean = tier.hasUpFiring,
    val supportsCenterLevel: Boolean = tier.hasCenterChannel,
    val supportsAIRoomCalibration: Boolean = tier.aiCalibrationLevel != LgSoundbarTier.AiCalibrationLevel.NONE,
    val aiCalibrationLevel: LgSoundbarTier.AiCalibrationLevel = tier.aiCalibrationLevel,
    val supportsSpeakerLevels: Boolean = tier.supportsSpeakerLevels,
    val supportsUserEq: Boolean = tier.supportsUserEq
) {
    val channelCount: String
        get() = when (tier) {
            LgSoundbarTier.FLAGSHIP_2024 -> "9.1.5"
            LgSoundbarTier.FLAGSHIP_2023 -> "9.1.5"
            LgSoundbarTier.SP_SERIES_FLAGSHIP -> "7.1.4"
            LgSoundbarTier.DSN_SN_FLAGSHIP -> "7.1.4"
            LgSoundbarTier.PREMIUM_2024 -> "3.1.3"
            LgSoundbarTier.SP_SERIES_MID -> "3.1.2"
            LgSoundbarTier.DSN_SN_MID -> "5.1.2"
            LgSoundbarTier.SK_SERIES -> "5.1.2"
            LgSoundbarTier.MID_2024_REARS -> "5.1"
            LgSoundbarTier.MID_2024 -> "3.1.3"
            LgSoundbarTier.MID_2023 -> "3.1.2"
            LgSoundbarTier.ENTRY_2024 -> "2.1"
        }
}

/**
 * Sony MDR Model Specification — defines capabilities per model.
 * Used by both driver and UI for tier-aware feature gating.
 */
data class SonyModelSpec(
    val modelId: String,
    val name: String,
    val formFactor: SonyFormFactor,
    val tier: SonyTier,
    // Core features
    val supportsAnc: Boolean,
    val supportsTransparency: Boolean,
    val supportsLDAC: Boolean,
    val supportsMultipoint: Boolean,
    // Smart features
    val supportsSpeakToChat: Boolean,
    val supportsAdaptiveSoundControl: Boolean,
    val supportsWearingDetection: Boolean,
    val supportsQuickAttention: Boolean,
    val supportsAutoNC: Boolean,
    // Audio
    val supportsDSEE: Boolean,
    val dseeType: String, // "HX", "Extreme", "None"
    val supports360RA: Boolean,
    val supportsSpatial: Boolean,
    val supportsHeadTracking: Boolean,
    val ncLevels: Int, // 0 = simple OFF/ANC/Transparency, 20 = granular
    // Battery
    val batteryType: SonyBatteryType,
    // Controls
    val supportsButtonCustomization: Boolean,
    val supportsEQPresets: Boolean,
    val supportsAutoPowerOff: Boolean,
    val supportsVoiceGuidance: Boolean,
    val supportsNCAlert: Boolean,
    val supportsWindNoiseReduction: Boolean,
    val supportsAmbientSoundControl: Boolean = false
)

enum class SonyTier {
    FLAGSHIP,           // WH-1000XM3-6, WF-1000XM3-6
    PREMIUM_SMART,      // WH-1000XM4-6, WF-1000XM4-6, LinkBuds S
    MID_RANGE_ANC,      // WH-CH720N, WH-XB910N, WF-C700N, WF-SP800N
    BUDGET_NO_ANC,      // WH-CH510/520, WH-XB900N, WF-SP700N, LinkBuds, LinkBuds Open
    LEGACY              // MDR-1000X, WH-1000XM2, WF-1000X, WF-1000XM3
}

enum class SonyFormFactor {
    OVER_EAR,
    TWS
}

enum class SonyBatteryType {
    SINGLE,      // Headphones
    CASE         // TWS with case
}

/**
 * Sony MDR Capabilities — Tier-aware feature flags for all 25+ models.
 * Mirrors Headphones Connect app feature availability per model tier.
 */
data class SonyMdrCapabilities(
    val tier: SonyTier,
    val formFactor: SonyFormFactor,
    val batteryType: SonyBatteryType,
    // Universal (all models with ANC)
    val supportsLDAC: Boolean = true,
    val supportsAncLevel: Boolean = true,        // 0-20 granular
    val supportsAncMode: Boolean = true,         // OFF/ANC/Transparency/Adaptive
    // Smart features (tier-dependent)
    val supportsSpeakToChat: Boolean = false,
    val supportsAdaptiveSoundControl: Boolean = false,
    val supportsWearingDetection: Boolean = false,
    val supportsQuickAttention: Boolean = false,
    val supportsAutoNCOptimizer: Boolean = false,
    // Audio quality (tier-dependent)
    val supportsDSEE: Boolean = false,
    val dseeType: String = "None",               // "HX", "Extreme", "None"
    val supports360RA: Boolean = false,
    val supportsSpatialSound: Boolean = false,
    val supportsHeadTracking: Boolean = false,
    val supportsEQPresets: Boolean = false,
    // Connectivity (tier-dependent)
    val supportsMultipoint: Boolean = false,
    val supportsCodecSelection: Boolean = false,
    val supportsButtonCustomization: Boolean = false,
    // Convenience (tier-dependent)
    val supportsAutoPowerOff: Boolean = false,
    val supportsVoiceGuidance: Boolean = false,
    val supportsNCAlert: Boolean = false,
    val supportsWindNoiseReduction: Boolean = false,
    val supportsAmbientSoundControl: Boolean = false,
    // Battery
    val supportsCaseBattery: Boolean = batteryType == SonyBatteryType.CASE
) {
    companion object {
        fun fromSpec(spec: SonyModelSpec): SonyMdrCapabilities {
            return SonyMdrCapabilities(
                tier = spec.tier,
                formFactor = spec.formFactor,
                batteryType = spec.batteryType,
                supportsLDAC = spec.supportsLDAC,
                supportsAncLevel = spec.ncLevels >= 20,
                supportsAncMode = spec.supportsAnc,
                supportsSpeakToChat = spec.supportsSpeakToChat,
                supportsAdaptiveSoundControl = spec.supportsAdaptiveSoundControl,
                supportsWearingDetection = spec.supportsWearingDetection,
                supportsQuickAttention = spec.supportsQuickAttention,
                supportsAutoNCOptimizer = spec.supportsAutoNC,
                supportsDSEE = spec.supportsDSEE,
                dseeType = spec.dseeType,
                supports360RA = spec.supports360RA,
                supportsSpatialSound = spec.supportsSpatial,
                supportsHeadTracking = spec.supportsHeadTracking,
                supportsEQPresets = spec.supportsEQPresets,
                supportsMultipoint = spec.supportsMultipoint,
                supportsCodecSelection = spec.supportsLDAC, // LDAC models support codec selection
                supportsButtonCustomization = spec.supportsButtonCustomization,
                supportsAutoPowerOff = spec.supportsAutoPowerOff,
                supportsVoiceGuidance = spec.supportsVoiceGuidance,
                supportsNCAlert = spec.supportsNCAlert,
                supportsWindNoiseReduction = spec.supportsWindNoiseReduction,
                supportsAmbientSoundControl = spec.supportsAmbientSoundControl || spec.supportsAdaptiveSoundControl
            )
        }
    }
}
