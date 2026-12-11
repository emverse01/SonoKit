package com.android.sonokit.session

import com.android.sonokit.driver.CodecType
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.dsp.AudioDspEngine
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.scanner.AudioDeviceMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AudioSessionMonitorTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialSessionState() {
        val monitor = AudioSessionMonitor(null)
        val state = monitor.sessionState.value

        assertEquals(0, state.sessionId)
        assertFalse(state.isPlaybackActive)
        assertEquals(null, state.activeDevice)
        assertFalse(state.isDspBound)
    }

    @Test
    fun testAudioSessionIdChangedBindsDspEngine() = runTest {
        val monitor = AudioSessionMonitor(null)
        val dspEngine = AudioDspEngine(null, audioSessionId = 0)

        monitor.bindDspEngine(dspEngine)
        assertTrue(monitor.sessionState.value.isDspBound)

        val newSessionId = 42
        monitor.onAudioSessionChanged(newSessionId, isPlaybackActive = true)

        val state = monitor.sessionState.value
        assertEquals(newSessionId, state.sessionId)
        assertTrue(state.isPlaybackActive)
        assertTrue(state.isDspBound)
        assertEquals(newSessionId, dspEngine.dspState.value.audioSessionId)
    }

    @Test
    fun testActiveDeviceChangedTriggersDspRebind() = runTest {
        val monitor = AudioSessionMonitor(null)
        val dspEngine = AudioDspEngine(null, audioSessionId = 12)
        monitor.bindDspEngine(dspEngine)

        val device = AudioDeviceMetadata(
            id = "sony_1",
            name = "Sony WH-1000XM5",
            address = "AA:BB:CC:11:22:33",
            deviceType = DeviceType.SONY_MDR,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.LDAC
        )

        monitor.onActiveDeviceChanged(device)

        val state = monitor.sessionState.value
        assertNotNull(state.activeDevice)
        assertEquals("Sony WH-1000XM5", state.activeDevice?.name)
        assertEquals(CodecType.LDAC, state.activeDevice?.activeCodec)
        assertTrue(state.isDspBound)
    }

    @Test
    fun testUnbindDspEngine() {
        val monitor = AudioSessionMonitor(null)
        val dspEngine = AudioDspEngine(null, audioSessionId = 5)

        monitor.bindDspEngine(dspEngine)
        assertTrue(monitor.sessionState.value.isDspBound)

        monitor.unbindDspEngine()
        assertFalse(monitor.sessionState.value.isDspBound)
    }

    @Test
    fun testPlaybackStateChanged() {
        val monitor = AudioSessionMonitor(null)

        monitor.onPlaybackStateChanged(true)
        assertTrue(monitor.sessionState.value.isPlaybackActive)

        monitor.onPlaybackStateChanged(false)
        assertFalse(monitor.sessionState.value.isPlaybackActive)
    }
}
