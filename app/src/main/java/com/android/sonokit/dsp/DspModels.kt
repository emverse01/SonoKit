package com.android.sonokit.dsp

enum class SpatialAudioMode {
    OFF,
    FIXED,
    HEAD_TRACKED
}

data class DspState(
    val isSupported: Boolean = true,
    val isEnabled: Boolean = true,
    val audioSessionId: Int = 0,
    val isFallbackMode: Boolean = false,
    val errorMessage: String? = null,
    val spatialAudioMode: SpatialAudioMode = SpatialAudioMode.OFF
)

data class LimiterConfig(
    val enabled: Boolean = true,
    val thresholdDb: Float = -1.0f,
    val attackTimeMs: Float = 1.0f,
    val releaseTimeMs: Float = 50.0f,
    val ratio: Float = 10.0f
)

object EqFrequencies {
    val BANDS_31: List<Float> = listOf(
        20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f,
        200f, 250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f,
        2000f, 2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
    )
}
