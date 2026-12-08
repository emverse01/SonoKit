package com.android.sonokit.dsp

import android.content.Context
import android.media.audiofx.DynamicsProcessing
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioDspEngine(
    private val context: Context? = null,
    private var audioSessionId: Int = 0
) {
    companion object {
        private const val TAG = "AudioDspEngine"
        const val MIN_GAIN_DB = -12.0f
        const val MAX_GAIN_DB = 12.0f
        const val CHANNEL_COUNT = 2
    }

    private var dynamicsProcessing: DynamicsProcessing? = null

    private val _dspState = MutableStateFlow(DspState(audioSessionId = audioSessionId))
    val dspState: StateFlow<DspState> = _dspState.asStateFlow()

    private val _currentBandGains = MutableStateFlow(List(31) { 0.0f })
    val currentBandGains: StateFlow<List<Float>> = _currentBandGains.asStateFlow()

    private val _balance = MutableStateFlow(0.0f)
    val balance: StateFlow<Float> = _balance.asStateFlow()

    private val _limiterConfig = MutableStateFlow(LimiterConfig())
    val limiterConfig: StateFlow<LimiterConfig> = _limiterConfig.asStateFlow()

    init {
        initializeDsp(audioSessionId)
    }

    fun initializeDsp(sessionId: Int) {
        this.audioSessionId = sessionId
        release()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            _dspState.value = DspState(
                isSupported = false,
                audioSessionId = sessionId,
                isFallbackMode = true,
                errorMessage = "DynamicsProcessing requires API Level 28 (Android P) or higher."
            )
            Log.w(TAG, "DynamicsProcessing not supported on this Android version")
            return
        }

        try {
            createNativeDsp(sessionId)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize DynamicsProcessing audio effect: ${e.message}", e)
            dynamicsProcessing = null
            _dspState.value = DspState(
                isSupported = false,
                isEnabled = false,
                audioSessionId = sessionId,
                isFallbackMode = true,
                errorMessage = "Hardware/OS rejected DynamicsProcessing: ${e.localizedMessage}"
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun createNativeDsp(sessionId: Int) {
        val config = buildDynamicsProcessingConfig()
        dynamicsProcessing = DynamicsProcessing(0, sessionId, config).apply {
            enabled = true
        }
        _dspState.value = DspState(
            isSupported = true,
            isEnabled = true,
            audioSessionId = sessionId,
            isFallbackMode = false
        )
        Log.i(TAG, "AudioDspEngine initialized successfully for audioSessionId: $sessionId")
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun buildDynamicsProcessingConfig(): DynamicsProcessing.Config {
        val bandCount = EqFrequencies.BANDS_31.size
        val eqConfig = DynamicsProcessing.Eq(true, true, bandCount)
        for (i in 0 until bandCount) {
            val eqBand = DynamicsProcessing.EqBand(true, EqFrequencies.BANDS_31[i], 0.0f)
            eqConfig.setBand(i, eqBand)
        }

        val currentLimiter = _limiterConfig.value
        val limiter = DynamicsProcessing.Limiter(
            true,
            currentLimiter.enabled,
            0,
            currentLimiter.attackTimeMs,
            currentLimiter.releaseTimeMs,
            currentLimiter.ratio,
            currentLimiter.thresholdDb,
            0.0f
        )

        val builder = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            CHANNEL_COUNT,
            false, 0,
            false, 0,
            true, bandCount,
            true
        )

        for (channel in 0 until CHANNEL_COUNT) {
            builder.setPostEqByChannelIndex(channel, eqConfig)
            builder.setLimiterByChannelIndex(channel, limiter)
        }

        return builder.build()
    }

    fun setDspEnabled(enabled: Boolean) {
        try {
            dynamicsProcessing?.enabled = enabled
            _dspState.value = _dspState.value.copy(isEnabled = enabled)
        } catch (e: Exception) {
            Log.e(TAG, "Error setting DSP enabled state: ${e.message}")
        }
    }

    fun set31BandGains(gainsDb: List<Float>) {
        val safeGains = gainsDb.take(31).map { it.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB) }
        val paddedGains = if (safeGains.size < 31) safeGains + List(31 - safeGains.size) { 0.0f } else safeGains
        _currentBandGains.value = paddedGains

        applyGainsAndBalanceToNative()
    }

    fun setBandGain(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in 0 until 31) return
        val safeGain = gainDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
        val updated = _currentBandGains.value.toMutableList()
        updated[bandIndex] = safeGain
        _currentBandGains.value = updated

        applyGainsAndBalanceToNative()
    }

    fun setAudioBalance(balanceValue: Float) {
        val clamped = balanceValue.coerceIn(-1.0f, 1.0f)
        _balance.value = clamped

        applyGainsAndBalanceToNative()
    }

    private fun applyGainsAndBalanceToNative() {
        val dp = dynamicsProcessing ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !_dspState.value.isSupported || !dp.enabled) return

        try {
            applyGainsAndBalanceNative(dp, _currentBandGains.value, _balance.value)
        } catch (e: Exception) {
            Log.e(TAG, "Error applying gains and balance to native DSP: ${e.message}")
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun applyGainsAndBalanceNative(dp: DynamicsProcessing, gains: List<Float>, balanceVal: Float) {
        val leftOffset = if (balanceVal > 0) -balanceVal * 12.0f else 0.0f
        val rightOffset = if (balanceVal < 0) balanceVal * 12.0f else 0.0f

        for (bandIndex in gains.indices) {
            val baseGain = gains[bandIndex]
            val freq = EqFrequencies.BANDS_31[bandIndex]

            val leftBand = DynamicsProcessing.EqBand(true, freq, (baseGain + leftOffset).coerceIn(-24.0f, 12.0f))
            val rightBand = DynamicsProcessing.EqBand(true, freq, (baseGain + rightOffset).coerceIn(-24.0f, 12.0f))

            dp.setPostEqBandByChannelIndex(0, bandIndex, leftBand)
            dp.setPostEqBandByChannelIndex(1, bandIndex, rightBand)
        }
    }

    fun setLimiterThreshold(thresholdDb: Float) {
        val clamped = thresholdDb.coerceIn(-30.0f, 0.0f)
        _limiterConfig.value = _limiterConfig.value.copy(thresholdDb = clamped)
        updateLimiter()
    }

    fun setLimiterEnabled(enabled: Boolean) {
        _limiterConfig.value = _limiterConfig.value.copy(enabled = enabled)
        updateLimiter()
    }

    private fun updateLimiter() {
        val dp = dynamicsProcessing ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !_dspState.value.isSupported || !dp.enabled) return

        try {
            applyLimiterNative(dp, _limiterConfig.value)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating limiter: ${e.message}")
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun applyLimiterNative(dp: DynamicsProcessing, config: LimiterConfig) {
        val limiter = DynamicsProcessing.Limiter(
            true,
            config.enabled,
            0,
            config.attackTimeMs,
            config.releaseTimeMs,
            config.ratio,
            config.thresholdDb,
            0.0f
        )
        for (ch in 0 until CHANNEL_COUNT) {
            dp.setLimiterByChannelIndex(ch, limiter)
        }
    }

    fun release() {
        try {
            dynamicsProcessing?.apply {
                enabled = false
                release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing DynamicsProcessing: ${e.message}")
        } finally {
            dynamicsProcessing = null
        }
    }
}
