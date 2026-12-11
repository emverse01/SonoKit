package com.android.sonokit.scanner

import android.content.Intent
import com.android.sonokit.driver.BatteryState
import com.android.sonokit.driver.CodecType
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.network.ConnectionState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioDeviceScannerTest {

    @Test
    fun testBluetoothInspectorCodecDetection() {
        assertEquals(CodecType.AAC, BluetoothInspector.determineCodec(1))
        assertEquals(CodecType.LDAC, BluetoothInspector.determineCodec(4))
        assertEquals(CodecType.LC3, BluetoothInspector.determineCodec(5))
        assertEquals(CodecType.APTX, BluetoothInspector.determineCodec(2))

        assertEquals(CodecType.AAC, BluetoothInspector.determineCodec(deviceName = "AirPods Pro", deviceType = DeviceType.AIRPODS4))
        assertEquals(CodecType.LDAC, BluetoothInspector.determineCodec(deviceName = "Sony WH-1000XM5", deviceType = DeviceType.SONY_MDR))
        assertEquals(CodecType.PCM_HIRES, BluetoothInspector.determineCodec(deviceName = "USB Audio DAC", deviceType = DeviceType.WIRED))
    }

    @Test
    fun testBluetoothInspectorDeviceTypeInference() {
        assertEquals(DeviceType.AIRPODS4, BluetoothInspector.inferDeviceType("AirPods Max", "70:35:09:11:22:33"))
        assertEquals(DeviceType.SONY_MDR, BluetoothInspector.inferDeviceType("WH-1000XM4", "00:11:22:33:44:55"))
        assertEquals(DeviceType.WIRED, BluetoothInspector.inferDeviceType("Wired Headset", "WIRED_PORT_1"))
        assertEquals(DeviceType.BOSE, BluetoothInspector.inferDeviceType("Bose QC45", "11:22:33:44:55:66"))
        assertEquals(DeviceType.SAMSUNG, BluetoothInspector.inferDeviceType("Galaxy Buds2 Pro", "99:88:77:66:55:44"))
    }

    @Test
    fun testBluetoothInspectorBatteryExtraction() {
        val batteryFromBle = BluetoothInspector.extractBatteryState(null, byteArrayOf(0x50)) // 80%
        assertEquals(80, batteryFromBle.singleBattery)

        val batteryFromOverride = BluetoothInspector.extractBatteryState(batteryLevelOverride = 95)
        assertEquals(95, batteryFromOverride.singleBattery)
    }

    @Test
    fun testCleanInitialScannerState() = runTest {
        val scanner = AudioDeviceScanner(null)
        val devices = scanner.scannedDevices.value
        assertTrue(devices.isEmpty())

        val testDev = AudioDeviceMetadata(
            id = "70:35:09:11:22:33",
            name = "AirPods 4",
            address = "70:35:09:11:22:33",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            rssi = -55,
            activeCodec = CodecType.AAC,
            batteryState = BatteryState(leftEarbud = 95, rightEarbud = 92, case = 80)
        )
        scanner.injectDevice(testDev)

        val updatedDevices = scanner.scannedDevices.value
        assertEquals(1, updatedDevices.size)
        val airPods = updatedDevices.first()
        assertEquals(DeviceType.AIRPODS4, airPods.deviceType)
        assertEquals(CodecType.AAC, airPods.activeCodec)
        assertEquals(ConnectionState.CONNECTED, airPods.connectionState)
        assertEquals(95, airPods.batteryState.leftEarbud)
    }

    @Test
    fun testScannerDeviceInjectionAndActiveRouting() = runTest {
        val scanner = AudioDeviceScanner(null)
        val testDev = AudioDeviceMetadata(
            id = "test_mac_1",
            name = "Sony WH-1000XM5 Test",
            address = "AA:BB:CC:DD:EE:FF",
            deviceType = DeviceType.SONY_MDR,
            connectionState = ConnectionState.CONNECTED,
            rssi = -55,
            activeCodec = CodecType.LDAC,
            batteryState = BatteryState(singleBattery = 90)
        )

        scanner.injectDevice(testDev)

        val devices = scanner.scannedDevices.value
        val dev = devices.find { it.address == "AA:BB:CC:DD:EE:FF" }
        assertNotNull(dev)
        assertEquals("Sony WH-1000XM5 Test", dev?.name)
        assertEquals(CodecType.LDAC, dev?.activeCodec)
        assertEquals(ConnectionState.CONNECTED, dev?.connectionState)

        val active = scanner.activeRoutingDevice.value
        assertNotNull(active)
        assertEquals("AA:BB:CC:DD:EE:FF", active?.address)
    }

    @Test
    fun testWiredHeadsetPluggedBroadcastHandling() = runTest {
        val scanner = AudioDeviceScanner(null)

        val event = BroadcastEvent(
            action = Intent.ACTION_HEADSET_PLUG,
            state = 1,
            name = "Studio Headphones"
        )

        scanner.processBroadcastEvent(event)

        val active = scanner.activeRoutingDevice.value
        assertNotNull(active)
        assertEquals(DeviceType.WIRED, active?.deviceType)
        assertEquals("Studio Headphones", active?.name)
        assertEquals(CodecType.PCM_HIRES, active?.activeCodec)
        assertTrue(scanner.lastRoutingEvent.value?.contains("HEADSET_PLUGGED") == true)
    }

    @Test
    fun testAudioBecomingNoisyDisconnectsActiveDevice() = runTest {
        val scanner = AudioDeviceScanner(null)
        val testDev = AudioDeviceMetadata(
            id = "dev_1",
            name = "AirPods 4 Custom",
            address = "70:35:09:00:11:22",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED
        )
        scanner.injectDevice(testDev)
        assertNotNull(scanner.activeRoutingDevice.value)

        val noisyEvent = BroadcastEvent(action = "android.media.AUDIO_BECOMING_NOISY")
        scanner.processBroadcastEvent(noisyEvent)

        assertNull(scanner.activeRoutingDevice.value)
        val dev = scanner.scannedDevices.value.find { it.address == testDev.address }
        assertEquals(ConnectionState.DISCONNECTED, dev?.connectionState)
        assertEquals("AUDIO_BECOMING_NOISY", scanner.lastRoutingEvent.value)
    }

    @Test
    fun testBluetoothAclConnectionBroadcastHandling() = runTest {
        val scanner = AudioDeviceScanner(null)

        val aclEvent = BroadcastEvent(
            action = "android.bluetooth.device.action.ACL_CONNECTED",
            address = "99:88:77:66:55:44",
            name = "Galaxy Buds2 Pro",
            batteryLevel = 88
        )

        scanner.processBroadcastEvent(aclEvent)

        val active = scanner.activeRoutingDevice.value
        assertNotNull(active)
        assertEquals("99:88:77:66:55:44", active?.address)
        assertEquals("Galaxy Buds2 Pro", active?.name)
        assertEquals(ConnectionState.CONNECTED, active?.connectionState)
        assertEquals(88, active?.batteryState?.singleBattery)
    }

    @Test
    fun testRealTimeHardwareBrandMatching() = runTest {
        val appleBrand = com.android.sonokit.ui.catalog.sampleAudioBrands.find { it.id == "apple" }!!
        val sonyBrand = com.android.sonokit.ui.catalog.sampleAudioBrands.find { it.id == "sony" }!!
        val boseBrand = com.android.sonokit.ui.catalog.sampleAudioBrands.find { it.id == "bose" }!!

        val devices = listOf(
            AudioDeviceMetadata(
                id = "dev_apple",
                name = "AirPods Max Studio",
                address = "AA:BB:CC:11:22:33",
                deviceType = DeviceType.AIRPODS4,
                connectionState = ConnectionState.CONNECTED
            ),
            AudioDeviceMetadata(
                id = "dev_sony",
                name = "Sony WH-1000XM5",
                address = "11:22:33:44:55:66",
                deviceType = DeviceType.SONY_MDR,
                connectionState = ConnectionState.DISCONNECTED
            )
        )

        val appMockContext = android.app.Application()

        // Apple brand has connected AirPods Max Studio -> should match!
        val appleMatch = com.android.sonokit.ui.catalog.findMatchingConnectedDevice(appleBrand, devices, appMockContext)
        assertNotNull(appleMatch)
        assertEquals("AirPods Max Studio", appleMatch?.name)

        // Sony brand has a device, but it is DISCONNECTED -> should return null
        val sonyMatch = com.android.sonokit.ui.catalog.findMatchingConnectedDevice(sonyBrand, devices, appMockContext)
        assertNull(sonyMatch)

        // Bose brand has no matching devices -> should return null
        val boseMatch = com.android.sonokit.ui.catalog.findMatchingConnectedDevice(boseBrand, devices, appMockContext)
        assertNull(boseMatch)
    }
}
