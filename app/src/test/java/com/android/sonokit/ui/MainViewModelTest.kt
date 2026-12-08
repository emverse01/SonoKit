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
import com.android.sonokit.driver.ConnectionState
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.driver.DriverRegistry
import com.android.sonokit.dsp.AudioDspEngine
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
