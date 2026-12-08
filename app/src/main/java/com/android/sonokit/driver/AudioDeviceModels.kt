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
    AUDIO_TECHNICA_MARSHALL_SKULLCANDY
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

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class BatteryState(
    val leftEarbud: Int? = null,
    val rightEarbud: Int? = null,
    val case: Int? = null,
    val singleBattery: Int? = null
) {
    val displayString: String
        get() = when {
            leftEarbud != null && rightEarbud != null -> "L: $leftEarbud% | R: $rightEarbud%" + (case?.let { " | Case: $it%" } ?: "")
            singleBattery != null -> "$singleBattery%"
            else -> "Unknown"
        }
}

data class DriverDeviceInfo(
    val id: String,
    val name: String,
    val address: String,
    val type: DeviceType,
    val serialNumber: String = "N/A",
    val firmwareVersion: String = "1.0.0",
    val supportedAncModes: List<AncMode> = listOf(AncMode.OFF)
)
