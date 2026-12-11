package com.android.sonokit.ui

import android.app.Application
import com.android.sonokit.data.db.AudioDeviceDao
import com.android.sonokit.data.db.AudioDeviceEntity
import com.android.sonokit.data.db.DeviceSettingsEntity
import com.android.sonokit.data.db.EqPresetDao
import com.android.sonokit.data.db.EqPresetEntity
import com.android.sonokit.data.repository.AudioDeviceRepository
import com.android.sonokit.data.repository.EqPresetRepository
import com.android.sonokit.data.repository.UserPreferencesRepository
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.CodecType
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.driver.DriverRegistry
import com.android.sonokit.dsp.AudioDspEngine
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.scanner.AudioDeviceMetadata
import com.android.sonokit.scanner.AudioDeviceScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class MainViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val app = Application()
        val fakeAudioDao = FakeAudioDeviceDao()
        val fakeEqDao = FakeEqPresetDao()
        val audioRepo = AudioDeviceRepository(fakeAudioDao)
        val eqRepo = EqPresetRepository(fakeEqDao)
        val prefsRepo = UserPreferencesRepository()
        val dspEngine = AudioDspEngine(null, 0)
        val scanner = AudioDeviceScanner(null)
        val registry = DriverRegistry(app)

        viewModel = MainViewModel(
            application = app,
            audioDeviceRepository = audioRepo,
            eqPresetRepository = eqRepo,
            userPreferencesRepository = prefsRepo,
            dspEngine = dspEngine,
            scanner = scanner,
            driverRegistry = registry
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialUiState() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        val state = viewModel.uiState.value
        assertNotNull(state)
        assertEquals(31, state.peqGains.size)
        assertEquals(0.0f, state.audioBalance, 0.001f)
        assertTrue(state.masterLimiterEnabled)
        assertEquals(-1.0f, state.masterLimiterThreshold, 0.001f)
        assertFalse(state.isRssiBottomSheetOpen)
        assertFalse(state.isConnectDeviceSheetOpen)
        assertEquals(0, state.currentNavigationTab)
    }

    @Test
    fun testDeviceSelection() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        val testAddress = "00:11:22:33:44:55"
        viewModel.selectDevice(testAddress)
        val state = viewModel.uiState.value
        assertEquals(testAddress, state.selectedDeviceAddress)
    }

    @Test
    fun testToggleDeviceSelectionAndBatchOperations() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        val addr1 = "11:22:33:44:55:66"
        val addr2 = "AA:BB:CC:DD:EE:FF"

        viewModel.toggleDeviceSelection(addr1)
        assertTrue(viewModel.uiState.value.selectedDeviceAddresses.contains(addr1))

        viewModel.toggleDeviceSelection(addr2)
        assertTrue(viewModel.uiState.value.selectedDeviceAddresses.contains(addr2))
        assertEquals(2, viewModel.uiState.value.selectedDeviceAddresses.size)

        viewModel.toggleDeviceSelection(addr1)
        assertFalse(viewModel.uiState.value.selectedDeviceAddresses.contains(addr1))

        viewModel.clearDeviceSelection()
        assertTrue(viewModel.uiState.value.selectedDeviceAddresses.isEmpty())
    }

    @Test
    fun testDeviceConnectionStateFlow() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        val testDevice = AudioDeviceMetadata(
            id = "test_dev_1",
            name = "Test AirPods Pro 2",
            address = "AA:BB:CC:DD:EE:11",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.DISCONNECTED,
            activeCodec = CodecType.AAC
        )

        viewModel.scanner.injectDevice(testDevice)
        assertTrue(viewModel.uiState.value.discoveredDevices.any { it.address == testDevice.address })

        viewModel.connectDevice(testDevice.address)
        val updatedState = viewModel.uiState.value
        val devInState = updatedState.discoveredDevices.find { it.address == testDevice.address }
        assertEquals(ConnectionState.CONNECTED, devInState?.connectionState)

        viewModel.disconnectDevice(testDevice.address)
        val disconnectedState = viewModel.uiState.value
        val devAfterDisconnect = disconnectedState.discoveredDevices.find { it.address == testDevice.address }
        assertEquals(ConnectionState.DISCONNECTED, devAfterDisconnect?.connectionState)
    }

    @Test
    fun test31BandEqGainsAndPresets() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        val testPreset = EqPresetEntity(
            id = 99,
            name = "Bass Boost Custom",
            isCustom = true,
            bands = List(31) { index -> if (index < 5) 6.0f else 0.0f }
        )

        viewModel.applyEqPreset(testPreset)
        val state = viewModel.uiState.value
        assertEquals(testPreset, state.activeEqPreset)
        assertEquals(6.0f, state.peqGains[0], 0.001f)
        assertEquals(6.0f, state.peqGains[4], 0.001f)
        assertEquals(0.0f, state.peqGains[10], 0.001f)

        viewModel.setBandGain(0, 10.0f)
        assertEquals(10.0f, viewModel.uiState.value.peqGains[0], 0.001f)
    }

    @Test
    fun testAudioBalanceAndCenterSnap() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        viewModel.setAudioBalance(-0.75f)
        assertEquals(-0.75f, viewModel.uiState.value.audioBalance, 0.001f)

        viewModel.resetBalance()
        assertEquals(0.0f, viewModel.uiState.value.audioBalance, 0.001f)
    }

    @Test
    fun testMasterLimiterControls() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        viewModel.setMasterLimiterEnabled(false)
        assertFalse(viewModel.uiState.value.masterLimiterEnabled)

        viewModel.setMasterLimiterThreshold(-6.0f)
        assertEquals(-6.0f, viewModel.uiState.value.masterLimiterThreshold, 0.001f)
    }

    @Test
    fun testVendorAncAndSpatialAudio() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        viewModel.setAncMode(AncMode.ANC)
        assertEquals(AncMode.ANC, viewModel.uiState.value.ancMode)

        viewModel.setSpatialAudioEnabled(true)
        assertTrue(viewModel.uiState.value.spatialAudioEnabled)
    }

    @Test
    fun testRssiBottomSheetStateToggle() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        viewModel.toggleRssiScannerBottomSheet(true)
        assertTrue(viewModel.uiState.value.isRssiBottomSheetOpen)

        viewModel.toggleRssiScannerBottomSheet(false)
        assertFalse(viewModel.uiState.value.isRssiBottomSheetOpen)
    }

    @Test
    fun testConnectDeviceSheetStateToggle() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        viewModel.toggleConnectDeviceSheet(true)
        assertTrue(viewModel.uiState.value.isConnectDeviceSheetOpen)

        viewModel.toggleConnectDeviceSheet(false)
        assertFalse(viewModel.uiState.value.isConnectDeviceSheetOpen)
    }

    @Test
    fun testBrandCatalogOpenClose() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        assertFalse(viewModel.uiState.value.isBrandCatalogOpen)

        viewModel.openBrandCatalog()
        assertTrue(viewModel.uiState.value.isBrandCatalogOpen)

        viewModel.closeBrandCatalog()
        assertFalse(viewModel.uiState.value.isBrandCatalogOpen)
    }

    @Test
    fun testBrandDiscoveryScanAndPairing() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.triggerBrandDiscoveryScan("Sony", "WH-1000XM5")

        val state = viewModel.uiState.value
        assertTrue(state.isScanning)
        val addedDevice = state.discoveredDevices.find { it.name == "WH-1000XM5" }
        assertNotNull(addedDevice)
        assertEquals(ConnectionState.CONNECTED, addedDevice?.connectionState)
        assertEquals(DeviceType.SONY_MDR, addedDevice?.deviceType)
        assertEquals(CodecType.LDAC, addedDevice?.activeCodec)
    }

    @Test
    fun testNavigationTabSwitch() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        viewModel.setCurrentNavigationTab(1)
        assertEquals(1, viewModel.uiState.value.currentNavigationTab)
    }

    @Test
    fun testBrandSpecificControlsState() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        viewModel.setAirPodsStemSqueezeAction("Siri")
        assertEquals("Siri", viewModel.uiState.value.airPodsStemSqueezeAction)

        viewModel.setAirPodsVoiceIsolation(false)
        assertFalse(viewModel.uiState.value.airPodsVoiceIsolation)

        viewModel.setAirPodsLoudSoundReduction(false)
        assertFalse(viewModel.uiState.value.airPodsLoudSoundReduction)

        viewModel.setAirPodsDigitalCrownRotation("Counter-Clockwise Up")
        assertEquals("Counter-Clockwise Up", viewModel.uiState.value.airPodsDigitalCrownRotation)

        viewModel.setAirPodsHeadGestures(false)
        assertFalse(viewModel.uiState.value.airPodsHeadGestures)

        viewModel.setAirPodsVolumeSwipe(false)
        assertFalse(viewModel.uiState.value.airPodsVolumeSwipe)

        viewModel.setAirPodsAmbientSlider(0.7f)
        assertEquals(0.7f, viewModel.uiState.value.airPodsAmbientSlider, 0.001f)

        viewModel.setAirPodsStemPressHoldActions("Voice Assistant", "Listening Modes")
        assertEquals("Voice Assistant", viewModel.uiState.value.airPodsLeftStemAction)
        assertEquals("Listening Modes", viewModel.uiState.value.airPodsRightStemAction)

        viewModel.setAirPodsListeningModeCycle(setOf(AncMode.OFF, AncMode.ANC, AncMode.ADAPTIVE))
        assertEquals(setOf(AncMode.OFF, AncMode.ANC, AncMode.ADAPTIVE), viewModel.uiState.value.airPodsListeningModeCycle)

        viewModel.setAirPodsOneBudAnc(true)
        assertTrue(viewModel.uiState.value.airPodsOneBudAnc)

        viewModel.setAirPodsMicrophoneSelection("Always Right")
        assertEquals("Always Right", viewModel.uiState.value.airPodsMicrophoneSelection)

        viewModel.setAirPodsPressHoldSpeed("Slower")
        assertEquals("Slower", viewModel.uiState.value.airPodsPressHoldSpeed)

        viewModel.setAirPodsPressHoldDuration("Shorter")
        assertEquals("Shorter", viewModel.uiState.value.airPodsPressHoldDuration)

        viewModel.setAirPodsToneVolume(65)
        assertEquals(65, viewModel.uiState.value.airPodsToneVolume)

        viewModel.setAirPodsCaseChargingSounds(false)
        assertFalse(viewModel.uiState.value.airPodsCaseChargingSounds)

        viewModel.setAirPodsConnectAutomatically(false)
        assertFalse(viewModel.uiState.value.airPodsConnectAutomatically)

        viewModel.setAirPodsAccommodationTone("Vocal Clarity")
        assertEquals("Vocal Clarity", viewModel.uiState.value.airPodsAccommodationTone)
        assertEquals(3.0f, viewModel.uiState.value.peqGains[15], 0.001f)

        viewModel.setSonyAncLevel(12.0f)
        assertEquals(12.0f, viewModel.uiState.value.sonyAncLevel, 0.001f)

        viewModel.setBoseQuietMode(false)
        assertFalse(viewModel.uiState.value.boseQuietMode)

        viewModel.setJblGamingMode(true)
        assertTrue(viewModel.uiState.value.jblGamingMode)

        viewModel.setGenericVolumeTrim(4.5f)
        assertEquals(4.5f, viewModel.uiState.value.genericVolumeTrim, 0.001f)
    }

    @Test
    fun testIndianBrandSpecificControlsState() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        viewModel.setBoatBeastMode(true)
        assertTrue(viewModel.uiState.value.boatBeastMode)

        viewModel.setBoatEnxMode(false)
        assertFalse(viewModel.uiState.value.boatEnxMode)

        viewModel.setNoiseGamingMode(true)
        assertTrue(viewModel.uiState.value.noiseGamingMode)

        viewModel.setBoultCombatMode(true)
        assertTrue(viewModel.uiState.value.boultCombatMode)

        viewModel.setIndianBrandLowLatency(true)
        assertTrue(viewModel.uiState.value.indianBrandLowLatency)
    }

    @Test
    fun testAppleDspAutoEnableAndResumeReconnect() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.setDspEnabled(false)
        assertFalse(viewModel.uiState.value.dspIsEnabled)

        viewModel.setAirPodsAccommodationTone("Vocal Clarity")
        assertTrue(viewModel.uiState.value.dspIsEnabled)
        assertEquals("Vocal Clarity", viewModel.uiState.value.airPodsAccommodationTone)

        viewModel.setDspEnabled(false)
        assertFalse(viewModel.uiState.value.dspIsEnabled)
        viewModel.setAudioBalance(-0.5f)
        assertTrue(viewModel.uiState.value.dspIsEnabled)
        assertEquals(-0.5f, viewModel.uiState.value.audioBalance, 0.001f)

        val testDevice = AudioDeviceMetadata(
            id = "ap4_test",
            name = "AirPods 4 (with ANC)",
            address = "AA:BB:CC:DD:EE:99",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )
        viewModel.scanner.injectDevice(testDevice)
        viewModel.openDeviceFromCatalog(testDevice)
        viewModel.onAppResumed()
        viewModel.reconnectAirPodsLink()

        // Unsupported command for AirPods (1st Gen) must revert optimistic state instead of desyncing
        val gen1Device = AudioDeviceMetadata(
            id = "ap1_test",
            name = "AirPods (1st Gen)",
            address = "AA:BB:CC:DD:EE:88",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )
        viewModel.scanner.injectDevice(gen1Device)
        viewModel.openDeviceFromCatalog(gen1Device)
        viewModel.setAncMode(AncMode.ANC)
        assertEquals(AncMode.TRANSPARENCY, viewModel.uiState.value.ancMode)
        viewModel.setAirPodsConversationAwareness(true)
        assertFalse(viewModel.uiState.value.airPodsConversationAwareness)

        viewModel.disconnectDevice(testDevice.address)
        val afterDisconnect = viewModel.uiState.value.discoveredDevices.find { it.address == testDevice.address }
        assertEquals(ConnectionState.DISCONNECTED, afterDisconnect?.connectionState)
    }

    @Test
    fun testApplePhase2StateBindingsAndActions() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }

        val pro2 = AudioDeviceMetadata(
            id = "ap_pro2_phase2",
            name = "AirPods Pro 2",
            address = "AA:BB:CC:DD:EE:42",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )
        viewModel.scanner.injectDevice(pro2)
        viewModel.openDeviceFromCatalog(pro2)

        viewModel.setAirPodsAllowOffListeningMode(false)
        assertFalse(viewModel.uiState.value.airPodsAllowOffListeningMode)

        viewModel.setAirPodsCallControlFlipped(true)
        assertTrue(viewModel.uiState.value.airPodsCallControlFlipped)

        viewModel.setAirPodsVolumeSwipeDuration("Longer")
        assertEquals("Longer", viewModel.uiState.value.airPodsVolumeSwipeDuration)

        viewModel.setAirPodsOptimizedCharging(true)
        assertTrue(viewModel.uiState.value.airPodsOptimizedCharging)

        viewModel.setAirPodsCustomEq(enabled = true, low = 40, mid = 55, high = 75)
        assertTrue(viewModel.uiState.value.airPodsCustomEq.enabled)
        assertEquals(40, viewModel.uiState.value.airPodsCustomEq.low)
        assertEquals(55, viewModel.uiState.value.airPodsCustomEq.mid)
        assertEquals(75, viewModel.uiState.value.airPodsCustomEq.high)

        viewModel.renameAirPodsDevice("Studio Pods")
        assertEquals("Studio Pods", viewModel.uiState.value.airPodsDisplayName)
        assertEquals("Studio Pods", viewModel.uiState.value.discoveredDevices.find { it.address == pro2.address }?.name)

        viewModel.setAirPodsConversationAwarenessDuckConfig(targetPercent = 30, relative = false, pauseMedia = true)
        assertEquals(30, viewModel.uiState.value.airPodsCaDuckTargetPercent)
        assertFalse(viewModel.uiState.value.airPodsCaRelativeVolume)
        assertTrue(viewModel.uiState.value.airPodsCaPauseMedia)

        viewModel.setAirPodsStemCustomActions(
            singleLeft = "Play/Pause",
            singleRight = "Next Track",
            doubleLeft = "Previous Track",
            doubleRight = "Cycle Noise Control",
            tripleLeft = "Voice Assistant",
            tripleRight = "Default"
        )
        assertEquals("Play/Pause", viewModel.uiState.value.airPodsStemSingleLeft)
        assertEquals("Next Track", viewModel.uiState.value.airPodsStemSingleRight)
        assertEquals("Previous Track", viewModel.uiState.value.airPodsStemDoubleLeft)
        assertEquals("Cycle Noise Control", viewModel.uiState.value.airPodsStemDoubleRight)
        assertEquals("Voice Assistant", viewModel.uiState.value.airPodsStemTripleLeft)

        viewModel.disconnectActiveAirPods()
        assertEquals(
            ConnectionState.DISCONNECTED,
            viewModel.uiState.value.discoveredDevices.find { it.address == pro2.address }?.connectionState
        )
    }

    @Test
    fun testAirPodsFindMyAndHeadOrientationUiState() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }

        val state0 = viewModel.uiState.value
        assertEquals(0f, state0.airPodsHeadOrientation.pitchDegrees, 0.001f)
        assertEquals(null, state0.airPodsCaseLidOpen)
        assertFalse(state0.airPodsHasProximityKeys)

        viewModel.setAudioBalance(0.6f)
        assertEquals(0.6f, viewModel.uiState.value.audioBalance, 0.001f)
        viewModel.resetBalance()
        assertEquals(0.0f, viewModel.uiState.value.audioBalance, 0.001f)
    }

    @Test
    fun testConfiguredDevicesOnlySaveAutoPersistAndForgetFlow() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }

        val app = Application()
        val fakeAudioDao = FakeAudioDeviceDao()
        val fakeEqDao = FakeEqPresetDao()
        val store = com.android.sonokit.data.preferences.ConfiguredDeviceSettingsStore(app)
        val vm = MainViewModel(
            application = app,
            audioDeviceRepository = AudioDeviceRepository(fakeAudioDao),
            eqPresetRepository = EqPresetRepository(fakeEqDao),
            userPreferencesRepository = UserPreferencesRepository(),
            dspEngine = AudioDspEngine(null, 0),
            scanner = AudioDeviceScanner(null),
            driverRegistry = DriverRegistry(app),
            configuredSettingsStore = store
        )
        backgroundScope.launch { vm.uiState.collect() }

        val airPods = AudioDeviceMetadata(
            id = "ap4_cfg",
            name = "AirPods 4 (with ANC)",
            address = "10:2F:CA:8B:6F:7B",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )

        // Paired/discovered device must NOT appear in Configured Devices until explicitly saved
        vm.scanner.injectDevice(airPods)
        assertTrue(vm.uiState.value.discoveredDevices.any { it.address == airPods.address })
        assertTrue(vm.uiState.value.configuredDevices.isEmpty())
        assertFalse(vm.uiState.value.isDeviceConfigured(airPods.address))

        // Open from catalog, configure settings, and tap Save
        vm.openDeviceFromCatalog(airPods)
        vm.setAncMode(AncMode.ANC)
        vm.setAirPodsStemPressHoldActions("Voice Assistant", "Listening Modes")
        vm.setAudioBalance(-0.25f)
        vm.saveConfiguredDevice(airPods)

        // Device now appears under Configured Devices and config is persisted
        assertEquals(1, vm.uiState.value.configuredDevices.size)
        assertTrue(vm.uiState.value.isDeviceConfigured(airPods.address))
        val saved = store.loadConfig(airPods.address)
        assertNotNull(saved)
        assertEquals(AncMode.ANC, saved?.ancMode)
        assertEquals("Voice Assistant", saved?.leftStemAction)
        assertEquals(-0.25f, saved?.audioBalance ?: 0f, 0.001f)

        // Subsequent edits to a configured device auto-persist
        vm.setAirPodsConversationAwareness(false)
        val updatedSaved = store.loadConfig(airPods.address)
        assertEquals(false, updatedSaved?.conversationAwareness)

        // Forget removes device from Configured Devices and deletes persisted config
        vm.forgetConfiguredDevice(airPods.address)
        assertTrue(vm.uiState.value.configuredDevices.isEmpty())
        assertFalse(vm.uiState.value.isDeviceConfigured(airPods.address))
        assertEquals(null, store.loadConfig(airPods.address))
    }

    @Test
    fun testAppleFixesPlacementOffCycleAndAnnounceCalls() = runTest {
        val app = Application()
        val fakeAudioDao = FakeAudioDeviceDao()
        val fakeEqDao = FakeEqPresetDao()
        val store = com.android.sonokit.data.preferences.ConfiguredDeviceSettingsStore(app)
        val vm = MainViewModel(
            application = app,
            audioDeviceRepository = AudioDeviceRepository(fakeAudioDao),
            eqPresetRepository = EqPresetRepository(fakeEqDao),
            userPreferencesRepository = UserPreferencesRepository(),
            dspEngine = AudioDspEngine(null, 0),
            scanner = AudioDeviceScanner(null),
            driverRegistry = DriverRegistry(app),
            configuredSettingsStore = store
        )
        backgroundScope.launch { vm.uiState.collect() }

        val airPods = AudioDeviceMetadata(
            id = "ap4_fixes_vm",
            name = "AirPods 4 (with ANC)",
            address = "10:2F:CA:8B:6F:8C",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )
        vm.scanner.injectDevice(airPods)
        vm.openDeviceFromCatalog(airPods)
        vm.saveConfiguredDevice(airPods)

        // Default cycle includes AncMode.OFF and Announce Calls defaults to true
        assertTrue(vm.uiState.value.airPodsListeningModeCycle.contains(AncMode.OFF))
        assertTrue(vm.uiState.value.airPodsAnnounceCalls)

        // Toggling Announce Calls updates UI state and persists to ConfiguredDeviceSettingsStore
        vm.setAirPodsAnnounceCalls(false)
        assertFalse(vm.uiState.value.airPodsAnnounceCalls)
        assertEquals(false, store.loadConfig(airPods.address)?.announceCalls)

        // Selecting OFF ANC mode works even if allowOffListeningMode was false
        vm.setAirPodsAllowOffListeningMode(false)
        vm.setAncMode(AncMode.OFF)
        assertEquals(AncMode.OFF, vm.uiState.value.ancMode)
        assertTrue(vm.uiState.value.airPodsAllowOffListeningMode)

        // Placement status from live AAP 0x06 propagates to UiState
        val activeDriver = vm.driverRegistry.activeDriver.value as com.android.sonokit.driver.AppleAirPodsDriver
        activeDriver.parseRealAapPacket(byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x06, 0x00, 0x02, 0x00))
        assertEquals(
            com.android.sonokit.driver.AirPodPlacementState.IN_CASE to com.android.sonokit.driver.AirPodPlacementState.IN_EAR,
            vm.uiState.value.airPodsBudPlacementStatus
        )
    }

    private class FakeAudioDeviceDao : AudioDeviceDao {
        private val devices = MutableStateFlow<List<AudioDeviceEntity>>(emptyList())
        private val settings = MutableStateFlow<Map<String, DeviceSettingsEntity>>(emptyMap())

        override fun getAllDevices(): Flow<List<AudioDeviceEntity>> = devices
        override fun getActiveDevice(): Flow<AudioDeviceEntity?> = devices.map { list -> list.find { it.isConnected } }
        override suspend fun getDeviceByAddress(address: String): AudioDeviceEntity? = devices.value.find { it.address == address }
        override suspend fun insertOrUpdateDevice(device: AudioDeviceEntity) {
            devices.update { list -> list.filterNot { it.address == device.address } + device }
        }
        override suspend fun updateConnectionStatus(address: String, isConnected: Boolean) {
            devices.update { list ->
                list.map { dev -> if (dev.address == address) dev.copy(isConnected = isConnected) else dev }
            }
        }
        override suspend fun disconnectAll() {
            devices.update { list -> list.map { it.copy(isConnected = false) } }
        }
        override suspend fun deleteDevice(device: AudioDeviceEntity) {
            devices.update { list -> list.filterNot { it.address == device.address } }
        }
        override fun getSettingsForDevice(deviceAddress: String): Flow<DeviceSettingsEntity?> = settings.map { it[deviceAddress] }
        override suspend fun getSettingsForDeviceSync(deviceAddress: String): DeviceSettingsEntity? = settings.value[deviceAddress]
        override suspend fun insertOrUpdateSettings(settings: DeviceSettingsEntity) {
            this.settings.update { map -> map + (settings.deviceAddress to settings) }
        }
    }

    private class FakeEqPresetDao : EqPresetDao {
        private val presets = MutableStateFlow(
            listOf(
                EqPresetEntity(1, "Flat", false, List(31) { 0.0f }),
                EqPresetEntity(2, "Bass Boost", false, List(31) { if (it < 5) 6.0f else 0.0f })
            )
        )

        override fun getAllPresets(): Flow<List<EqPresetEntity>> = presets
        override suspend fun getPresetById(id: Long): EqPresetEntity? = presets.value.find { it.id == id }
        override suspend fun insertPreset(preset: EqPresetEntity): Long {
            val newId = (presets.value.maxOfOrNull { it.id } ?: 0L) + 1L
            val newPreset = preset.copy(id = newId)
            presets.update { it + newPreset }
            return newId
        }
        override suspend fun updatePreset(preset: EqPresetEntity) {
            presets.update { list -> list.map { if (it.id == preset.id) preset else it } }
        }
        override suspend fun deletePreset(preset: EqPresetEntity) {
            presets.update { list -> list.filterNot { it.id == preset.id } }
        }
        override suspend fun getPresetCount(): Int = presets.value.size
    }
}
