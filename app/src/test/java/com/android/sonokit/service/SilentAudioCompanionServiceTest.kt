package com.android.sonokit.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SilentAudioCompanionServiceTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        SilentAudioCompanionService.clearState()
        SilentAudioCompanionService.autoConnectHandler = null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        SilentAudioCompanionService.clearState()
        SilentAudioCompanionService.autoConnectHandler = null
    }

    @Test
    fun testInitialState() {
        assertTrue(SilentAudioCompanionService.appearedDevices.value.isEmpty())
        assertEquals(CompanionAutoConnectState.Idle, SilentAudioCompanionService.autoConnectState.value)
    }

    @Test
    fun testDeviceAppearedAndSilentAutoConnectSuccess() = runTest {
        var autoConnectCalledWith: String? = null
        SilentAudioCompanionService.autoConnectHandler = { address ->
            autoConnectCalledWith = address
        }

        val testAddress = "70:35:09:AA:BB:CC"
        val service = SilentAudioCompanionService()
        service.handleDeviceAppearedInternal(testAddress)
        testScheduler.advanceUntilIdle()

        assertTrue(SilentAudioCompanionService.appearedDevices.value.contains(testAddress))
        assertEquals(testAddress, autoConnectCalledWith)

        val state = SilentAudioCompanionService.autoConnectState.value
        assertTrue(state is CompanionAutoConnectState.Connected)
        assertEquals(testAddress, (state as CompanionAutoConnectState.Connected).address)
    }

    @Test
    fun testDeviceDisappearedUpdatesState() = runTest {
        val testAddress = "F4:0F:24:99:88:77"
        val service = SilentAudioCompanionService()

        service.handleDeviceAppearedInternal(testAddress)
        testScheduler.advanceUntilIdle()
        assertTrue(SilentAudioCompanionService.appearedDevices.value.contains(testAddress))

        service.handleDeviceDisappearedInternal(testAddress)
        assertTrue(SilentAudioCompanionService.appearedDevices.value.isEmpty())

        val state = SilentAudioCompanionService.autoConnectState.value
        assertTrue(state is CompanionAutoConnectState.Disconnected)
        assertEquals(testAddress, (state as CompanionAutoConnectState.Disconnected).address)
    }

    @Test
    fun testSilentAutoConnectFailureHandledGracefully() = runTest {
        SilentAudioCompanionService.autoConnectHandler = { _ ->
            throw RuntimeException("Air-gapped Bluetooth RF link failed")
        }

        val testAddress = "11:22:33:44:55:66"
        val service = SilentAudioCompanionService()
        service.handleDeviceAppearedInternal(testAddress)
        testScheduler.advanceUntilIdle()

        val state = SilentAudioCompanionService.autoConnectState.value
        assertTrue(state is CompanionAutoConnectState.Failed)
        assertEquals(testAddress, (state as CompanionAutoConnectState.Failed).address)
        assertTrue((state as CompanionAutoConnectState.Failed).reason.contains("Air-gapped"))
    }
}
