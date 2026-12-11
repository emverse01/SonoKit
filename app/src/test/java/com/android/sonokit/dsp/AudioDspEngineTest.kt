package com.android.sonokit.dsp

import org.junit.Assert.*
import org.junit.Test

class AudioDspEngineTest {

    @Test
    fun test31BandsFrequencyCount() {
        assertEquals(31, EqFrequencies.BANDS_31.size)
        assertEquals(20f, EqFrequencies.BANDS_31.first(), 0.1f)
        assertEquals(20000f, EqFrequencies.BANDS_31.last(), 0.1f)
    }

    @Test
    fun testLimiterConfigDefaults() {
        val config = LimiterConfig()
        assertTrue(config.enabled)
        assertEquals(-1.0f, config.thresholdDb, 0.01f)
        assertEquals(10.0f, config.ratio, 0.01f)
    }

    @Test
    fun testDspStateDefaults() {
        val state = DspState()
        assertTrue(state.isSupported)
        assertTrue(state.isEnabled)
        assertEquals(0, state.audioSessionId)
        assertFalse(state.isFallbackMode)
        assertNull(state.errorMessage)
        assertEquals(SpatialAudioMode.OFF, state.spatialAudioMode)
    }

    @Test
    fun testSpatialAudioFixedSoundstageCurve() {
        val flat = List(31) { 0.0f }
        val (leftInput, rightInput) = AudioDspEngine.computeChannelInputGainsDb(
            balanceVal = 0.0f,
            spatialMode = SpatialAudioMode.FIXED,
            yawDegrees = 35.0f
        )
        assertEquals(0.0f, leftInput, 0.01f)
        assertEquals(0.0f, rightInput, 0.01f)

        val (leftBands, rightBands) = AudioDspEngine.computeChannelBandGainsDb(
            baseGains = flat,
            spatialMode = SpatialAudioMode.FIXED,
            yawDegrees = 35.0f,
            pitchDegrees = 20.0f
        )
        assertEquals(leftBands, rightBands)
        assertTrue(leftBands[8] > 0.5f)   // 125 Hz warmth
        assertTrue(leftBands[21] < -0.5f) // 2.5 kHz dip
        assertTrue(leftBands[26] > 1.5f)  // 8 kHz air/stage
    }

    @Test
    fun testSpatialAudioHeadTrackedPanAndHeadShadow() {
        val base = List(31) { 11.5f }
        val (leftOff, rightOff) = AudioDspEngine.computeChannelBandGainsDb(
            baseGains = base,
            spatialMode = SpatialAudioMode.OFF,
            yawDegrees = 45.0f,
            pitchDegrees = 0.0f
        )
        assertEquals(11.5f, leftOff[26], 0.01f)
        assertEquals(11.5f, rightOff[26], 0.01f)

        // Turning head right (+45 deg): contralateral right ear attenuated in level and high frequencies
        val (leftInRightTurn, rightInRightTurn) = AudioDspEngine.computeChannelInputGainsDb(
            balanceVal = 0.0f,
            spatialMode = SpatialAudioMode.HEAD_TRACKED,
            yawDegrees = 45.0f
        )
        assertEquals(0.0f, leftInRightTurn, 0.01f)
        assertTrue(rightInRightTurn < -5.0f)

        val (leftBandsRightTurn, rightBandsRightTurn) = AudioDspEngine.computeChannelBandGainsDb(
            baseGains = List(31) { 0.0f },
            spatialMode = SpatialAudioMode.HEAD_TRACKED,
            yawDegrees = 45.0f,
            pitchDegrees = 0.0f
        )
        // High-frequency head-shadowing lowers contralateral (right) ear relative to left ear
        assertTrue(leftBandsRightTurn[26] > rightBandsRightTurn[26] + 3.0f)

        // Turning head left (-45 deg) mirrors to left ear attenuation
        val (leftInLeftTurn, rightInLeftTurn) = AudioDspEngine.computeChannelInputGainsDb(
            balanceVal = 0.0f,
            spatialMode = SpatialAudioMode.HEAD_TRACKED,
            yawDegrees = -45.0f
        )
        assertTrue(leftInLeftTurn < -5.0f)
        assertEquals(0.0f, rightInLeftTurn, 0.01f)

        // All bands stay safely clamped within [-12, +12] dB
        val (clampedLeft, clampedRight) = AudioDspEngine.computeChannelBandGainsDb(
            baseGains = base,
            spatialMode = SpatialAudioMode.HEAD_TRACKED,
            yawDegrees = 90.0f,
            pitchDegrees = 45.0f
        )
        assertTrue(clampedLeft.all { it in AudioDspEngine.MIN_GAIN_DB..AudioDspEngine.MAX_GAIN_DB })
        assertTrue(clampedRight.all { it in AudioDspEngine.MIN_GAIN_DB..AudioDspEngine.MAX_GAIN_DB })
    }
}
