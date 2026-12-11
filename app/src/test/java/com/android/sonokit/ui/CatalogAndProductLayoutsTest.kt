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
import com.android.sonokit.driver.CodecType
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.driver.DriverRegistry
import com.android.sonokit.driver.ProductCategory
import com.android.sonokit.dsp.AudioDspEngine
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.scanner.AudioDeviceMetadata
import com.android.sonokit.scanner.AudioDeviceScanner
import com.android.sonokit.ui.catalog.findMatchingConnectedDeviceForModel
import com.android.sonokit.ui.catalog.sampleAudioBrands
import androidx.compose.ui.unit.dp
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogAndProductLayoutsTest {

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
    fun testBrandDatabaseExpansionAndCategories() {
        val apple = sampleAudioBrands.find { it.id == "apple" }
        assertNotNull(apple)
        assertEquals(11, apple?.models?.size)
        assertTrue(apple?.models?.any { it.name == "AirPods 5" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods 4 (with ANC)" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods 4 (Base)" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods 3" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods 2" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods (1st Gen)" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods Pro 3" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods Pro 2" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods Pro (1st Gen)" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods Max 2" && it.category == ProductCategory.HEADPHONES } == true)
        assertTrue(apple?.models?.any { it.name == "AirPods Max (1st Gen)" && it.category == ProductCategory.HEADPHONES } == true)
        assertFalse(apple?.models?.any { it.name == "HomePod Mini" } == true)

        val sony = sampleAudioBrands.find { it.id == "sony" }
        assertNotNull(sony)
        assertTrue(sony?.models?.any { it.name == "WF-1000XM5" && it.category == ProductCategory.EARBUDS } == true)
        assertTrue(sony?.models?.any { it.name == "WH-1000XM5" && it.category == ProductCategory.HEADPHONES } == true)
        assertTrue(sony?.models?.any { it.name == "SRS-XB13" && it.category == ProductCategory.SPEAKERS } == true)

        val boat = sampleAudioBrands.find { it.id == "boat" }
        assertNotNull(boat)
        assertTrue(boat?.models?.any { it.name == "Stone 350" && it.category == ProductCategory.SPEAKERS } == true)

        val jbl = sampleAudioBrands.find { it.id == "jbl" }
        assertNotNull(jbl)
        assertTrue(jbl?.models?.any { it.name == "JBL Flip 6" && it.category == ProductCategory.SPEAKERS } == true)
    }

    @Test
    fun testLiveHardwareVerification() {
        val appleBrand = sampleAudioBrands.first { it.id == "apple" }
        val airPodsMaxModel = appleBrand.models.first { it.name == "AirPods Max (1st Gen)" }

        val connectedDev = AudioDeviceMetadata(
            id = "dev_max_1",
            name = "AirPods Max (1st Gen)",
            address = "AA:BB:CC:DD:EE:11",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )

        val matchFound = findMatchingConnectedDeviceForModel(appleBrand, airPodsMaxModel, listOf(connectedDev), Application())
        assertNotNull(matchFound)
        assertEquals("AirPods Max (1st Gen)", matchFound?.name)

        val matchNotFound = findMatchingConnectedDeviceForModel(appleBrand, airPodsMaxModel, emptyList(), Application())
        assertNull(matchNotFound)

        // Ensure AirPods 4 (Base) does NOT falsely match connected AirPods 4 (with ANC)
        val baseModel = appleBrand.models.first { it.name == "AirPods 4 (Base)" }
        val ancModel = appleBrand.models.first { it.name == "AirPods 4 (with ANC)" }
        val connectedAnc = AudioDeviceMetadata(
            id = "dev_ap4_anc",
            name = "AirPods 4 (with ANC)",
            address = "AA:BB:CC:DD:EE:22",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )
        assertNull(findMatchingConnectedDeviceForModel(appleBrand, baseModel, listOf(connectedAnc), Application()))
        assertNotNull(findMatchingConnectedDeviceForModel(appleBrand, ancModel, listOf(connectedAnc), Application()))

        // Ensure AirPods Pro 2 does NOT falsely match AirPods Pro (1st Gen), and AirPods Max 2 does NOT match AirPods Max (1st Gen)
        val pro1Model = appleBrand.models.first { it.name == "AirPods Pro (1st Gen)" }
        val pro2Model = appleBrand.models.first { it.name == "AirPods Pro 2" }
        val connectedPro2 = AudioDeviceMetadata(
            id = "dev_pro2",
            name = "AirPods Pro 2",
            address = "AA:BB:CC:DD:EE:33",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )
        assertNull(findMatchingConnectedDeviceForModel(appleBrand, pro1Model, listOf(connectedPro2), Application()))
        assertNotNull(findMatchingConnectedDeviceForModel(appleBrand, pro2Model, listOf(connectedPro2), Application()))

        val max2Model = appleBrand.models.first { it.name == "AirPods Max 2" }
        val connectedMax2 = AudioDeviceMetadata(
            id = "dev_max2",
            name = "AirPods Max 2",
            address = "AA:BB:CC:DD:EE:44",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )
        assertNull(findMatchingConnectedDeviceForModel(appleBrand, airPodsMaxModel, listOf(connectedMax2), Application()))
        assertNotNull(findMatchingConnectedDeviceForModel(appleBrand, max2Model, listOf(connectedMax2), Application()))

        // Renamed AirPods should resolve to the hardware-confirmed model via resolvedModelName, and Beats matches Apple (not Crossbeats)
        val renamedAirPods = AudioDeviceMetadata(
            id = "dev_renamed",
            name = "Alex's AirPods",
            address = "AA:BB:CC:DD:EE:55",
            deviceType = DeviceType.AIRPODS4,
            connectionState = ConnectionState.CONNECTED,
            activeCodec = CodecType.AAC
        )
        assertNull(findMatchingConnectedDeviceForModel(appleBrand, pro2Model, listOf(renamedAirPods), Application()))
        assertNotNull(findMatchingConnectedDeviceForModel(appleBrand, pro2Model, listOf(renamedAirPods), Application(), resolvedModelName = "AirPods Pro 2"))
        assertTrue(appleBrand.matchesDevice("Beats Studio Pro"))
        assertFalse(appleBrand.matchesDevice("Crossbeats Torq"))
        assertFalse(com.android.sonokit.driver.DeviceBridgeFactory.isAppleMacAddress("B8:27:EB:11:22:33"))
    }

    @Test
    fun testTwoLevelBrandNavigationFlow() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }

        // Open Catalog (Page 1)
        viewModel.openBrandCatalog()
        assertTrue(viewModel.uiState.value.isBrandCatalogOpen)
        assertNull(viewModel.uiState.value.selectedBrandId)

        // Select Brand (Navigate to Page 2)
        viewModel.selectBrand("sony")
        assertEquals("sony", viewModel.uiState.value.selectedBrandId)

        // Select null / back (Navigate back to Page 1)
        viewModel.selectBrand(null)
        assertNull(viewModel.uiState.value.selectedBrandId)
        assertTrue(viewModel.uiState.value.isBrandCatalogOpen)

        // Close Catalog
        viewModel.closeBrandCatalog()
        assertFalse(viewModel.uiState.value.isBrandCatalogOpen)
        assertNull(viewModel.uiState.value.selectedBrandId)
    }

    @Test
    fun testProductTypeControlStates() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }

        // Earbuds
        viewModel.setEarbudsGestureAction("Play/Pause")
        assertEquals("Play/Pause", viewModel.uiState.value.earbudsGestureAction)

        viewModel.setEarbudsGameMode(true)
        assertTrue(viewModel.uiState.value.earbudsGameMode)

        // Headphones
        viewModel.setHeadphonesAncLevel(18.0f)
        assertEquals(18.0f, viewModel.uiState.value.headphonesAncLevel, 0.001f)

        viewModel.setHeadbandWearingSensor(false)
        assertEquals(false, viewModel.uiState.value.headbandWearingSensor)

        // Speakers
        viewModel.toggleSpeakerStereoPair()
        assertTrue(viewModel.uiState.value.speakerStereoPairLinked)

        viewModel.setSpeakerBassBoost(true)
        assertTrue(viewModel.uiState.value.speakerBassBoost)

        viewModel.setSpeakerLedMode("Rhythm")
        assertEquals("Rhythm", viewModel.uiState.value.speakerLedMode)

        viewModel.setSpeakerGainTrim(6.5f)
        assertEquals(6.5f, viewModel.uiState.value.speakerGainTrim, 0.001f)
    }

    @Test
    fun testFormFactorAndCustomTwsIcon() {
        assertEquals(com.android.sonokit.driver.FormFactor.EARBUDS, com.android.sonokit.driver.FormFactor.Earbuds)
        assertEquals(com.android.sonokit.driver.FormFactor.HEADPHONES, com.android.sonokit.driver.FormFactor.Headphones)
        assertEquals(com.android.sonokit.driver.FormFactor.SPEAKERS, com.android.sonokit.driver.FormFactor.Speaker)
        assertEquals(com.android.sonokit.driver.FormFactor.SPEAKERS, com.android.sonokit.driver.FormFactor.Speakers)

        val icon = com.android.sonokit.ui.catalog.TwsEarbudsIcon
        assertNotNull(icon)
        assertEquals("TwsEarbudsIcon", icon.name)
        assertEquals(24.dp, icon.defaultWidth)
        assertEquals(24.dp, icon.defaultHeight)
    }

    @Test
    fun testCleanModelNamesAcross22Brands() {
        val suffixes = listOf(
            "(In-Ear Canal Earbuds)",
            "(Open-Ear Wireless Earbuds)",
            "(Over-Ear Wireless Headphones)",
            "(Earbuds / TWS)",
            "(Speaker)"
        )

        // 1. Verify cleanModelName utility
        for (suffix in suffixes) {
            val raw = "Test Device $suffix"
            val cleaned = com.android.sonokit.driver.cleanModelName(raw)
            assertEquals("Test Device", cleaned)
        }

        // 2. Verify all models in 23 sampleAudioBrands
        assertEquals(23, sampleAudioBrands.size)
        for (brand in sampleAudioBrands) {
            for (model in brand.models) {
                for (suffix in suffixes) {
                    assertFalse(
                        "Model '${model.name}' in brand '${brand.name}' should not contain suffix '$suffix'",
                        model.name.contains(suffix, ignoreCase = true)
                    )
                }
            }
        }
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
