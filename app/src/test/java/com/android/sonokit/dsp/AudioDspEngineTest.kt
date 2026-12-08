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
    }
}
