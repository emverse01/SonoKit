package com.android.sonokit.dsp

import android.content.Context
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.sin

class AudioDspEngine(
    private val context: Context? = null,
    private var audioSessionId: Int = 0
) {
    companion object {
        private const val TAG = "AudioDspEngine"
        const val MIN_GAIN_DB = -12.0f
        const val MAX_GAIN_DB = 12.0f
        const val CHANNEL_COUNT = 2
        private const val SPATIAL_ANGLE_THRESHOLD_DEG = 1.5f
        private const val SPATIAL_UPDATE_INTERVAL_MS = 35L
        private const val MAX_SPATIAL_ILD_DB = 10.5f

        internal fun balanceGainOffsets(balanceVal: Float): Pair<Float, Float> {
            val leftDb = when {
                balanceVal >= 0.98f -> -60.0f
                balanceVal > 0.0f -> -balanceVal * 42.0f
                else -> 0.0f
            }
            val rightDb = when {
                balanceVal <= -0.98f -> -60.0f
                balanceVal < 0.0f -> balanceVal * 42.0f
                else -> 0.0f
            }
            return leftDb to rightDb
        }

        internal fun computeChannelInputGainsDb(
            balanceVal: Float,
            spatialMode: SpatialAudioMode,
            yawDegrees: Float
        ): Pair<Float, Float> {
            val (balLeft, balRight) = balanceGainOffsets(balanceVal)
            if (spatialMode != SpatialAudioMode.HEAD_TRACKED) {
                return balLeft to balRight
            }
            val clampedYaw = yawDegrees.coerceIn(-90.0f, 90.0f)
            val pan = sin(Math.toRadians(clampedYaw.toDouble())).toFloat()
            val spatialLeft = if (pan < 0.0f) pan * MAX_SPATIAL_ILD_DB else 0.0f
            val spatialRight = if (pan > 0.0f) -pan * MAX_SPATIAL_ILD_DB else 0.0f
            return (balLeft + spatialLeft).coerceIn(-60.0f, 0.0f) to
                (balRight + spatialRight).coerceIn(-60.0f, 0.0f)
        }

        internal fun computeChannelBandGainsDb(
            baseGains: List<Float>,
            spatialMode: SpatialAudioMode,
            yawDegrees: Float,
            pitchDegrees: Float
        ): Pair<List<Float>, List<Float>> {
            val bandCount = EqFrequencies.BANDS_31.size
            if (spatialMode == SpatialAudioMode.OFF) {
                val safe = List(bandCount) { idx ->
                    baseGains.getOrElse(idx) { 0.0f }.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
                }
                return safe to safe
            }

            val clampedYaw = yawDegrees.coerceIn(-90.0f, 90.0f)
            val pan = if (spatialMode == SpatialAudioMode.HEAD_TRACKED) {
                sin(Math.toRadians(clampedYaw.toDouble())).toFloat()
            } else {
                0.0f
            }
            val absPan = abs(pan)
            val farIsRight = pan > 0.0f
            val farIsLeft = pan < 0.0f
            val elev = if (spatialMode == SpatialAudioMode.HEAD_TRACKED) {
                pitchDegrees.coerceIn(-45.0f, 45.0f) / 45.0f
            } else {
                0.0f
            }

            val leftOut = ArrayList<Float>(bandCount)
            val rightOut = ArrayList<Float>(bandCount)

            for (i in 0 until bandCount) {
                val base = baseGains.getOrElse(i) { 0.0f }
                val stageOffset = when (i) {
                    in 7..11 -> 1.0f   // 100-250 Hz room/chest warmth
                    in 12..15 -> -0.8f // 315-630 Hz de-box
                    in 19..22 -> -1.2f // 1.6-3.15 kHz out-of-head externalization dip
                    in 25..28 -> 2.2f  // 6.3-12.5 kHz pinna/air stage width
                    else -> 0.0f
                }
                val elevOffset = if (i in 25..28) elev * 1.5f else 0.0f

                var leftExtra = stageOffset + elevOffset
                var rightExtra = stageOffset + elevOffset

                if (absPan > 0.001f) {
                    val shadowAtten = when (i) {
                        in 18..19 -> -1.5f * absPan // 1.25-1.6 kHz
                        in 20..23 -> -4.0f * absPan // 2.0-4.0 kHz
                        in 24..28 -> -7.5f * absPan // 5.0-12.5 kHz
                        in 29..30 -> -8.5f * absPan // 16-20 kHz
                        else -> 0.0f
                    }
                    val nearPinnaBoost = if (i in 21..25) 1.8f * absPan else 0.0f
                    if (farIsRight) {
                        rightExtra += shadowAtten
                        leftExtra += nearPinnaBoost
                    } else if (farIsLeft) {
                        leftExtra += shadowAtten
                        rightExtra += nearPinnaBoost
                    }
                }

                leftOut.add((base + leftExtra).coerceIn(MIN_GAIN_DB, MAX_GAIN_DB))
                rightOut.add((base + rightExtra).coerceIn(MIN_GAIN_DB, MAX_GAIN_DB))
            }
            return leftOut to rightOut
        }
    }

    private var dynamicsProcessing: DynamicsProcessing? = null
    private var virtualizer: Virtualizer? = null
    private val sessionEffects = ConcurrentHashMap<Int, DynamicsProcessing>()

    private val _dspState = MutableStateFlow(DspState(audioSessionId = audioSessionId))
    val dspState: StateFlow<DspState> = _dspState.asStateFlow()

    private val _currentBandGains = MutableStateFlow(List(31) { 0.0f })
    val currentBandGains: StateFlow<List<Float>> = _currentBandGains.asStateFlow()

    private val _balance = MutableStateFlow(0.0f)
    val balance: StateFlow<Float> = _balance.asStateFlow()

    private val _limiterConfig = MutableStateFlow(LimiterConfig())
    val limiterConfig: StateFlow<LimiterConfig> = _limiterConfig.asStateFlow()

    private val _spatialAudioMode = MutableStateFlow(SpatialAudioMode.OFF)
    val spatialAudioMode: StateFlow<SpatialAudioMode> = _spatialAudioMode.asStateFlow()

    private val _attachedSessionIds = MutableStateFlow<Set<Int>>(emptySet())
    val attachedSessionIds: StateFlow<Set<Int>> = _attachedSessionIds.asStateFlow()

    @Volatile
    private var headYawDegrees: Float = 0.0f
    @Volatile
    private var headPitchDegrees: Float = 0.0f
    @Volatile
    private var lastAppliedYawDegrees: Float = 0.0f
    @Volatile
    private var lastAppliedPitchDegrees: Float = 0.0f
    @Volatile
    private var lastSpatialUpdateMs: Long = 0L

    init {
        initializeDsp(audioSessionId)
    }

    fun initializeDsp(sessionId: Int) {
        this.audioSessionId = sessionId
        releasePrimaryEffect()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            _dspState.value = DspState(
                isSupported = false,
                audioSessionId = sessionId,
                isFallbackMode = true,
                errorMessage = "DynamicsProcessing requires API Level 28 (Android P) or higher.",
                spatialAudioMode = _spatialAudioMode.value
            )
            Log.w(TAG, "DynamicsProcessing not supported on this Android version")
            return
        }

        try {
            createNativeDsp(sessionId)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize DynamicsProcessing audio effect for session $sessionId: ${e.message}", e)
            dynamicsProcessing = null
            _dspState.value = DspState(
                isSupported = false,
                isEnabled = false,
                audioSessionId = sessionId,
                isFallbackMode = true,
                errorMessage = "Hardware/OS rejected DynamicsProcessing: ${e.localizedMessage}",
                spatialAudioMode = _spatialAudioMode.value
            )
        }
    }

    fun syncActiveSessions(activeMediaSessionIds: Set<Int>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return

        // Always keep session 0 (global output mixer) plus all active media playback sessions (> 0)
        val desiredIds = (activeMediaSessionIds.filter { it > 0 } + 0).toSet()

        // Remove stale extra session effects that are no longer active
        val iterator = sessionEffects.entries.iterator()
        while (iterator.hasNext()) {
            val (sid, dp) = iterator.next()
            if (sid !in desiredIds || sid == audioSessionId) {
                try {
                    dp.enabled = false
                    dp.release()
                } catch (_: Exception) {
                }
                iterator.remove()
            }
        }

        // Attach DynamicsProcessing to every missing desired session
        val dspShouldBeEnabled = _dspState.value.isEnabled
        for (sid in desiredIds) {
            if (sid == audioSessionId) {
                if (dynamicsProcessing == null) {
                    try {
                        createNativeDsp(sid)
                    } catch (e: Exception) {
                        Log.w(TAG, "Unable to attach primary DynamicsProcessing to session $sid: ${e.message}")
                    }
                } else if (dspShouldBeEnabled) {
                    try {
                        dynamicsProcessing?.let { dp ->
                            applyGainsAndBalanceNative(dp, _currentBandGains.value, _balance.value)
                            applyLimiterNative(dp, _limiterConfig.value)
                        }
                    } catch (_: Exception) {
                    }
                }
                continue
            }
            if (!sessionEffects.containsKey(sid)) {
                try {
                    val dp = DynamicsProcessing(0, sid, buildDynamicsProcessingConfig()).apply {
                        enabled = dspShouldBeEnabled
                    }
                    if (dspShouldBeEnabled) {
                        applyGainsAndBalanceNative(dp, _currentBandGains.value, _balance.value)
                        applyLimiterNative(dp, _limiterConfig.value)
                    }
                    sessionEffects[sid] = dp
                    Log.i(TAG, "Attached DynamicsProcessing to active audio session: $sid")
                } catch (e: Exception) {
                    Log.w(TAG, "Unable to attach DynamicsProcessing to session $sid: ${e.message}")
                }
            } else if (dspShouldBeEnabled) {
                try {
                    sessionEffects[sid]?.let { dp ->
                        applyGainsAndBalanceNative(dp, _currentBandGains.value, _balance.value)
                        applyLimiterNative(dp, _limiterConfig.value)
                    }
                } catch (_: Exception) {
                }
            }
        }
        updateAttachedSessionsState()
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun createNativeDsp(sessionId: Int) {
        val shouldEnable = _dspState.value.isEnabled
        val config = buildDynamicsProcessingConfig()
        val dp = DynamicsProcessing(0, sessionId, config).apply {
            enabled = shouldEnable
        }
        if (shouldEnable) {
            applyGainsAndBalanceNative(dp, _currentBandGains.value, _balance.value)
            applyLimiterNative(dp, _limiterConfig.value)
        }
        dynamicsProcessing = dp
        syncVirtualizerState(sessionId)
        _dspState.value = DspState(
            isSupported = true,
            isEnabled = shouldEnable,
            audioSessionId = sessionId,
            isFallbackMode = false,
            spatialAudioMode = _spatialAudioMode.value
        )
        updateAttachedSessionsState()
        Log.i(TAG, "AudioDspEngine initialized successfully for audioSessionId: $sessionId")
    }

    private fun syncVirtualizerState(sessionId: Int = this.audioSessionId) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val shouldUseVirtualizer = _dspState.value.isEnabled && _spatialAudioMode.value == SpatialAudioMode.FIXED
        if (!shouldUseVirtualizer) {
            try {
                virtualizer?.enabled = false
            } catch (_: Throwable) {
            }
            return
        }
        try {
            val virt = virtualizer ?: Virtualizer(0, sessionId).also { virtualizer = it }
            if (virt.strengthSupported) {
                virt.setStrength(550.toShort())
            }
            virt.enabled = true
        } catch (e: Throwable) {
            Log.d(TAG, "Virtualizer unavailable on session $sessionId: ${e.message}")
            try {
                virtualizer?.release()
            } catch (_: Throwable) {
            }
            virtualizer = null
        }
    }

    private fun updateAttachedSessionsState() {
        val active = buildSet {
            if (dynamicsProcessing != null) add(audioSessionId)
            addAll(sessionEffects.keys)
        }
        _attachedSessionIds.value = active
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun buildDynamicsProcessingConfig(): DynamicsProcessing.Config {
        val bandCount = EqFrequencies.BANDS_31.size
        val mode = _spatialAudioMode.value
        val (leftInputGain, rightInputGain) = computeChannelInputGainsDb(_balance.value, mode, headYawDegrees)
        val (leftBands, rightBands) = computeChannelBandGainsDb(
            baseGains = _currentBandGains.value,
            spatialMode = mode,
            yawDegrees = headYawDegrees,
            pitchDegrees = headPitchDegrees
        )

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

        val inputGains = listOf(leftInputGain, rightInputGain)
        val channelBands = listOf(leftBands, rightBands)
        for (channel in 0 until CHANNEL_COUNT) {
            builder.setInputGainByChannelIndex(channel, inputGains[channel])
            val eqConfig = DynamicsProcessing.Eq(true, true, bandCount)
            for (i in 0 until bandCount) {
                val eqBand = DynamicsProcessing.EqBand(
                    true,
                    EqFrequencies.BANDS_31[i],
                    channelBands[channel][i]
                )
                eqConfig.setBand(i, eqBand)
            }
            builder.setPostEqByChannelIndex(channel, eqConfig)
            builder.setLimiterByChannelIndex(channel, limiter)
        }

        return builder.build()
    }

    fun setDspEnabled(enabled: Boolean) {
        try {
            dynamicsProcessing?.enabled = enabled
            sessionEffects.values.forEach { dp ->
                try {
                    dp.enabled = enabled
                } catch (_: Exception) {
                }
            }
            _dspState.value = _dspState.value.copy(isEnabled = enabled)
            syncVirtualizerState()
            if (enabled) {
                applyGainsAndBalanceToNative()
                updateLimiter()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting DSP enabled state: ${e.message}")
        }
    }

    fun setSpatialAudioMode(mode: SpatialAudioMode) {
        if (_spatialAudioMode.value == mode) return
        _spatialAudioMode.value = mode
        _dspState.value = _dspState.value.copy(spatialAudioMode = mode)
        if (mode != SpatialAudioMode.HEAD_TRACKED) {
            headYawDegrees = 0.0f
            headPitchDegrees = 0.0f
            lastAppliedYawDegrees = 0.0f
            lastAppliedPitchDegrees = 0.0f
        }
        if (mode != SpatialAudioMode.OFF && !_dspState.value.isEnabled) {
            setDspEnabled(true)
        } else {
            syncVirtualizerState()
            applyGainsAndBalanceToNative()
        }
        lastSpatialUpdateMs = System.currentTimeMillis()
    }

    fun updateHeadOrientation(yawDegrees: Float, pitchDegrees: Float) {
        headYawDegrees = yawDegrees.coerceIn(-90.0f, 90.0f)
        headPitchDegrees = pitchDegrees.coerceIn(-45.0f, 45.0f)
        if (_spatialAudioMode.value != SpatialAudioMode.HEAD_TRACKED) return

        val now = System.currentTimeMillis()
        val deltaYaw = abs(headYawDegrees - lastAppliedYawDegrees)
        val deltaPitch = abs(headPitchDegrees - lastAppliedPitchDegrees)
        if ((deltaYaw < SPATIAL_ANGLE_THRESHOLD_DEG && deltaPitch < SPATIAL_ANGLE_THRESHOLD_DEG) ||
            (now - lastSpatialUpdateMs < SPATIAL_UPDATE_INTERVAL_MS)
        ) {
            return
        }
        lastAppliedYawDegrees = headYawDegrees
        lastAppliedPitchDegrees = headPitchDegrees
        lastSpatialUpdateMs = now
        applyGainsAndBalanceToNative()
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
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !_dspState.value.isSupported || !_dspState.value.isEnabled) return

        val allEffects = buildList {
            dynamicsProcessing?.let { add(it) }
            addAll(sessionEffects.values)
        }
        allEffects.forEach { dp ->
            try {
                if (dp.enabled) {
                    applyGainsAndBalanceNative(dp, _currentBandGains.value, _balance.value)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error applying gains and balance to native DSP: ${e.message}")
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun applyGainsAndBalanceNative(dp: DynamicsProcessing, gains: List<Float>, balanceVal: Float) {
        val mode = _spatialAudioMode.value
        val (leftInputGain, rightInputGain) = computeChannelInputGainsDb(balanceVal, mode, headYawDegrees)
        dp.setInputGainbyChannel(0, leftInputGain)
        dp.setInputGainbyChannel(1, rightInputGain)

        val (leftBands, rightBands) = computeChannelBandGainsDb(
            baseGains = gains,
            spatialMode = mode,
            yawDegrees = headYawDegrees,
            pitchDegrees = headPitchDegrees
        )
        for (bandIndex in 0 until EqFrequencies.BANDS_31.size) {
            val freq = EqFrequencies.BANDS_31[bandIndex]
            dp.setPostEqBandByChannelIndex(0, bandIndex, DynamicsProcessing.EqBand(true, freq, leftBands[bandIndex]))
            dp.setPostEqBandByChannelIndex(1, bandIndex, DynamicsProcessing.EqBand(true, freq, rightBands[bandIndex]))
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
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !_dspState.value.isSupported || !_dspState.value.isEnabled) return

        val allEffects = buildList {
            dynamicsProcessing?.let { add(it) }
            addAll(sessionEffects.values)
        }
        allEffects.forEach { dp ->
            try {
                if (dp.enabled) {
                    applyLimiterNative(dp, _limiterConfig.value)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error updating limiter: ${e.message}")
            }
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

    private fun releasePrimaryEffect() {
        try {
            virtualizer?.apply {
                enabled = false
                release()
            }
        } catch (_: Throwable) {
        } finally {
            virtualizer = null
        }
        try {
            dynamicsProcessing?.apply {
                enabled = false
                release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing primary DynamicsProcessing: ${e.message}")
        } finally {
            dynamicsProcessing = null
        }
        updateAttachedSessionsState()
    }

    fun release() {
        releasePrimaryEffect()
        sessionEffects.values.forEach { dp ->
            try {
                dp.enabled = false
                dp.release()
            } catch (_: Exception) {
            }
        }
        sessionEffects.clear()
        updateAttachedSessionsState()
    }
}
