package com.android.sonokit.driver

import com.android.sonokit.scanner.BluetoothInspector
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioDriverTest {

    @Test
    fun testAirPods4DriverFraming() = runBlocking {
        val driver = AirPods4Driver("ap4_01", "AirPods 4", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.AIRPODS4, driver.deviceType)

        val packet = driver.buildAapPacket(0x04.toByte(), byteArrayOf(0x01.toByte()))
        assertTrue(packet.size >= 5)

        val connected = driver.connect()
        assertTrue(connected)
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        val ancSet = driver.setAncMode(AncMode.ANC)
        assertTrue(ancSet)
        assertEquals(AncMode.ANC, driver.currentAncMode.value)
    }

    @Test
    fun testAppleAirPodsDriverProbingAll11Models() = runBlocking {
        val driver = AppleAirPodsDriver("ap_unified_01", "AirPods Pro 2", "AA:11:22:33:44:55")
        assertEquals(DeviceType.AIRPODS4, driver.deviceType)

        // 1. AirPods 5
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_5_A)
        var caps = driver.capabilities.value
        assertTrue(caps.contains(DeviceCapability.NoiseControl))
        assertTrue(caps.contains(DeviceCapability.VoiceIsolation))
        assertTrue(caps.contains(DeviceCapability.StemSqueezeVolumeSwipe))

        // 2. AirPods 4 (with ANC)
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_4_ANC)
        caps = driver.capabilities.value
        assertTrue(caps.contains(DeviceCapability.NoiseControl))
        assertTrue(caps.contains(DeviceCapability.ConversationAwareness))

        // 3. AirPods 4 (Base) - HIDES NoiseControl and ConversationAwareness
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_4_BASE)
        caps = driver.capabilities.value
        assertTrue(!caps.contains(DeviceCapability.NoiseControl))
        assertTrue(!caps.contains(DeviceCapability.ConversationAwareness))
        assertTrue(caps.contains(DeviceCapability.StemSqueezeVolumeSwipe))

        // 4. AirPods 3 - HIDES NoiseControl and ConversationAwareness
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_3)
        caps = driver.capabilities.value
        assertTrue(!caps.contains(DeviceCapability.NoiseControl))
        assertTrue(!caps.contains(DeviceCapability.ConversationAwareness))
        assertTrue(caps.contains(DeviceCapability.EarDetection))

        // 5. AirPods 2 - HIDES NoiseControl and ConversationAwareness
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_2)
        caps = driver.capabilities.value
        assertTrue(!caps.contains(DeviceCapability.NoiseControl))

        // 6. AirPods (1st Gen) - HIDES NoiseControl and ConversationAwareness
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_1ST_GEN)
        caps = driver.capabilities.value
        assertTrue(!caps.contains(DeviceCapability.NoiseControl))

        // 7. AirPods Pro 3
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_PRO_3)
        caps = driver.capabilities.value
        assertTrue(caps.contains(DeviceCapability.NoiseControl))
        assertTrue(caps.contains(DeviceCapability.VoiceIsolation))
        assertTrue(caps.contains(DeviceCapability.LoudSoundReduction))
        assertTrue(caps.contains(DeviceCapability.AmbientSlider))

        // 8. AirPods Pro 2
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_PRO_2)
        caps = driver.capabilities.value
        assertTrue(caps.contains(DeviceCapability.NoiseControl))
        assertTrue(caps.contains(DeviceCapability.LoudSoundReduction))

        // 9. AirPods Pro (1st Gen)
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_PRO_1ST_GEN)
        caps = driver.capabilities.value
        assertTrue(caps.contains(DeviceCapability.NoiseControl))

        // 10. AirPods Max 2
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_MAX_2)
        caps = driver.capabilities.value
        assertTrue(caps.contains(DeviceCapability.DigitalCrownRotation))
        assertTrue(caps.any { it is DeviceCapability.SingleBattery })

        // 11. AirPods Max (1st Gen)
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_MAX_1ST_GEN)
        caps = driver.capabilities.value
        assertTrue(caps.contains(DeviceCapability.DigitalCrownRotation))
        assertTrue(caps.any { it is DeviceCapability.SingleBattery })
    }

    @Test
    fun testAppleBleManufacturerDataParsing() {
        // Proximity beacon frame with Model ID 0x2014 (AirPods Pro 2)
        val sampleData = byteArrayOf(
            0x07.toByte(), 0x19.toByte(), 0x01.toByte(),
            0x20.toByte(), 0x14.toByte(), // Model ID
            0x98.toByte(), 0x82.toByte()  // Battery status nibbles
        )
        val result = AppleAirPodsDriver.parseManufacturerData(sampleData)
        assertNotNull(result)
        assertEquals(AppleAirPodsDriver.MODEL_ID_AIRPODS_PRO_2, result?.modelId)
        assertEquals("AirPods Pro 2", result?.hardwareModelName)
        assertEquals(FormFactor.EARBUDS, result?.formFactor)
    }

    @Test
    fun testAppleL2capControlHandshake() = runBlocking {
        val driver = AppleAirPodsDriver("ap_l2cap", "AirPods 5", "BB:22:33:44:55:66")
        assertEquals(16, AppleAirPodsDriver.AAP_HANDSHAKE_16_BYTES.size)
        assertEquals(8, AppleAirPodsDriver.AAP_ENABLE_NOTIFICATIONS_BYTES.size)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)
    }

    @Test
    fun testSonyMdrDriverFraming() = runBlocking {
        val driver = SonyMdrDriver("sony_01", "Sony WH-1000XM5", "11:22:33:44:55:66")
        assertEquals(DeviceType.SONY_MDR, driver.deviceType)

        val frame = driver.buildSonyFrame(0x0020, byteArrayOf(0x01.toByte()))
        assertTrue(frame.size >= 8)

        val connected = driver.connect()
        assertTrue(connected)
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)
        assertEquals(CodecType.LDAC, driver.currentCodec.value)
    }

    @Test
    fun testBoseDriverControls() = runBlocking {
        val driver = BoseDriver("bose_01", "Bose QuietComfort Ultra", "22:33:44:55:66:77")
        assertEquals(DeviceType.BOSE, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setQuietMode(true))
        assertTrue(driver.quietMode.value)

        assertTrue(driver.setAncLevel(9.0f))
        assertEquals(9.0f, driver.ancLevel.value, 0.001f)

        assertTrue(driver.setMultiPointEnabled(true))
        assertTrue(driver.multiPointEnabled.value)
    }

    @Test
    fun testGenericBluetoothDriver() = runBlocking {
        val driver = GenericBluetoothDriver("bt_01", "Galaxy Buds", "99:88:77:66:55:44")
        assertEquals(DeviceType.GENERIC_BLUETOOTH, driver.deviceType)
        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)
    }

    @Test
    fun testBoatDriverControls() = runBlocking {
        val driver = BoatDriver("boat_01", "boAt Airdopes 141", "11:22:33:44:55:AA")
        assertEquals(DeviceType.BOAT, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setBeastMode(true))
        assertTrue(driver.beastModeEnabled.value)

        assertTrue(driver.setEnxMode(true))
        assertTrue(driver.enxModeEnabled.value)

        assertNotNull(BoatDriver.GATT_BATTERY_SERVICE_UUID)
        assertNotNull(BoatDriver.GATT_BATTERY_LEVEL_CHAR_UUID)
        assertNotNull(BoatDriver.SPP_RFCOMM_UUID)
    }

    @Test
    fun testNoiseDriverControls() = runBlocking {
        val driver = NoiseDriver("noise_01", "Noise Air Buds Pro", "22:33:44:55:66:BB")
        assertEquals(DeviceType.NOISE, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)
        assertTrue(driver.hyperSyncConnected.value)

        assertTrue(driver.setQuadMicEnc(true))
        assertTrue(driver.quadMicEncEnabled.value)

        assertTrue(driver.setLowLatencyGamingMode(true))
        assertTrue(driver.lowLatencyGamingMode.value)
    }

    @Test
    fun testBoultDriverControls() = runBlocking {
        val driver = BoultDriver("boult_01", "Boult AirBass Z40", "33:44:55:66:77:CC")
        assertEquals(DeviceType.BOULT, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setCombatLowLatency(true))
        assertTrue(driver.combatLowLatencyEnabled.value)

        assertTrue(driver.setZenEnc(true))
        assertTrue(driver.zenEncEnabled.value)
    }

    @Test
    fun testIndianBrandDriverControls() = runBlocking {
        val driver = IndianBrandDriver("ind_01", "Mivi DuoPods M80", "44:55:66:77:88:DD")
        assertEquals(DeviceType.INDIAN_BRAND, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setLowLatency(true))
        assertTrue(driver.lowLatencyEnabled.value)

        assertTrue(driver.setEnc(true))
        assertTrue(driver.encEnabled.value)
    }

    @Test
    fun testSamsungDriverControls() = runBlocking {
        val driver = SamsungDriver("samsung_01", "Galaxy Buds3 Pro", "AA:BB:11:22:33:44")
        assertEquals(DeviceType.SAMSUNG, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setAncMode(AncMode.ADAPTIVE))
        assertEquals(AncMode.ADAPTIVE, driver.currentAncMode.value)

        assertTrue(driver.setVoiceDetect(true))
        assertTrue(driver.voiceDetectEnabled.value)

        assertTrue(driver.setGamingMode(true))
        assertTrue(driver.gamingModeEnabled.value)
    }

    @Test
    fun testSennheiserDriverControls() = runBlocking {
        val driver = SennheiserDriver("senn_01", "Momentum 4", "BB:CC:22:33:44:55")
        assertEquals(DeviceType.SENNHEISER, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setHighResAudio(true))
        assertTrue(driver.highResAudioEnabled.value)
        assertEquals(CodecType.APTX_HD, driver.currentCodec.value)
    }

    @Test
    fun testJBLHarmanDriverControls() = runBlocking {
        val driver = JBLHarmanDriver("jbl_01", "Tour Pro 2", "CC:DD:33:44:55:66")
        assertEquals(DeviceType.JBL_HARMAN, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setAmbientAware(true))
        assertTrue(driver.ambientAwareEnabled.value)

        assertTrue(driver.setGamingMode(true))
        assertTrue(driver.gamingModeEnabled.value)
    }

    @Test
    fun testSoundcoreDriverControls() = runBlocking {
        val driver = SoundcoreDriver("sc_01", "Space One", "DD:EE:44:55:66:77")
        assertEquals(DeviceType.SOUNDCORE, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setHearId(true))
        assertTrue(driver.hearIdEnabled.value)

        assertTrue(driver.setGamingMode(true))
        assertTrue(driver.gamingModeEnabled.value)
    }

    @Test
    fun testNothingCMFDriverControls() = runBlocking {
        val driver = NothingCMFDriver("nth_01", "Nothing Ear (2)", "EE:FF:55:66:77:88")
        assertEquals(DeviceType.NOTHING_CMF, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setLowLagMode(true))
        assertTrue(driver.lowLagMode.value)
    }

    @Test
    fun testOnePlusOppoDriverControls() = runBlocking {
        val driver = OnePlusOppoDriver("op_01", "OnePlus Buds Pro 2", "FF:AA:66:77:88:99")
        assertEquals(DeviceType.ONEPLUS_OPPO, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setGoldenSound(true))
        assertTrue(driver.goldenSoundEnabled.value)
    }

    @Test
    fun testRealmeDriverControls() = runBlocking {
        val driver = RealmeDriver("rm_01", "Realme Buds Air 6 Pro", "00:11:77:88:99:AA")
        assertEquals(DeviceType.REALME, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setGameMode(true))
        assertTrue(driver.gameModeEnabled.value)
    }

    @Test
    fun testAudiophileDriverControls() = runBlocking {
        val driver = AudioTechnicaMarshallSkullcandyDriver("aud_01", "Skullcandy Crusher ANC 2", "11:22:88:99:AA:BB")
        assertEquals(DeviceType.AUDIO_TECHNICA_MARSHALL_SKULLCANDY, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setCrusherHapticBass(75.0f))
        assertEquals(75.0f, driver.crusherHapticBass.value, 0.001f)
    }

    @Test
    fun testDeviceTypeHeuristics() {
        val typeAirPods = BluetoothInspector.inferDeviceType("AirPods Pro 2", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.AIRPODS4, typeAirPods)

        val typeSony = BluetoothInspector.inferDeviceType("WH-1000XM5", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.SONY_MDR, typeSony)

        val typeBose = BluetoothInspector.inferDeviceType("Bose QuietComfort Ultra", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.BOSE, typeBose)

        val typeSamsung = BluetoothInspector.inferDeviceType("Galaxy Buds3 Pro", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.SAMSUNG, typeSamsung)

        val typeSennheiser = BluetoothInspector.inferDeviceType("Sennheiser Momentum 4", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.SENNHEISER, typeSennheiser)

        val typeSoundcore = BluetoothInspector.inferDeviceType("Soundcore Space One", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.SOUNDCORE, typeSoundcore)

        val typeNothing = BluetoothInspector.inferDeviceType("Nothing Ear (2)", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.NOTHING_CMF, typeNothing)

        val typeOnePlus = BluetoothInspector.inferDeviceType("OnePlus Buds Pro 2", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.ONEPLUS_OPPO, typeOnePlus)

        val typeRealme = BluetoothInspector.inferDeviceType("Realme Buds Air 6 Pro", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.REALME, typeRealme)

        val typeSkullcandy = BluetoothInspector.inferDeviceType("Skullcandy Crusher ANC 2", "AA:BB:CC:DD:EE:FF")
        assertEquals(DeviceType.AUDIO_TECHNICA_MARSHALL_SKULLCANDY, typeSkullcandy)

        // Indian Brands
        assertEquals(DeviceType.BOAT, BluetoothInspector.inferDeviceType("boAt Airdopes 141", "AA:BB:CC:DD:EE:FF"))
        assertEquals(DeviceType.BOAT, BluetoothInspector.inferDeviceType("boAt Rockerz 255", "AA:BB:CC:DD:EE:FF"))
        assertEquals(DeviceType.NOISE, BluetoothInspector.inferDeviceType("Noise Air Buds VS102", "AA:BB:CC:DD:EE:FF"))
        assertEquals(DeviceType.BOULT, BluetoothInspector.inferDeviceType("Boult Audio AirBass Z40", "AA:BB:CC:DD:EE:FF"))
        assertEquals(DeviceType.INDIAN_BRAND, BluetoothInspector.inferDeviceType("Mivi DuoPods K7", "AA:BB:CC:DD:EE:FF"))
        assertEquals(DeviceType.INDIAN_BRAND, BluetoothInspector.inferDeviceType("pTron Bassbuds Urban", "AA:BB:CC:DD:EE:FF"))
        assertEquals(DeviceType.INDIAN_BRAND, BluetoothInspector.inferDeviceType("Crossbeats Torq", "AA:BB:CC:DD:EE:FF"))
        assertEquals(DeviceType.INDIAN_BRAND, BluetoothInspector.inferDeviceType("Fire-Boltt FirePods", "AA:BB:CC:DD:EE:FF"))
        assertEquals(DeviceType.INDIAN_BRAND, BluetoothInspector.inferDeviceType("Zebronics ZEB-Sound Bomb", "AA:BB:CC:DD:EE:FF"))
        assertEquals(DeviceType.INDIAN_BRAND, BluetoothInspector.inferDeviceType("Wings Phantom 500", "AA:BB:CC:DD:EE:FF"))
    }
}
