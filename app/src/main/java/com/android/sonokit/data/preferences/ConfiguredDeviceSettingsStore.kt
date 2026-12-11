package com.android.sonokit.data.preferences

import android.content.Context
import android.util.Log
import com.android.sonokit.driver.AncMode
import org.json.JSONArray
import org.json.JSONObject

data class SavedDeviceConfig(
    val address: String,
    val displayName: String,
    val deviceTypeName: String,
    val ancMode: AncMode = AncMode.OFF,
    val spatialAudioEnabled: Boolean = false,
    val audioBalance: Float = 0.0f,
    val limiterEnabled: Boolean = true,
    val limiterThresholdDb: Float = -1.0f,
    val dspEnabled: Boolean = true,
    val accommodationTone: String = "Balanced",
    val peqGains: List<Float> = List(31) { 0.0f },
    val leftStemAction: String = "Listening Modes",
    val rightStemAction: String = "Listening Modes",
    val stemSingleLeft: String = "Default",
    val stemSingleRight: String = "Default",
    val stemDoubleLeft: String = "Default",
    val stemDoubleRight: String = "Default",
    val stemTripleLeft: String = "Default",
    val stemTripleRight: String = "Default",
    val listeningModeCycle: Set<AncMode> = setOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE),
    val allowOffListeningMode: Boolean = true,
    val oneBudAnc: Boolean = false,
    val inEarDetection: Boolean = true,
    val automaticHeadDetection: Boolean = true,
    val conversationAwareness: Boolean = true,
    val caDuckTargetPercent: Int = 44,
    val caRelativeVolume: Boolean = true,
    val caPauseMedia: Boolean = false,
    val personalizedVolume: Boolean = true,
    val voiceIsolation: Boolean = true,
    val headTracking: Boolean = true,
    val headGestures: Boolean = true,
    val announceCalls: Boolean = true,
    val microphoneSelection: String = "Automatic",
    val pressHoldSpeed: String = "Default",
    val pressHoldDuration: String = "Default",
    val toneVolume: Int = 80,
    val caseChargingSounds: Boolean = true,
    val optimizedCharging: Boolean = false,
    val sleepDetection: Boolean = true,
    val volumeSwipe: Boolean = true,
    val volumeSwipeDuration: String = "Default",
    val digitalCrownRotation: String = "Clockwise Up",
    val callControlFlipped: Boolean = false,
    val connectAutomatically: Boolean = true,
    val customEqEnabled: Boolean = false,
    val customEqLow: Int = 50,
    val customEqMid: Int = 50,
    val customEqHigh: Int = 50,
    val adaptiveAudioSlider: Float = 50.0f
)

class ConfiguredDeviceSettingsStore(private val context: Context) {

    companion object {
        private const val TAG = "ConfiguredSettingsStore"
        private const val PREFS_NAME = "sonokit_configured_devices"
        private const val KEY_ADDRESSES = "configured_addresses"
        private const val KEY_PREFIX = "cfg_"
    }

    private val memoryCache = mutableMapOf<String, SavedDeviceConfig>()

    private fun normalize(address: String): String = address.trim().uppercase()

    fun hasAnyConfiguredDevices(): Boolean {
        if (memoryCache.isNotEmpty()) return true
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val set = prefs.getStringSet(KEY_ADDRESSES, emptySet())
            !set.isNullOrEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    fun getConfiguredAddresses(): Set<String> {
        val fromPrefs = try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getStringSet(KEY_ADDRESSES, emptySet())?.map { normalize(it) }?.toSet() ?: emptySet()
        } catch (_: Throwable) {
            emptySet()
        }
        return fromPrefs + memoryCache.keys
    }

    fun isConfigured(address: String): Boolean {
        val norm = normalize(address)
        return memoryCache.containsKey(norm) || getConfiguredAddresses().contains(norm)
    }

    fun saveConfig(config: SavedDeviceConfig) {
        val norm = normalize(config.address)
        val normalizedConfig = config.copy(address = norm)
        memoryCache[norm] = normalizedConfig
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val currentSet = prefs.getStringSet(KEY_ADDRESSES, emptySet())?.toMutableSet() ?: mutableSetOf()
            currentSet.add(norm)
            prefs.edit()
                .putStringSet(KEY_ADDRESSES, currentSet)
                .putString(KEY_PREFIX + norm, toJson(normalizedConfig).toString())
                .apply()
        } catch (e: Throwable) {
            Log.d(TAG, "Unable to persist configured device settings for $norm: ${e.message}")
        }
    }

    fun loadConfig(address: String): SavedDeviceConfig? {
        val norm = normalize(address)
        memoryCache[norm]?.let { return it }
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_PREFIX + norm, null) ?: return null
            fromJson(JSONObject(raw), norm)?.also { memoryCache[norm] = it }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed loading config for $norm: ${e.message}")
            null
        }
    }

    fun removeConfig(address: String) {
        val norm = normalize(address)
        memoryCache.remove(norm)
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val currentSet = prefs.getStringSet(KEY_ADDRESSES, emptySet())?.toMutableSet() ?: mutableSetOf()
            currentSet.remove(norm)
            currentSet.remove(address)
            prefs.edit()
                .putStringSet(KEY_ADDRESSES, currentSet)
                .remove(KEY_PREFIX + norm)
                .remove(KEY_PREFIX + address)
                .apply()
        } catch (e: Throwable) {
            Log.d(TAG, "Unable to remove configured device settings for $norm: ${e.message}")
        }
    }

    private fun toJson(c: SavedDeviceConfig): JSONObject {
        return JSONObject().apply {
            put("address", c.address)
            put("displayName", c.displayName)
            put("deviceTypeName", c.deviceTypeName)
            put("ancMode", c.ancMode.name)
            put("spatialAudioEnabled", c.spatialAudioEnabled)
            put("audioBalance", c.audioBalance.toDouble())
            put("limiterEnabled", c.limiterEnabled)
            put("limiterThresholdDb", c.limiterThresholdDb.toDouble())
            put("dspEnabled", c.dspEnabled)
            put("accommodationTone", c.accommodationTone)
            put("peqGains", JSONArray().apply { c.peqGains.forEach { put(it.toDouble()) } })
            put("leftStemAction", c.leftStemAction)
            put("rightStemAction", c.rightStemAction)
            put("stemSingleLeft", c.stemSingleLeft)
            put("stemSingleRight", c.stemSingleRight)
            put("stemDoubleLeft", c.stemDoubleLeft)
            put("stemDoubleRight", c.stemDoubleRight)
            put("stemTripleLeft", c.stemTripleLeft)
            put("stemTripleRight", c.stemTripleRight)
            put("listeningModeCycle", JSONArray().apply { c.listeningModeCycle.forEach { put(it.name) } })
            put("allowOffListeningMode", c.allowOffListeningMode)
            put("oneBudAnc", c.oneBudAnc)
            put("inEarDetection", c.inEarDetection)
            put("automaticHeadDetection", c.automaticHeadDetection)
            put("conversationAwareness", c.conversationAwareness)
            put("caDuckTargetPercent", c.caDuckTargetPercent)
            put("caRelativeVolume", c.caRelativeVolume)
            put("caPauseMedia", c.caPauseMedia)
            put("personalizedVolume", c.personalizedVolume)
            put("voiceIsolation", c.voiceIsolation)
            put("headTracking", c.headTracking)
            put("headGestures", c.headGestures)
            put("announceCalls", c.announceCalls)
            put("microphoneSelection", c.microphoneSelection)
            put("pressHoldSpeed", c.pressHoldSpeed)
            put("pressHoldDuration", c.pressHoldDuration)
            put("toneVolume", c.toneVolume)
            put("caseChargingSounds", c.caseChargingSounds)
            put("optimizedCharging", c.optimizedCharging)
            put("sleepDetection", c.sleepDetection)
            put("volumeSwipe", c.volumeSwipe)
            put("volumeSwipeDuration", c.volumeSwipeDuration)
            put("digitalCrownRotation", c.digitalCrownRotation)
            put("callControlFlipped", c.callControlFlipped)
            put("connectAutomatically", c.connectAutomatically)
            put("customEqEnabled", c.customEqEnabled)
            put("customEqLow", c.customEqLow)
            put("customEqMid", c.customEqMid)
            put("customEqHigh", c.customEqHigh)
            put("adaptiveAudioSlider", c.adaptiveAudioSlider.toDouble())
        }
    }

    private fun fromJson(obj: JSONObject, address: String): SavedDeviceConfig? {
        return try {
            val peqArr = obj.optJSONArray("peqGains")
            val gains = if (peqArr != null && peqArr.length() == 31) {
                List(31) { idx -> peqArr.optDouble(idx, 0.0).toFloat() }
            } else {
                List(31) { 0.0f }
            }
            val cycleArr = obj.optJSONArray("listeningModeCycle")
            val defaultCycle = setOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE)
            val cycleSet = if (cycleArr != null) {
                buildSet {
                    for (i in 0 until cycleArr.length()) {
                        runCatching { AncMode.valueOf(cycleArr.optString(i)) }.getOrNull()?.let { add(it) }
                    }
                }.ifEmpty { defaultCycle }
            } else {
                defaultCycle
            }
            val anc = runCatching { AncMode.valueOf(obj.optString("ancMode", "OFF")) }.getOrDefault(AncMode.OFF)

            SavedDeviceConfig(
                address = address,
                displayName = obj.optString("displayName", "Audio Device"),
                deviceTypeName = obj.optString("deviceTypeName", "GENERIC_BLUETOOTH"),
                ancMode = anc,
                spatialAudioEnabled = obj.optBoolean("spatialAudioEnabled", false),
                audioBalance = obj.optDouble("audioBalance", 0.0).toFloat(),
                limiterEnabled = obj.optBoolean("limiterEnabled", true),
                limiterThresholdDb = obj.optDouble("limiterThresholdDb", -1.0).toFloat(),
                dspEnabled = obj.optBoolean("dspEnabled", true),
                accommodationTone = obj.optString("accommodationTone", "Balanced"),
                peqGains = gains,
                leftStemAction = obj.optString("leftStemAction", "Listening Modes"),
                rightStemAction = obj.optString("rightStemAction", "Listening Modes"),
                stemSingleLeft = obj.optString("stemSingleLeft", "Default"),
                stemSingleRight = obj.optString("stemSingleRight", "Default"),
                stemDoubleLeft = obj.optString("stemDoubleLeft", "Default"),
                stemDoubleRight = obj.optString("stemDoubleRight", "Default"),
                stemTripleLeft = obj.optString("stemTripleLeft", "Default"),
                stemTripleRight = obj.optString("stemTripleRight", "Default"),
                listeningModeCycle = cycleSet,
                allowOffListeningMode = obj.optBoolean("allowOffListeningMode", true),
                oneBudAnc = obj.optBoolean("oneBudAnc", false),
                inEarDetection = obj.optBoolean("inEarDetection", true),
                automaticHeadDetection = obj.optBoolean("automaticHeadDetection", true),
                conversationAwareness = obj.optBoolean("conversationAwareness", true),
                caDuckTargetPercent = obj.optInt("caDuckTargetPercent", 44),
                caRelativeVolume = obj.optBoolean("caRelativeVolume", true),
                caPauseMedia = obj.optBoolean("caPauseMedia", false),
                personalizedVolume = obj.optBoolean("personalizedVolume", true),
                voiceIsolation = obj.optBoolean("voiceIsolation", true),
                headTracking = obj.optBoolean("headTracking", true),
                headGestures = obj.optBoolean("headGestures", true),
                announceCalls = obj.optBoolean("announceCalls", true),
                microphoneSelection = obj.optString("microphoneSelection", "Automatic"),
                pressHoldSpeed = obj.optString("pressHoldSpeed", "Default"),
                pressHoldDuration = obj.optString("pressHoldDuration", "Default"),
                toneVolume = obj.optInt("toneVolume", 80),
                caseChargingSounds = obj.optBoolean("caseChargingSounds", true),
                optimizedCharging = obj.optBoolean("optimizedCharging", false),
                sleepDetection = obj.optBoolean("sleepDetection", true),
                volumeSwipe = obj.optBoolean("volumeSwipe", true),
                volumeSwipeDuration = obj.optString("volumeSwipeDuration", "Default"),
                digitalCrownRotation = obj.optString("digitalCrownRotation", "Clockwise Up"),
                callControlFlipped = obj.optBoolean("callControlFlipped", false),
                connectAutomatically = obj.optBoolean("connectAutomatically", true),
                customEqEnabled = obj.optBoolean("customEqEnabled", false),
                customEqLow = obj.optInt("customEqLow", 50),
                customEqMid = obj.optInt("customEqMid", 50),
                customEqHigh = obj.optInt("customEqHigh", 50),
                adaptiveAudioSlider = obj.optDouble("adaptiveAudioSlider", 50.0).toFloat()
            )
        } catch (_: Throwable) {
            null
        }
    }
}
