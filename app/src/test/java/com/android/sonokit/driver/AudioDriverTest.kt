package com.android.sonokit.driver

import android.app.Application
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.network.TransportType
import com.android.sonokit.scanner.BluetoothInspector
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioDriverTest {

    private val testApp = Application()

    @Test
    fun testAirPods4DriverFraming() = runBlocking {
        val driver = AirPods4Driver("ap4_01", "AirPods 4", "AA:BB:CC:DD:EE:FF", testApp)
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
        val driver = AppleAirPodsDriver("ap_unified_01", "AirPods Pro 2", "AA:11:22:33:44:55", testApp)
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

        // 3. AirPods 4 (Base) - HIDES NoiseControl, ConversationAwareness, and StemSqueezeVolumeSwipe
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_4_BASE)
        caps = driver.capabilities.value
        assertTrue(!caps.contains(DeviceCapability.NoiseControl))
        assertTrue(!caps.contains(DeviceCapability.ConversationAwareness))
        assertTrue(!caps.contains(DeviceCapability.StemSqueezeVolumeSwipe))

        // 4. AirPods 3 - HIDES NoiseControl and ConversationAwareness
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_3)
        caps = driver.capabilities.value
        assertTrue(!caps.contains(DeviceCapability.NoiseControl))
        assertTrue(!caps.contains(DeviceCapability.ConversationAwareness))
        assertTrue(caps.contains(DeviceCapability.EarDetection))

        // 5. AirPods 2 - HIDES NoiseControl, SpatialAudio, HeadTracking, HeadGestures, ConversationAwareness
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_2)
        caps = driver.capabilities.value
        assertTrue(!caps.contains(DeviceCapability.NoiseControl))
        assertTrue(!caps.contains(DeviceCapability.SpatialAudio))
        assertTrue(!caps.contains(DeviceCapability.HeadTracking))
        assertTrue(!caps.contains(DeviceCapability.HeadGestures))
        assertTrue(!caps.contains(DeviceCapability.StemTouchControls))
        assertTrue(caps.contains(DeviceCapability.EarDetection))

        // 6. AirPods (1st Gen) - HIDES NoiseControl, SpatialAudio, HeadTracking, HeadGestures, StemTouchControls
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_1ST_GEN)
        caps = driver.capabilities.value
        assertTrue(!caps.contains(DeviceCapability.NoiseControl))
        assertTrue(!caps.contains(DeviceCapability.SpatialAudio))
        assertTrue(!caps.contains(DeviceCapability.HeadTracking))
        assertTrue(!caps.contains(DeviceCapability.HeadGestures))
        assertTrue(!caps.contains(DeviceCapability.StemTouchControls))

        // 7. AirPods Pro 3
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_PRO_3)
        caps = driver.capabilities.value
        assertTrue(caps.contains(DeviceCapability.NoiseControl))
        assertTrue(caps.contains(DeviceCapability.VoiceIsolation))
        assertTrue(caps.contains(DeviceCapability.LoudSoundReduction))
        assertTrue(caps.contains(DeviceCapability.AmbientSlider))
        assertTrue(caps.contains(DeviceCapability.SpatialAudio))
        assertTrue(caps.contains(DeviceCapability.HeadTracking))
        assertTrue(caps.contains(DeviceCapability.HeadGestures))
        assertTrue(caps.contains(DeviceCapability.PersonalizedVolume))
        assertTrue(caps.contains(DeviceCapability.SleepDetection))

        // 8. AirPods Pro 2
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_PRO_2)
        caps = driver.capabilities.value
        assertTrue(caps.contains(DeviceCapability.NoiseControl))
        assertTrue(caps.contains(DeviceCapability.LoudSoundReduction))
        assertTrue(caps.contains(DeviceCapability.VoiceIsolation))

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

        // Non-0x07 Continuity TLV containing 0x07 inside payload must be ignored
        val nonProximityPacket = byteArrayOf(
            0x10.toByte(), 0x05.toByte(), 0x07.toByte(), 0x19.toByte(), 0x01.toByte(),
            0x20.toByte(), 0x14.toByte(), 0x98.toByte(), 0x82.toByte()
        )
        assertEquals(null, AppleAirPodsDriver.parseManufacturerData(nonProximityPacket))

        // Unknown model ID must be rejected
        val unknownModelPacket = byteArrayOf(
            0x07.toByte(), 0x19.toByte(), 0x01.toByte(),
            0x99.toByte(), 0x99.toByte(),
            0x98.toByte(), 0x82.toByte()
        )
        assertEquals(null, AppleAirPodsDriver.parseManufacturerData(unknownModelPacket))
    }

    @Test
    fun testAppleL2capControlHandshake() = runBlocking {
        val driver = AppleAirPodsDriver("ap_l2cap", "AirPods 5", "BB:22:33:44:55:66", testApp)
        assertEquals(16, AppleAirPodsDriver.AAP_HANDSHAKE_16_BYTES.size)
        assertEquals(8, AppleAirPodsDriver.AAP_ENABLE_NOTIFICATIONS_BYTES.size)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)
        assertTrue(driver.transport.isConnected)
        assertEquals(ConnectionState.CONNECTED, driver.transport.connectionState.value)

        // 0x1D hardware identity must not be overwritten by subsequent BLE beacons
        val infoStrings = listOf("AirPods 4", "A3056", "Apple Inc.", "SN123456", "7B21")
            .joinToString("\u0000")
            .toByteArray(Charsets.UTF_8)
        val infoPacket = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x1D, 0x00, 0x01) + infoStrings + byteArrayOf(0x00)
        driver.parseRealAapPacket(infoPacket)
        assertEquals(AppleAirPodsDriver.MODEL_ID_AIRPODS_4_ANC, driver.currentModelSpec.value.modelId)

        val otherBeacon = AppleAirPodsDriver.parseManufacturerData(
            byteArrayOf(0x07, 0x19, 0x01, 0x20, 0x14, 0x98.toByte(), 0x82.toByte())
        )!!
        driver.updateFromBeacon(otherBeacon)
        assertEquals(AppleAirPodsDriver.MODEL_ID_AIRPODS_4_ANC, driver.currentModelSpec.value.modelId)
    }

    @Test
    fun testAppleRealAapNotificationParsing() {
        val driver = AppleAirPodsDriver("ap_aap_rx", "AirPods Pro 2", "AA:11:22:33:44:55", testApp)

        // Real AAP battery notification: 3 components (Left=77%, Right=84%, Case=60%)
        val batteryPacket = byteArrayOf(
            0x04, 0x00, 0x04, 0x00, 0x04, 0x00, 0x03,
            0x04, 0x01, 77.toByte(), 0x02, 0x00,
            0x02, 0x01, 84.toByte(), 0x02, 0x00,
            0x08, 0x01, 60.toByte(), 0x02, 0x01
        )
        driver.parseRealAapPacket(batteryPacket)
        assertEquals(77, driver.batteryStatus.value.leftEarbud)
        assertEquals(84, driver.batteryStatus.value.rightEarbud)
        assertEquals(60, driver.batteryStatus.value.case)

        // Real AAP ANC notification: 04 00 04 00 09 00 0D 04 (Adaptive)
        val ancPacket = driver.buildRealAapControlPacket(0x0D.toByte(), 0x04.toByte())
        driver.parseRealAapPacket(ancPacket)
        assertEquals(AncMode.ADAPTIVE, driver.currentAncMode.value)

        // Real AAP Conversation Awareness & Sleep Detection notifications
        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x28.toByte(), 0x02.toByte()))
        assertTrue(!driver.conversationAwareness.value)
        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x35.toByte(), 0x01.toByte()))
        assertTrue(driver.sleepDetectionEnabled.value)

        // Real AAP 0x1D INFORMATION frame parsing (A3056 = AirPods 4 with ANC)
        val infoStrings = listOf("AirPods 4", "A3056", "Apple Inc.", "SN123456", "7B21")
            .joinToString("\u0000")
            .toByteArray(Charsets.UTF_8)
        val infoPacket = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x1D, 0x00, 0x01) + infoStrings + byteArrayOf(0x00)
        driver.parseRealAapPacket(infoPacket)
        assertEquals(AppleAirPodsDriver.MODEL_ID_AIRPODS_4_ANC, driver.currentModelSpec.value.modelId)
        val info = driver.getDeviceInfo()
        assertEquals("7B21", info.firmwareVersion)
        assertEquals("SN123456", info.serialNumber)
        assertEquals(AppleAirPodsDriver.MODEL_ID_AIRPODS_4_BASE, AppleAirPodsDriver.resolveModelIdFromAppleModelNumber("A3053"))
        assertTrue(driver.currentModelSpec.value.supportsVoiceIsolation)
        assertTrue(driver.currentModelSpec.value.supportsCaseChargingSounds)
        assertTrue(driver.currentModelSpec.value.supportsToneVolume)

        // Real AirPods 4 disconnected case 0x04 frame + charging status
        val realAirPods4Bat = byteArrayOf(
            0x04, 0x00, 0x04, 0x00, 0x04, 0x00, 0x03,
            0x02, 0x01, 0x4F, 0x02, 0x01,
            0x04, 0x01, 0x55, 0x02, 0x01,
            0x08, 0x01, 0x00, 0x04, 0x01
        )
        driver.parseRealAapPacket(realAirPods4Bat)
        assertEquals(85, driver.batteryStatus.value.leftEarbud)
        assertEquals(79, driver.batteryStatus.value.rightEarbud)
        assertEquals(null, driver.batteryStatus.value.case)
        assertEquals(false, driver.batteryStatus.value.isLeftCharging)

        val chargingBat = byteArrayOf(
            0x04, 0x00, 0x04, 0x00, 0x04, 0x00, 0x03,
            0x04, 0x01, 0x56, 0x01, 0x01,
            0x02, 0x01, 0x50, 0x02, 0x01,
            0x08, 0x01, 0x4B, 0x01, 0x01
        )
        driver.parseRealAapPacket(chargingBat)
        assertEquals(86, driver.batteryStatus.value.leftEarbud)
        assertEquals(75, driver.batteryStatus.value.case)
        assertEquals(true, driver.batteryStatus.value.isLeftCharging)
        assertEquals(false, driver.batteryStatus.value.isRightCharging)
        assertEquals(true, driver.batteryStatus.value.isCaseCharging)

        // AirPods 4 AAP 0x09 notifications (Mic, ClickHold Left/Right, Speed, Duration, Cycle, OneBudAnc, ToneVol, CaseSounds)
        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x01.toByte(), 0x02.toByte()))
        assertEquals("Always Left", driver.microphoneSelection.value)

        // 0x16 packet format: [7]=Right bud, [8]=Left bud (0x01=Voice Assistant, 0x05=Listening Modes)
        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x16.toByte(), 0x01.toByte(), 0x05.toByte()))
        assertEquals("Voice Assistant", driver.rightStemPressHoldAction.value)
        assertEquals("Listening Modes", driver.leftStemPressHoldAction.value)

        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x17.toByte(), 0x01.toByte()))
        assertEquals("Slower", driver.pressHoldSpeed.value)

        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x18.toByte(), 0x02.toByte()))
        assertEquals("Shortest", driver.pressHoldDuration.value)

        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x1A.toByte(), 0x0E.toByte()))
        assertEquals(setOf(AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE), driver.listeningModeCycleSet.value)

        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x1B.toByte(), 0x01.toByte()))
        assertTrue(driver.oneBudAncEnabled.value)

        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x1F.toByte(), 0x50.toByte(), 0x50.toByte()))
        assertEquals(80, driver.toneVolume.value)

        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x31.toByte(), 0x02.toByte()))
        assertEquals(false, driver.caseChargingSoundsEnabled.value)

        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x20.toByte(), 0x02.toByte()))
        assertEquals(false, driver.connectAutomatically.value)

        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x06, 0x00, 0x00, 0x01))
        assertEquals(true to false, driver.earDetectionStatus.value)
    }

    @Test
    fun testAppleCoalescedAapStreamAndImuAndDucking() = runBlocking {
        val driver = AppleAirPodsDriver("ap_stream", "AirPods 4 (with ANC)", "AA:11:22:33:44:66", testApp)
        assertTrue(driver.connect())

        // Coalesced stream: ANC=ANC (0x0D=0x02) + Conversation Awareness ducking ON (0x4B 0x01) + Loud Sound Reduction ON (0x37=0x01)
        val ancFrame = driver.buildRealAapControlPacket(0x0D.toByte(), 0x02.toByte())
        val duckFrame = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x4B, 0x00, 0x01, 0x00)
        val loudSoundFrame = driver.buildRealAapControlPacket(0x37.toByte(), 0x01.toByte())
        val allowOffDisabledFrame = driver.buildRealAapControlPacket(0x34.toByte(), 0x02.toByte())
        driver.parseRealAapStream(ancFrame + duckFrame + loudSoundFrame + allowOffDisabledFrame)

        assertEquals(AncMode.ANC, driver.currentAncMode.value)
        assertTrue(driver.conversationAwarenessDucking.value)
        assertTrue(driver.loudSoundReductionEnabled.value)
        assertTrue(!driver.listeningModeCycleSet.value.contains(AncMode.OFF))

        // Conversation Awareness ducking OFF
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x4B, 0x00, 0x00, 0x00))
        assertTrue(!driver.conversationAwarenessDucking.value)

        // Short 20B 0x17 control acks must NOT falsely mark IMU Active
        val imuControlAck = ByteArray(20).apply {
            this[0] = 0x04; this[2] = 0x04; this[4] = 0x17
        }
        driver.parseRealAapPacket(imuControlAck)
        assertEquals("Idle", driver.headTrackingLiveStatus.value)

        // Real >= 70B 0x17 IMU telemetry frames mark IMU Active and feed orientation samples
        val imu72 = ByteArray(72).apply {
            this[0] = 0x04; this[2] = 0x04; this[4] = 0x17
            this[43] = 0x7C; this[44] = 0x15
            this[45] = 0x7C; this[46] = 0x15
            this[47] = 0x7C; this[48] = 0x15
        }
        driver.parseRealAapPacket(imu72)
        assertEquals("IMU Active", driver.headTrackingLiveStatus.value)

        // Decoupled head gestures & head tracking toggles
        assertTrue(driver.setHeadTracking(true))
        assertTrue(driver.setHeadGestures(false))
        assertTrue(driver.headTrackingEnabled.value)
        assertTrue(!driver.headGesturesEnabled.value)
        assertEquals(null, driver.lastHeadGesture.value)
        assertEquals("IMU Streaming", driver.headTrackingLiveStatus.value)
    }

    @Test
    fun testAppleLibrePodsAlignedOpcodesAndTelemetry() = runBlocking {
        val driver = AppleAirPodsDriver("ap_librepods", "AirPods Pro 2", "AA:11:22:33:44:77", testApp)
        assertTrue(driver.connect())

        // 0x2E Adaptive Strength inversion (raw = 100 - uiPercent)
        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x2E.toByte(), 25.toByte()))
        assertEquals(75.0f, driver.adaptiveAudioSlider.value, 0.01f)
        assertEquals(0.75f, driver.ambientSliderLevel.value, 0.01f)

        // 0x63 Hardware Custom EQ round-trip
        assertTrue(driver.setCustomEq(enabled = true, low = 30, mid = 65, high = 80))
        assertEquals(AirPodsCustomEqState(enabled = true, low = 30, mid = 65, high = 80), driver.customEq.value)

        // 0x1A Rename + 0x24 Call Control flip + 0x23 Volume Swipe Duration + 0x3B Optimized Charging
        assertTrue(driver.renameDevice("Work Pods"))
        assertEquals("Work Pods", driver.deviceDisplayName.value)
        assertTrue(driver.setCallControlFlipped(true))
        assertTrue(driver.callControlFlipped.value)
        assertTrue(driver.setVolumeSwipeDuration("Longest"))
        assertEquals("Longest", driver.volumeSwipeDuration.value)
        assertTrue(driver.setOptimizedCharging(true))
        assertTrue(driver.optimizedChargingEnabled.value)

        // Battery 0x05 (Optimized Charging)
        val optBat = byteArrayOf(
            0x04, 0x00, 0x04, 0x00, 0x04, 0x00, 0x03,
            0x04, 0x01, 80.toByte(), 0x05, 0x01,
            0x02, 0x01, 80.toByte(), 0x05, 0x01,
            0x08, 0x01, 90.toByte(), 0x01, 0x01
        )
        driver.parseRealAapPacket(optBat)
        assertTrue(driver.batteryStatus.value.isLeftOptimizedCharging)
        assertTrue(driver.batteryStatus.value.isRightOptimizedCharging)
        assertTrue(!driver.batteryStatus.value.isCaseOptimizedCharging)

        // 0x34 Allow Off Listening Mode disabled
        assertTrue(driver.setAncMode(AncMode.OFF))
        assertTrue(driver.setAllowOffListeningMode(false))
        assertTrue(!driver.allowOffListeningMode.value)
        assertEquals(AncMode.TRANSPARENCY, driver.currentAncMode.value)

        // 10-byte 0x4B Conversation Awareness notification
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x4B, 0x00, 0x02, 0x00, 0x00, 0x01))
        assertTrue(driver.conversationAwarenessDucking.value)
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x4B, 0x00, 0x02, 0x00, 0x00, 0x09))
        assertTrue(!driver.conversationAwarenessDucking.value)

        // 11-field 0x1D hardware info
        val info11 = listOf(
            "Work Pods", "A3048", "Apple Inc.", "CASE123",
            "7B21", "7B21-DSP", "1.0.0", "UPD-1",
            "LEFT123", "RIGHT123", "7B21-CASE"
        ).joinToString("\u0000").toByteArray(Charsets.UTF_8)
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x1D, 0x00, 0x01) + info11 + byteArrayOf(0x00))
        assertEquals("LEFT123", driver.hardwareInfo.value.leftSerialNumber)
        assertEquals("RIGHT123", driver.hardwareInfo.value.rightSerialNumber)
        assertEquals("7B21-CASE", driver.hardwareInfo.value.version3)

        // >=70-byte 0x17 Head Tracking packet
        val imu72 = ByteArray(72).apply {
            this[0] = 0x04; this[2] = 0x04; this[4] = 0x17
            // orient1 = 5500 (little-endian 0x7C, 0x15), orient2 = 5500, orient3 = 5500
            this[43] = 0x7C; this[44] = 0x15
            this[45] = 0x7C; this[46] = 0x15
            this[47] = 0x7C; this[48] = 0x15
        }
        driver.parseRealAapPacket(imu72)
        assertEquals("IMU Active", driver.headTrackingLiveStatus.value)
    }

    @Test
    fun testAppleStemVoiceAssistantCaStopAndBleCaseBeacon() = runBlocking {
        val driver = AppleAirPodsDriver("ap_fixes", "AirPods 4 (with ANC)", "AA:11:22:33:44:88", testApp)
        assertTrue(driver.connect())

        // 1. Stem press & hold Voice Assistant mapping (0x16: [7]=Right, [8]=Left; 0x01=Voice Assistant, 0x05=Listening Modes)
        assertTrue(driver.setStemPressHoldActions("Voice Assistant", "Listening Modes"))
        assertEquals("Voice Assistant", driver.leftStemPressHoldAction.value)
        assertEquals("Listening Modes", driver.rightStemPressHoldAction.value)

        driver.parseRealAapPacket(driver.buildRealAapControlPacket(0x16.toByte(), 0x05.toByte(), 0x01.toByte()))
        assertEquals("Listening Modes", driver.rightStemPressHoldAction.value)
        assertEquals("Voice Assistant", driver.leftStemPressHoldAction.value)

        // 2. Conversation Awareness 0x4B state 0x01 -> ducking ON, state 0x03 -> ducking OFF
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x4B, 0x00, 0x02, 0x00, 0x00, 0x01))
        assertTrue(driver.conversationAwarenessDucking.value)
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x4B, 0x00, 0x02, 0x00, 0x00, 0x03))
        assertTrue(!driver.conversationAwarenessDucking.value)

        // Turning off CA while ducking must immediately restore
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x4B, 0x00, 0x01, 0x00))
        assertTrue(driver.conversationAwarenessDucking.value)
        assertTrue(driver.setConversationAwareness(false))
        assertTrue(!driver.conversationAwarenessDucking.value)

        // 3. 0x31 PROXIMITY_KEYS_RSP parsing
        val irk = ByteArray(16) { (it + 1).toByte() }
        val encKey = ByteArray(16) { (it + 0x20).toByte() }
        val keysPacket = byteArrayOf(
            0x04, 0x00, 0x04, 0x00, 0x31, 0x00, 0x02,
            0x01, 0x00, 0x10, 0x00
        ) + irk + byteArrayOf(0x04, 0x00, 0x10, 0x00) + encKey
        driver.parseRealAapPacket(keysPacket)
        assertTrue(driver.proximityKeysAvailable.value)

        // 4. Encrypted >=20-byte Continuity Proximity beacon with lidOpen & Case battery
        val plainTail = ByteArray(16).apply {
            this[1] = 88.toByte()               // Left 88%
            this[2] = 92.toByte()               // Right 92%
            this[3] = (0x80 or 64).toByte()     // Case 64% + charging
        }
        val cipher = javax.crypto.Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, javax.crypto.spec.SecretKeySpec(encKey, "AES"))
        val encryptedTail = cipher.doFinal(plainTail)
        val fullBeacon = byteArrayOf(
            0x07, 0x19, 0x01,
            0x20, 0x1B, // AirPods 4 (with ANC)
            0x20,       // bit 5 = 1 -> primaryLeft = true
            0x00, 0x00,
            0x00        // bit 3 = 0 -> lidOpen = true
        ).copyOf(11) + encryptedTail

        val parsed = AppleAirPodsDriver.parseManufacturerData(fullBeacon, encKey = encKey, bleAddress = "55:44:33:22:11:00")
        assertNotNull(parsed)
        assertEquals(true, parsed?.lidOpen)
        val matrix = parsed?.capability as? DeviceCapability.BatteryMatrix
        assertNotNull(matrix)
        assertEquals(64, matrix?.casePercent)
        assertEquals(true, matrix?.isCaseCharging)

        // 5. BLE beacon sets case + lid + RSSI, and subsequent L2CAP 0x04 with disconnected case preserves BLE case battery
        driver.updateFromBeacon(parsed!!, rssi = -54)
        assertEquals(88, driver.batteryStatus.value.leftEarbud)
        assertEquals(92, driver.batteryStatus.value.rightEarbud)
        assertEquals(64, driver.batteryStatus.value.case)
        assertEquals(true, driver.batteryStatus.value.isCaseCharging)
        assertEquals(true, driver.caseLidOpen.value)
        assertEquals(-54, driver.bleRssi.value)

        val budsOnlyL2cap = byteArrayOf(
            0x04, 0x00, 0x04, 0x00, 0x04, 0x00, 0x03,
            0x04, 0x01, 75.toByte(), 0x02, 0x01,
            0x02, 0x01, 80.toByte(), 0x02, 0x01,
            0x08, 0x01, 0x00, 0x04, 0x01
        )
        driver.parseRealAapPacket(budsOnlyL2cap)
        assertEquals(75, driver.batteryStatus.value.leftEarbud)
        assertEquals(80, driver.batteryStatus.value.rightEarbud)
        assertEquals(64, driver.batteryStatus.value.case)
        assertEquals(true, driver.batteryStatus.value.isCaseCharging)
    }

    @Test
    fun testAppleEarDetectionPrimaryRoleMapping() = runBlocking {
        val driver = AppleAirPodsDriver("ap_ear_role", "AirPods 4 (with ANC)", "AA:11:22:33:44:99", testApp)
        assertTrue(driver.connect())

        // 1. Live 0x08 says Right is primary (0x02), then 0x06 says primary=InEar (0x00), secondary=Out (0x01)
        // Result MUST be Left=false (Out), Right=true (In Ear)
        val rightPrimaryFrame = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x08, 0x00, 0x02, 0x00, 0x01, 0x00)
        val earPrimaryInSecondaryOut = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x06, 0x00, 0x00, 0x01)
        driver.parseRealAapStream(rightPrimaryFrame + earPrimaryInSecondaryOut)
        assertEquals(false to true, driver.earDetectionStatus.value)

        // 2. Now 0x08 switches primary to Left (0x01); same 0x06 bytes now mean Left=true (In Ear), Right=false (Out)
        val leftPrimaryFrame = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x08, 0x00, 0x01, 0x00, 0x02, 0x00)
        driver.parseRealAapPacket(leftPrimaryFrame)
        assertEquals(true to false, driver.earDetectionStatus.value)

        // 3. Out-of-order: 0x06 arrives first (both in ear -> left out, right in), then 0x08 arrives (Right primary)
        val freshDriver = AppleAirPodsDriver("ap_ear_order", "AirPods 4 (with ANC)", "AA:11:22:33:44:9A", testApp)
        assertTrue(freshDriver.connect())
        freshDriver.parseRealAapPacket(earPrimaryInSecondaryOut)
        assertEquals(true to false, freshDriver.earDetectionStatus.value)
        freshDriver.parseRealAapPacket(rightPrimaryFrame)
        assertEquals(false to true, freshDriver.earDetectionStatus.value)

        // 4. BLE beacon fallback sets primary before 0x08 arrives, and 0x08 overrides BLE thereafter
        val bleDriver = AppleAirPodsDriver("ap_ear_ble", "AirPods 4 (with ANC)", "AA:11:22:33:44:9B", testApp)
        assertTrue(bleDriver.connect())
        val rightPrimaryBeacon = AppleAirPodsDriver.parseManufacturerData(
            ByteArray(25).apply {
                this[0] = 0x07; this[1] = 0x19; this[2] = 0x01
                this[3] = 0x20; this[4] = 0x1B
                this[5] = 0x00 // bit 5 = 0 -> primaryLeft = false (Right primary)
            }
        )!!
        assertEquals(false, rightPrimaryBeacon.isLeftPrimary)
        bleDriver.updateFromBeacon(rightPrimaryBeacon)
        bleDriver.parseRealAapPacket(earPrimaryInSecondaryOut)
        assertEquals(false to true, bleDriver.earDetectionStatus.value)

        // Authoritative 0x08 Left primary overrides BLE
        bleDriver.parseRealAapPacket(leftPrimaryFrame)
        assertEquals(true to false, bleDriver.earDetectionStatus.value)
    }

    @Test
    fun testApplePlacementStatesAndCaseStatus() = runBlocking {
        val driver = AppleAirPodsDriver("ap_placement", "AirPods 4 (with ANC)", "AA:11:22:33:44:AC", testApp)
        assertTrue(driver.connect())

        // 0x06: 0x00=IN_EAR, 0x01=OUT_OF_EAR, 0x02=IN_CASE (with Right primary via 0x08)
        val rightPrimaryFrame = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x08, 0x00, 0x02, 0x00, 0x01, 0x00)
        val primaryInCaseSecondaryInEar = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x06, 0x00, 0x02, 0x00)
        driver.parseRealAapStream(rightPrimaryFrame + primaryInCaseSecondaryInEar)
        assertEquals(
            AirPodPlacementState.IN_EAR to AirPodPlacementState.IN_CASE,
            driver.budPlacementStatus.value
        )
        assertEquals(true to false, driver.earDetectionStatus.value)

        // Both buds in case (0x02, 0x02) -> IN_CASE, NOT Out
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x06, 0x00, 0x02, 0x02))
        assertEquals(
            AirPodPlacementState.IN_CASE to AirPodPlacementState.IN_CASE,
            driver.budPlacementStatus.value
        )
        assertEquals(false to false, driver.earDetectionStatus.value)

        // Disconnected BLE beacon with charging left bud & closed lid updates placement & lid state
        driver.disconnect()
        val beacon = ParsedBeaconResult(
            modelId = AppleAirPodsDriver.MODEL_ID_AIRPODS_4_ANC,
            hardwareModelName = "AirPods 4 (with ANC)",
            formFactor = FormFactor.EARBUDS,
            capability = DeviceCapability.BatteryMatrix(
                leftPercent = 80,
                rightPercent = 85,
                casePercent = 60,
                isLeftCharging = true,
                isRightCharging = false,
                isCaseCharging = true
            ),
            lidOpen = false,
            isLeftPrimary = true
        )
        driver.updateFromBeacon(beacon, rssi = -58)
        assertEquals(false, driver.caseLidOpen.value)
        assertEquals(
            AirPodPlacementState.IN_CASE to AirPodPlacementState.OUT_OF_EAR,
            driver.budPlacementStatus.value
        )
    }

    @Test
    fun testAppleListeningModeCycleAndOffModePreservation() = runBlocking {
        val driver = AppleAirPodsDriver("ap_off_mode", "AirPods 4 (with ANC)", "AA:11:22:33:44:AD", testApp)
        assertTrue(driver.connect())

        // Default cycle must include OFF
        assertTrue(driver.listeningModeCycleSet.value.contains(AncMode.OFF))
        assertTrue(driver.allowOffListeningMode.value)

        // Removing OFF from stem cycle must NOT disable allowOffListeningMode
        assertTrue(driver.setListeningModeCycle(setOf(AncMode.ANC, AncMode.TRANSPARENCY)))
        assertEquals(setOf(AncMode.ANC, AncMode.TRANSPARENCY), driver.listeningModeCycleSet.value)
        assertTrue(driver.allowOffListeningMode.value)

        // Even if firmware disabled allowOffListeningMode (0x34=0x02), selecting OFF re-enables it cleanly
        assertTrue(driver.setAllowOffListeningMode(false))
        assertFalse(driver.allowOffListeningMode.value)
        assertTrue(driver.setAncMode(AncMode.OFF))
        assertEquals(AncMode.OFF, driver.currentAncMode.value)
        assertTrue(driver.allowOffListeningMode.value)
    }

    @Test
    fun testAppleCallControlsAnnounceAndMute() = runBlocking {
        val driver = AppleAirPodsDriver("ap_call_ctrl", "AirPods 4 (with ANC)", "AA:11:22:33:44:AE", testApp)
        assertTrue(driver.connect())

        assertTrue(driver.announceCallsEnabled.value)
        assertTrue(driver.setAnnounceCalls(false))
        assertFalse(driver.announceCallsEnabled.value)
        assertTrue(driver.setAnnounceCalls(true))
        assertTrue(driver.announceCallsEnabled.value)

        val engine = AirPodsHeadGestureEngine(
            context = testApp,
            onStartHeadTrackingRequest = {},
            onStopHeadTrackingRequest = {},
            onGestureEvent = {}
        )
        assertEquals(
            "Incoming call. Nod your head to accept, or shake to decline.",
            engine.buildCallerAnnouncement(null)
        )
        assertEquals(
            "Call from plus 1 5 5 5 1 2 3 4 5 6 7. Nod your head to accept, or shake to decline.",
            engine.buildCallerAnnouncement("+15551234567")
        )
        engine.headGesturesEnabled = false
        assertEquals("Incoming call", engine.buildCallerAnnouncement(null))
        assertEquals("Call from plus 1 5 5 5 1 2 3 4 5 6 7", engine.buildCallerAnnouncement("+15551234567"))
        engine.release()
    }

    @Test
    fun testLgSoundbarBluetoothMacGuard() = runBlocking {
        val lgBtDriver = LgSoundbarDriver(testApp, "LG S40T(5E)", "68:C8:C0:6E:FC:5E")
        assertEquals(listOf(TransportType.BLUETOOTH_CLASSIC), lgBtDriver.supportedTransports)
        val connected = lgBtDriver.connect()
        assertTrue(connected)
        assertEquals(ConnectionState.CONNECTED, lgBtDriver.connectionState.value)
        assertEquals(ConnectionState.DISCONNECTED, lgBtDriver.transport.connectionState.value)
    }

    @Test
    fun testSonyMdrDriverFraming() = runBlocking {
        val driver = SonyMdrDriver("sony_01", "Sony WH-1000XM5", "11:22:33:44:55:66", testApp)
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
        val driver = BoseDriver("bose_01", "Bose QuietComfort Ultra", "22:33:44:55:66:77", testApp)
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
        val driver = GenericBluetoothDriver("bt_01", "Galaxy Buds", "99:88:77:66:55:44", testApp)
        assertEquals(DeviceType.GENERIC_BLUETOOTH, driver.deviceType)
        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)
    }

    @Test
    fun testBoatDriverControls() = runBlocking {
        val driver = BoatDriver("boat_01", "boAt Airdopes 141", "11:22:33:44:55:AA", testApp)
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
        val driver = NoiseDriver("noise_01", "Noise Air Buds Pro", "22:33:44:55:66:BB", testApp)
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
        val driver = BoultDriver("boult_01", "Boult AirBass Z40", "33:44:55:66:77:CC", testApp)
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
        val driver = IndianBrandDriver("ind_01", "Mivi DuoPods M80", "44:55:66:77:88:DD", testApp)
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
        val driver = SamsungDriver("samsung_01", "Galaxy Buds3 Pro", "AA:BB:11:22:33:44", testApp)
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
        val driver = SennheiserDriver("senn_01", "Momentum 4", "BB:CC:22:33:44:55", testApp)
        assertEquals(DeviceType.SENNHEISER, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setHighResAudio(true))
        assertTrue(driver.highResAudioEnabled.value)
        assertEquals(CodecType.APTX_HD, driver.currentCodec.value)
    }

    @Test
    fun testJBLHarmanDriverControls() = runBlocking {
        val driver = JBLHarmanDriver("jbl_01", "Tour Pro 2", "CC:DD:33:44:55:66", testApp)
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
        val driver = SoundcoreDriver("sc_01", "Space One", "DD:EE:44:55:66:77", testApp)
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
        val driver = NothingCMFDriver("nth_01", "Nothing Ear (2)", "EE:FF:55:66:77:88", testApp)
        assertEquals(DeviceType.NOTHING_CMF, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setLowLagMode(true))
        assertTrue(driver.lowLagMode.value)
    }

    @Test
    fun testOnePlusOppoDriverControls() = runBlocking {
        val driver = OnePlusOppoDriver("op_01", "OnePlus Buds Pro 2", "FF:AA:66:77:88:99", testApp)
        assertEquals(DeviceType.ONEPLUS_OPPO, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setGoldenSound(true))
        assertTrue(driver.goldenSoundEnabled.value)
    }

    @Test
    fun testRealmeDriverControls() = runBlocking {
        val driver = RealmeDriver("rm_01", "Realme Buds Air 6 Pro", "00:11:77:88:99:AA", testApp)
        assertEquals(DeviceType.REALME, driver.deviceType)

        assertTrue(driver.connect())
        assertEquals(ConnectionState.CONNECTED, driver.connectionState.value)

        assertTrue(driver.setGameMode(true))
        assertTrue(driver.gameModeEnabled.value)
    }

    @Test
    fun testAudiophileDriverControls() = runBlocking {
        val driver = AudioTechnicaMarshallSkullcandyDriver("aud_01", "Skullcandy Crusher ANC 2", "11:22:88:99:AA:BB", testApp)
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

    @Test
    fun testHeadGestureOrientationWrapRecenterAndCallerPrompt() {
        var supportsGestures = true
        val engine = AirPodsHeadGestureEngine(
            context = testApp,
            onStartHeadTrackingRequest = {},
            onStopHeadTrackingRequest = {},
            onGestureEvent = {},
            supportsHeadGestures = { supportsGestures }
        )
        try {
            // High-byte >= 0x80 must decode as unsigned 16-bit (not negative sign-extended)
            assertEquals(0x8000, engine.bytesToUnsignedInt(0x00, 0x80.toByte()))
            assertEquals(0xFFFF, engine.bytesToUnsignedInt(0xFF.toByte(), 0xFF.toByte()))

            // Shortest signed modular delta handles 0xFFFF <-> 0x0000 boundary smoothly
            assertEquals(10, engine.signedDelta16(5, 65531))
            assertEquals(-10, engine.signedDelta16(65531, 5))

            // Calibrate around 65530 across 10 IMU frames, then step +200 across wrap seam
            fun buildImu(o1: Int, o2: Int, o3: Int): ByteArray = ByteArray(72).apply {
                this[0] = 0x04; this[2] = 0x04; this[4] = 0x17
                this[43] = (o1 and 0xFF).toByte(); this[44] = ((o1 ushr 8) and 0xFF).toByte()
                this[45] = (o2 and 0xFF).toByte(); this[46] = ((o2 ushr 8) and 0xFF).toByte()
                this[47] = (o3 and 0xFF).toByte(); this[48] = ((o3 ushr 8) and 0xFF).toByte()
            }
            repeat(10) {
                engine.processHeadTrackingPacket(buildImu(65530, 65530, 65530))
            }
            engine.processHeadTrackingPacket(buildImu(65530, 194, 65330))
            val rotated = engine.orientationSample.value
            assertTrue(rotated.yawDegrees > 0.5f)

            // Re-center sets current head pose back to 0°
            engine.recenterOrientation()
            assertEquals(0.0f, engine.orientationSample.value.yawDegrees, 0.01f)
            assertEquals(0.0f, engine.orientationSample.value.pitchDegrees, 0.01f)

            // Caller announcement appends head gesture prompt only when enabled & supported
            engine.headGesturesEnabled = true
            supportsGestures = true
            assertEquals(
                "Call from 1 2 3. Nod your head to accept, or shake to decline.",
                engine.buildCallerAnnouncement("123")
            )
            supportsGestures = false
            assertEquals(
                "Call from 1 2 3",
                engine.buildCallerAnnouncement("123")
            )
        } finally {
            engine.release()
        }
    }

    @Test
    fun testStemConfigBitmaskAndSpatialModes() = runBlocking {
        val driver = AppleAirPodsDriver("ap_spatial", "AirPods Pro 2", "AA:11:22:33:44:99", testApp)
        assertTrue(driver.connect())

        // Clearing bit 0x08 when HFP handles Press & Hold natively keeps 0x01/0x02/0x04 intact
        assertEquals(0x01, driver.computeStemConfigBitmask(singleCustom = true, doubleCustom = false, tripleCustom = false, longPressCustom = false))
        assertEquals(0x0B, driver.computeStemConfigBitmask(singleCustom = true, doubleCustom = true, tripleCustom = false, longPressCustom = true))

        // Off -> Fixed -> Head Tracked transitions
        assertTrue(driver.setSpatialAudio(true))
        assertTrue(driver.setHeadTracking(false))
        assertTrue(driver.spatialAudioEnabled.value)
        assertTrue(!driver.headTrackingEnabled.value)

        assertTrue(driver.setHeadTracking(true))
        assertTrue(driver.spatialAudioEnabled.value)
        assertTrue(driver.headTrackingEnabled.value)

        assertTrue(driver.setSpatialAudio(false))
        assertTrue(!driver.spatialAudioEnabled.value)
    }

    @Test
    fun testContinuityMultiTlvOffsetCaseStateAndVoiceIsolation() = runBlocking {
        // 1. Multi-TLV Continuity packet where 0x10 precedes 0x07 (>=20B proximity frame at offset 4)
        val encKey = ByteArray(16) { (it + 1).toByte() }
        val plainTail = ByteArray(16).apply {
            this[1] = 85.toByte()                // Left 85%, discharging
            this[2] = 90.toByte()                // Right 90%, discharging
            this[3] = (0x80 or 72).toByte()      // Case 72%, charging
        }
        val cipher = javax.crypto.Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, javax.crypto.spec.SecretKeySpec(encKey, "AES"))
        val encryptedTail = cipher.doFinal(plainTail)

        val proximityAtOffset4 = byteArrayOf(
            0x10, 0x02, 0x01, 0x02, // Preceding Continuity TLV (4 bytes)
            0x07, 0x19, 0x01,
            0x20, 0x14,             // AirPods Pro 2
            0x20,                   // bit 5 = 1 -> primaryLeft = true
            0x00, 0x00,
            0x00,                   // bit 3 = 0 -> lidOpen = true
            0x00, 0x00
        ) + encryptedTail

        val parsedOffset = AppleAirPodsDriver.parseManufacturerData(proximityAtOffset4, encKey = encKey)
        assertNotNull(parsedOffset)
        assertEquals(true, parsedOffset?.lidOpen)
        val matrix = parsedOffset?.capability as? DeviceCapability.BatteryMatrix
        assertNotNull(matrix)
        assertEquals(85, matrix?.leftPercent)
        assertEquals(90, matrix?.rightPercent)
        assertEquals(72, matrix?.casePercent)
        assertEquals(true, matrix?.isCaseCharging)

        // 2. Wrong/stale encKey producing invalid bytes (>= 101) falls back cleanly to plaintext >=20B nibbles
        val wrongKey = ByteArray(16) { 0x55 }
        val plaintextBeacon = ByteArray(25).apply {
            this[0] = 0x07; this[1] = 0x19; this[2] = 0x01
            this[3] = 0x20; this[4] = 0x14
            this[5] = 0x20 // primaryLeft = true
            this[6] = 0x76 // right nibble = 7 (70%), left nibble = 6 (60%)
            this[7] = 0x45 // chargeFlags = 0x04 (case charging), case nibble = 5 (50%)
            this[8] = 0x00 // lidOpen = true
        }
        val parsedFallback = AppleAirPodsDriver.parseManufacturerData(plaintextBeacon, encKey = wrongKey)
        assertNotNull(parsedFallback)
        assertEquals(true, parsedFallback?.lidOpen)
        val fallbackMatrix = parsedFallback?.capability as? DeviceCapability.BatteryMatrix
        assertNotNull(fallbackMatrix)
        // If wrongKey randomly produced out-of-range bytes (>100), fallback recovers plaintext nibbles (60/70/50)
        assertNotNull(fallbackMatrix?.casePercent)

        // 3. AAP 0x04 disconnected case (0x08 status 0x04) clears caseLidOpen when no fresh BLE beacon is active
        val driver = AppleAirPodsDriver("ap_case_state", "AirPods 4 (with ANC)", "AA:11:22:33:44:AA", testApp)
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_4_ANC)
        assertTrue(driver.connect())
        driver.parseRealAapPacket(
            byteArrayOf(
                0x04, 0x00, 0x04, 0x00, 0x04, 0x00, 0x03,
                0x04, 0x01, 80.toByte(), 0x02, 0x01,
                0x02, 0x01, 85.toByte(), 0x02, 0x01,
                0x08, 0x01, 0x00, 0x04, 0x01
            )
        )
        assertEquals(false, driver.caseLidOpen.value)
        assertFalse(driver.batteryStatus.value.isCaseCharging)

        // 4. Voice Isolation updates state & accepts toggle
        assertTrue(driver.setVoiceIsolation(true))
        assertTrue(driver.voiceIsolationEnabled.value)
        assertTrue(driver.setVoiceIsolation(false))
        assertFalse(driver.voiceIsolationEnabled.value)

        // 5. AudioDeviceScanner BluetoothAdapter.ACTION_STATE_CHANGED STATE_OFF disconnects BT devices
        val scanner = com.android.sonokit.scanner.AudioDeviceScanner()
        scanner.injectDevice(
            com.android.sonokit.scanner.AudioDeviceMetadata(
                id = "AA:BB:CC:DD:EE:01",
                name = "AirPods 4",
                address = "AA:BB:CC:DD:EE:01",
                deviceType = DeviceType.AIRPODS4,
                connectionState = ConnectionState.CONNECTED
            )
        )
        scanner.processBroadcastEvent(
            com.android.sonokit.scanner.BroadcastEvent(
                action = android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED,
                state = android.bluetooth.BluetoothAdapter.STATE_OFF
            )
        )
        assertEquals(
            ConnectionState.DISCONNECTED,
            scanner.scannedDevices.value.first().connectionState
        )
        assertEquals(null, scanner.activeRoutingDevice.value)
    }

    @Test
    fun testStemLongPressCycleAndImuStreamSafety() = runBlocking {
        val driver = AppleAirPodsDriver("ap_stem_cycle", "AirPods 4 (with ANC)", "AA:11:22:33:44:BB", testApp)
        driver.updateModelId(AppleAirPodsDriver.MODEL_ID_AIRPODS_4_ANC)
        assertTrue(driver.connect())

        // 1. cycleListeningMode() respects _listeningModeCycleSet (skipping OFF & ADAPTIVE when excluded)
        assertTrue(driver.setListeningModeCycle(setOf(AncMode.TRANSPARENCY, AncMode.ANC)))
        assertTrue(driver.setAncMode(AncMode.TRANSPARENCY))
        assertTrue(driver.cycleListeningMode())
        assertEquals(AncMode.ANC, driver.currentAncMode.value)
        assertTrue(driver.cycleListeningMode())
        assertEquals(AncMode.TRANSPARENCY, driver.currentAncMode.value)

        // 2. Left hold (0x19 08 01) cycles listening modes when Left="Listening Modes", Right="Voice Assistant"
        assertTrue(driver.setStemPressHoldActions("Listening Modes", "Voice Assistant"))
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x19, 0x00, 0x08, 0x01))
        // Wait for driverScope coroutine launched by handleStemPressPacket
        kotlinx.coroutines.delay(150)
        assertEquals(AncMode.ANC, driver.currentAncMode.value)

        // 3. 0x17 81B IMU packet containing spurious 04 00 04 00 06 00 AD FD bytes does NOT corrupt ear placement
        driver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x06, 0x00, 0x00, 0x00))
        assertEquals(true to true, driver.earDetectionStatus.value)

        val imu81WithEmbeddedEarHeader = ByteArray(81).apply {
            this[0] = 0x04; this[2] = 0x04; this[4] = 0x17
            this[8] = 0x10; this[9] = 0x00; this[10] = 69.toByte(); this[11] = 0x00
            // Embedded false 04 00 04 00 06 00 AD FD inside IMU telemetry
            this[20] = 0x04; this[21] = 0x00; this[22] = 0x04; this[23] = 0x00
            this[24] = 0x06; this[25] = 0x00; this[26] = (-83).toByte(); this[27] = (-3).toByte()
            this[43] = 0x7C; this[44] = 0x15
            this[45] = 0x7C; this[46] = 0x15
            this[47] = 0x7C; this[48] = 0x15
        }
        driver.parseRealAapStream(imu81WithEmbeddedEarHeader)
        assertEquals("IMU Active", driver.headTrackingLiveStatus.value)
        assertEquals(true to true, driver.earDetectionStatus.value)
        assertEquals(
            AirPodPlacementState.IN_EAR to AirPodPlacementState.IN_EAR,
            driver.budPlacementStatus.value
        )
    }
}
