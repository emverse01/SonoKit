package com.android.sonokit.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.sonokit.data.db.AppDatabase
import com.android.sonokit.data.db.EqPresetEntity
import com.android.sonokit.data.preferences.UserPreferencesManager
import com.android.sonokit.data.repository.AudioDeviceRepository
import com.android.sonokit.data.repository.EqPresetRepository
import com.android.sonokit.data.repository.UserPreferencesRepository
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.BatteryState
import com.android.sonokit.driver.CodecType
import com.android.sonokit.driver.ConnectionState
import com.android.sonokit.driver.DriverRegistry
import com.android.sonokit.dsp.AudioDspEngine
import com.android.sonokit.scanner.AudioDeviceMetadata
import com.android.sonokit.scanner.AudioDeviceScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    application: Application,
    val audioDeviceRepository: AudioDeviceRepository,
    val eqPresetRepository: EqPresetRepository,
    val userPreferencesRepository: UserPreferencesRepository,
    val dspEngine: AudioDspEngine,
    val scanner: AudioDeviceScanner,
    val driverRegistry: DriverRegistry
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        audioDeviceRepository = AudioDeviceRepository(AppDatabase.getInstance(application).audioDeviceDao()),
        eqPresetRepository = EqPresetRepository(AppDatabase.getInstance(application).eqPresetDao()),
        userPreferencesRepository = UserPreferencesRepository(UserPreferencesManager(application)),
        dspEngine = AudioDspEngine(application),
        scanner = AudioDeviceScanner(application),
        driverRegistry = DriverRegistry(application)
    )

    private val _selectedDeviceAddresses = MutableStateFlow<Set<String>>(emptySet())
    private val _isRssiBottomSheetOpen = MutableStateFlow(false)
    private val _isConnectDeviceSheetOpen = MutableStateFlow(false)
    private val _isBrandCatalogOpen = MutableStateFlow(false)
    private val _selectedBrandId = MutableStateFlow<String?>(null)
    private val _currentNavigationTab = MutableStateFlow(0)
    private val _customSelectedDeviceAddress = MutableStateFlow<String?>(null)
    private val _activeEqPreset = MutableStateFlow<EqPresetEntity?>(null)
    private val _ancMode = MutableStateFlow(AncMode.OFF)
    private val _spatialAudioEnabled = MutableStateFlow(false)

    // Brand Control States
    private val _airPodsStemSqueezeAction = MutableStateFlow("ANC Toggle")
    private val _airPodsConversationAwareness = MutableStateFlow(true)
    private val _airPodsInEarDetection = MutableStateFlow(true)
    private val _airPodsHeadTracking = MutableStateFlow(true)
    private val _airPodsVoiceIsolation = MutableStateFlow(true)
    private val _airPodsLoudSoundReduction = MutableStateFlow(true)
    private val _airPodsDigitalCrownRotation = MutableStateFlow("Clockwise Up")
    private val _airPodsHeadGestures = MutableStateFlow(true)
    private val _airPodsVolumeSwipe = MutableStateFlow(true)
    private val _airPodsAmbientSlider = MutableStateFlow(1.0f)
    private val _sonyLdacHighRes = MutableStateFlow(true)
    private val _sonyAncLevel = MutableStateFlow(15.0f)
    private val _sonySpeakToChat = MutableStateFlow(false)
    private val _sonySpeakToChatSensitivity = MutableStateFlow("Auto")
    private val _sonyAdaptiveSoundControl = MutableStateFlow(true)
    private val _boseAncLevel = MutableStateFlow(8.0f)
    private val _boseQuietMode = MutableStateFlow(true)
    private val _boseMultiPointEnabled = MutableStateFlow(true)
    private val _jblAmbientAware = MutableStateFlow(false)
    private val _jblTalkThru = MutableStateFlow(false)
    private val _jblGamingMode = MutableStateFlow(false)
    private val _jblFindMyRingerActive = MutableStateFlow(false)
    private val _genericVolumeTrim = MutableStateFlow(0.0f)

    // Indian Brand Controls
    private val _boatBeastMode = MutableStateFlow(false)
    private val _boatEnxMode = MutableStateFlow(true)
    private val _noiseHyperSync = MutableStateFlow(true)
    private val _noiseQuadMicEnc = MutableStateFlow(true)
    private val _noiseGamingMode = MutableStateFlow(false)
    private val _boultCombatMode = MutableStateFlow(false)
    private val _boultZenEnc = MutableStateFlow(true)
    private val _indianBrandLowLatency = MutableStateFlow(false)
    private val _indianBrandEnc = MutableStateFlow(true)

    // Product-Type Specific Controls States
    private val _earbudsGestureAction = MutableStateFlow("ANC Toggle")
    private val _earbudsConversationAwareness = MutableStateFlow(true)
    private val _earbudsInEarDetection = MutableStateFlow(true)
    private val _earbudsGameMode = MutableStateFlow(false)

    private val _headphonesAncLevel = MutableStateFlow(15.0f)
    private val _headbandWearingSensor = MutableStateFlow(true)
    private val _highResLdacAptx = MutableStateFlow(true)
    private val _speakToChatEnabled = MutableStateFlow(false)
    private val _speakToChatSensitivity = MutableStateFlow("Auto")

    private val _speakerStereoPairLinked = MutableStateFlow(false)
    private val _speakerBassBoost = MutableStateFlow(false)
    private val _speakerLedMode = MutableStateFlow("Spectrum")
    private val _speakerGainTrim = MutableStateFlow(0.0f)
    private val _speakerMultiHostEnabled = MutableStateFlow(false)

    init {
        scanner.refreshDevices()
        val activeDev = scanner.activeRoutingDevice.value ?: scanner.scannedDevices.value.firstOrNull()
        activeDev?.let { dev ->
            driverRegistry.createAndRegisterDriver(dev.name, dev.address, dev.deviceType)
        }
        viewModelScope.launch {
            eqPresetRepository.allPresets.collect { presets ->
                if (_activeEqPreset.value == null && presets.isNotEmpty()) {
                    val defaultPreset = presets.find { it.name.equals("Flat", ignoreCase = true) } ?: presets.first()
                    applyEqPreset(defaultPreset)
                }
            }
        }
    }

    private data class ScannerStateCombined(
        val scannedDevices: List<AudioDeviceMetadata>,
        val isScanning: Boolean,
        val activeRoutingDevice: AudioDeviceMetadata?,
        val lastRoutingEvent: String?
    )

    private val scannerFlow = combine(
        scanner.scannedDevices,
        scanner.isScanning,
        scanner.activeRoutingDevice,
        scanner.lastRoutingEvent
    ) { scanned, scanning, active, lastEvent ->
        ScannerStateCombined(scanned, scanning, active, lastEvent)
    }

    private data class DspPrefsCombined(
        val balance: Float,
        val limiterEnabled: Boolean,
        val limiterThreshold: Float,
        val bandGains: List<Float>,
        val savedSelectedAddress: String?
    )

    private val dspPrefsFlow = combine(
        userPreferencesRepository.audioBalance,
        userPreferencesRepository.masterLimiterEnabled,
        userPreferencesRepository.masterLimiterThreshold,
        dspEngine.currentBandGains,
        userPreferencesRepository.selectedDeviceAddress
    ) { balance, limiterEnabled, limiterThreshold, gains, savedAddress ->
        DspPrefsCombined(balance, limiterEnabled, limiterThreshold, gains, savedAddress)
    }

    private data class UiSelectionCombined(
        val selectedAddresses: Set<String>,
        val isRssiSheetOpen: Boolean,
        val isConnectSheetOpen: Boolean,
        val isBrandCatalogOpen: Boolean,
        val selectedBrandId: String?,
        val navTab: Int,
        val customSelectedAddress: String?,
        val activePreset: EqPresetEntity?,
        val allPresets: List<EqPresetEntity>,
        val anc: AncMode,
        val spatial: Boolean
    )

    @Suppress("UNCHECKED_CAST")
    private val selectionFlow = combine(
        _selectedDeviceAddresses,
        _isRssiBottomSheetOpen,
        _isConnectDeviceSheetOpen,
        _isBrandCatalogOpen,
        _selectedBrandId,
        _currentNavigationTab,
        _customSelectedDeviceAddress,
        _activeEqPreset,
        _ancMode,
        _spatialAudioEnabled,
        eqPresetRepository.allPresets
    ) { array ->
        UiSelectionCombined(
            selectedAddresses = array[0] as Set<String>,
            isRssiSheetOpen = array[1] as Boolean,
            isConnectSheetOpen = array[2] as Boolean,
            isBrandCatalogOpen = array[3] as Boolean,
            selectedBrandId = array[4] as String?,
            navTab = array[5] as Int,
            customSelectedAddress = array[6] as String?,
            activePreset = array[7] as EqPresetEntity?,
            anc = array[8] as AncMode,
            spatial = array[9] as Boolean,
            allPresets = array[10] as List<EqPresetEntity>
        )
    }

    private data class BrandControlsCombined(
        val squeezeAction: String,
        val conversation: Boolean,
        val inEar: Boolean,
        val headTracking: Boolean,
        val voiceIsolation: Boolean,
        val loudSoundReduction: Boolean,
        val digitalCrownRotation: String,
        val headGestures: Boolean,
        val volumeSwipe: Boolean,
        val ambientSlider: Float,
        val sonyLdac: Boolean,
        val sonyAnc: Float,
        val speakToChat: Boolean,
        val speakSensitivity: String,
        val adaptiveSound: Boolean,
        val boseAnc: Float,
        val boseQuiet: Boolean,
        val boseMultiPoint: Boolean,
        val jblAmbient: Boolean,
        val jblTalk: Boolean,
        val jblGaming: Boolean,
        val jblRinger: Boolean,
        val genericTrim: Float,
        val boatBeast: Boolean,
        val boatEnx: Boolean,
        val noiseHyper: Boolean,
        val noiseEnc: Boolean,
        val noiseGaming: Boolean,
        val boultCombat: Boolean,
        val boultZen: Boolean,
        val indLatency: Boolean,
        val indEnc: Boolean
    )

    @Suppress("UNCHECKED_CAST")
    private val brandControlsFlow = combine(
        combine(
            listOf(
                _airPodsStemSqueezeAction,
                _airPodsConversationAwareness,
                _airPodsInEarDetection,
                _airPodsHeadTracking,
                _airPodsVoiceIsolation,
                _airPodsLoudSoundReduction,
                _airPodsDigitalCrownRotation,
                _airPodsHeadGestures,
                _airPodsVolumeSwipe,
                _airPodsAmbientSlider
            )
        ) { array -> array.toList() },
        combine(
            _sonyLdacHighRes,
            _sonyAncLevel,
            _sonySpeakToChat,
            _sonySpeakToChatSensitivity,
            _sonyAdaptiveSoundControl
        ) { ldac, anc, speak, sens, adapt ->
            listOf(ldac, anc, speak, sens, adapt)
        },
        combine(
            _boseAncLevel,
            _boseQuietMode,
            _boseMultiPointEnabled,
            _jblAmbientAware,
            _jblTalkThru
        ) { bAnc, bQuiet, bMulti, jAmb, jTalk ->
            listOf(bAnc, bQuiet, bMulti, jAmb, jTalk)
        },
        combine(
            _jblGamingMode,
            _jblFindMyRingerActive,
            _genericVolumeTrim,
            _boatBeastMode,
            _boatEnxMode
        ) { jGam, jRing, gTrim, bBeast, bEnx ->
            listOf(jGam, jRing, gTrim, bBeast, bEnx)
        },
        combine(
            listOf(
                _noiseHyperSync,
                _noiseQuadMicEnc,
                _noiseGamingMode,
                _boultCombatMode,
                _boultZenEnc,
                _indianBrandLowLatency,
                _indianBrandEnc
            )
        ) { array ->
            array.toList()
        }
    ) { g1, g2, g3, g4, g5 ->
        BrandControlsCombined(
            squeezeAction = g1[0] as String,
            conversation = g1[1] as Boolean,
            inEar = g1[2] as Boolean,
            headTracking = g1[3] as Boolean,
            voiceIsolation = g1[4] as Boolean,
            loudSoundReduction = g1[5] as Boolean,
            digitalCrownRotation = g1[6] as String,
            headGestures = g1[7] as Boolean,
            volumeSwipe = g1[8] as Boolean,
            ambientSlider = g1[9] as Float,
            sonyLdac = g2[0] as Boolean,
            sonyAnc = g2[1] as Float,
            speakToChat = g2[2] as Boolean,
            speakSensitivity = g2[3] as String,
            adaptiveSound = g2[4] as Boolean,
            boseAnc = g3[0] as Float,
            boseQuiet = g3[1] as Boolean,
            boseMultiPoint = g3[2] as Boolean,
            jblAmbient = g3[3] as Boolean,
            jblTalk = g3[4] as Boolean,
            jblGaming = g4[0] as Boolean,
            jblRinger = g4[1] as Boolean,
            genericTrim = g4[2] as Float,
            boatBeast = g4[3] as Boolean,
            boatEnx = g4[4] as Boolean,
            noiseHyper = g5[0] as Boolean,
            noiseEnc = g5[1] as Boolean,
            noiseGaming = g5[2] as Boolean,
            boultCombat = g5[3] as Boolean,
            boultZen = g5[4] as Boolean,
            indLatency = g5[5] as Boolean,
            indEnc = g5[6] as Boolean
        )
    }

    private data class ProductControlsCombined(
        val earbudsGesture: String,
        val earbudsConv: Boolean,
        val earbudsInEar: Boolean,
        val earbudsGame: Boolean,
        val headphonesAnc: Float,
        val headbandSensor: Boolean,
        val highResCodecs: Boolean,
        val speakToChat: Boolean,
        val speakSens: String,
        val speakerLinked: Boolean,
        val speakerBass: Boolean,
        val speakerLed: String,
        val speakerGain: Float,
        val speakerMultiHost: Boolean
    )

    @Suppress("UNCHECKED_CAST")
    private val productControlsFlow = combine(
        combine(
            _earbudsGestureAction,
            _earbudsConversationAwareness,
            _earbudsInEarDetection,
            _earbudsGameMode
        ) { g, c, i, m -> listOf(g, c, i, m) },
        combine(
            _headphonesAncLevel,
            _headbandWearingSensor,
            _highResLdacAptx,
            _speakToChatEnabled,
            _speakToChatSensitivity
        ) { a, h, r, s, sens -> listOf(a, h, r, s, sens) },
        combine(
            _speakerStereoPairLinked,
            _speakerBassBoost,
            _speakerLedMode,
            _speakerGainTrim,
            _speakerMultiHostEnabled
        ) { l, b, m, g, h -> listOf(l, b, m, g, h) }
    ) { eGroup, hGroup, sGroup ->
        ProductControlsCombined(
            earbudsGesture = eGroup[0] as String,
            earbudsConv = eGroup[1] as Boolean,
            earbudsInEar = eGroup[2] as Boolean,
            earbudsGame = eGroup[3] as Boolean,
            headphonesAnc = hGroup[0] as Float,
            headbandSensor = hGroup[1] as Boolean,
            highResCodecs = hGroup[2] as Boolean,
            speakToChat = hGroup[3] as Boolean,
            speakSens = hGroup[4] as String,
            speakerLinked = sGroup[0] as Boolean,
            speakerBass = sGroup[1] as Boolean,
            speakerLed = sGroup[2] as String,
            speakerGain = sGroup[3] as Float,
            speakerMultiHost = sGroup[4] as Boolean
        )
    }

    val uiState: StateFlow<SonoKitUiState> = combine(
        scannerFlow,
        dspPrefsFlow,
        selectionFlow,
        brandControlsFlow,
        productControlsFlow
    ) { scannerState, dspState, selState, brandState, productState ->
        val selectedAddr = selState.customSelectedAddress
            ?: dspState.savedSelectedAddress
            ?: scannerState.activeRoutingDevice?.address
            ?: scannerState.scannedDevices.firstOrNull()?.address

        val activeDev = scannerState.activeRoutingDevice
            ?: scannerState.scannedDevices.find { it.connectionState == ConnectionState.CONNECTED }

        SonoKitUiState(
            activeConnectedDevice = activeDev,
            discoveredDevices = scannerState.scannedDevices,
            selectedDeviceAddress = selectedAddr,
            selectedDeviceAddresses = selState.selectedAddresses,
            batteryState = activeDev?.batteryState ?: BatteryState(),
            rssi = activeDev?.rssi ?: scannerState.scannedDevices.find { it.address == selectedAddr }?.rssi,
            activeCodec = activeDev?.activeCodec ?: scannerState.scannedDevices.find { it.address == selectedAddr }?.activeCodec ?: CodecType.UNKNOWN,
            peqGains = dspState.bandGains,
            audioBalance = dspState.balance,
            masterLimiterEnabled = dspState.limiterEnabled,
            masterLimiterThreshold = dspState.limiterThreshold,
            activeEqPreset = selState.activePreset,
            allPresets = selState.allPresets,
            ancMode = selState.anc,
            spatialAudioEnabled = selState.spatial,
            isScanning = scannerState.isScanning,
            isRssiBottomSheetOpen = selState.isRssiSheetOpen,
            isConnectDeviceSheetOpen = selState.isConnectSheetOpen,
            isBrandCatalogOpen = selState.isBrandCatalogOpen,
            selectedBrandId = selState.selectedBrandId,
            currentNavigationTab = selState.navTab,
            lastRoutingEvent = scannerState.lastRoutingEvent,

            // Brand controls mapping
            airPodsStemSqueezeAction = brandState.squeezeAction,
            airPodsConversationAwareness = brandState.conversation,
            airPodsInEarDetection = brandState.inEar,
            airPodsHeadTracking = brandState.headTracking,
            airPodsVoiceIsolation = brandState.voiceIsolation,
            airPodsLoudSoundReduction = brandState.loudSoundReduction,
            airPodsDigitalCrownRotation = brandState.digitalCrownRotation,
            airPodsHeadGestures = brandState.headGestures,
            airPodsVolumeSwipe = brandState.volumeSwipe,
            airPodsAmbientSlider = brandState.ambientSlider,
            sonyLdacHighRes = brandState.sonyLdac,
            sonyAncLevel = brandState.sonyAnc,
            sonySpeakToChat = brandState.speakToChat,
            sonySpeakToChatSensitivity = brandState.speakSensitivity,
            sonyAdaptiveSoundControl = brandState.adaptiveSound,
            boseAncLevel = brandState.boseAnc,
            boseQuietMode = brandState.boseQuiet,
            boseMultiPointEnabled = brandState.boseMultiPoint,
            jblAmbientAware = brandState.jblAmbient,
            jblTalkThru = brandState.jblTalk,
            jblGamingMode = brandState.jblGaming,
            jblFindMyRingerActive = brandState.jblRinger,
            genericVolumeTrim = brandState.genericTrim,

            // Indian Brand controls mapping
            boatBeastMode = brandState.boatBeast,
            boatEnxMode = brandState.boatEnx,
            noiseHyperSync = brandState.noiseHyper,
            noiseQuadMicEnc = brandState.noiseEnc,
            noiseGamingMode = brandState.noiseGaming,
            boultCombatMode = brandState.boultCombat,
            boultZenEnc = brandState.boultZen,
            indianBrandLowLatency = brandState.indLatency,
            indianBrandEnc = brandState.indEnc,

            // Product controls mapping
            earbudsGestureAction = productState.earbudsGesture,
            earbudsConversationAwareness = productState.earbudsConv,
            earbudsInEarDetection = productState.earbudsInEar,
            earbudsGameMode = productState.earbudsGame,
            headphonesAncLevel = productState.headphonesAnc,
            headbandWearingSensor = productState.headbandSensor,
            highResLdacAptx = productState.highResCodecs,
            speakToChatEnabled = productState.speakToChat,
            speakToChatSensitivity = productState.speakSens,
            speakerStereoPairLinked = productState.speakerLinked,
            speakerBassBoost = productState.speakerBass,
            speakerLedMode = productState.speakerLed,
            speakerGainTrim = productState.speakerGain,
            speakerMultiHostEnabled = productState.speakerMultiHost
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SonoKitUiState()
    )

    fun startScan() {
        scanner.startScan()
    }

    fun stopScan() {
        scanner.stopScan()
    }

    fun toggleRssiScannerBottomSheet(visible: Boolean) {
        _isRssiBottomSheetOpen.value = visible
    }

    fun toggleConnectDeviceSheet(visible: Boolean) {
        _isConnectDeviceSheetOpen.value = visible
    }

    fun openBrandCatalog() {
        _selectedBrandId.value = null
        _isBrandCatalogOpen.value = true
    }

    fun closeBrandCatalog() {
        _isBrandCatalogOpen.value = false
        _selectedBrandId.value = null
    }

    fun selectBrand(brandId: String?) {
        _selectedBrandId.value = brandId
    }

    fun triggerBrandDiscoveryScan(brandName: String, modelName: String? = null) {
        scanner.triggerBrandDiscoveryScan(brandName, modelName)
        modelName?.let { name ->
            val addedDev = scanner.scannedDevices.value.find { it.name == name }
            addedDev?.let { dev ->
                connectDevice(dev.address)
            }
        }
    }

    fun setCurrentNavigationTab(tabIndex: Int) {
        _currentNavigationTab.value = tabIndex
    }

    fun selectDevice(address: String?) {
        _customSelectedDeviceAddress.value = address
        viewModelScope.launch {
            userPreferencesRepository.setSelectedDeviceAddress(address)
            address?.let { addr ->
                scanner.scannedDevices.value.find { it.address == addr }?.let { dev ->
                    driverRegistry.createAndRegisterDriver(dev.name, dev.address, dev.deviceType)
                }
            }
        }
    }

    fun toggleDeviceSelection(address: String) {
        val current = _selectedDeviceAddresses.value.toMutableSet()
        if (current.contains(address)) {
            current.remove(address)
        } else {
            current.add(address)
        }
        _selectedDeviceAddresses.value = current
    }

    fun selectAllDevices() {
        val allAddresses = scanner.scannedDevices.value.map { it.address }.toSet()
        _selectedDeviceAddresses.value = allAddresses
    }

    fun clearDeviceSelection() {
        _selectedDeviceAddresses.value = emptySet()
    }

    fun connectDevice(address: String) {
        viewModelScope.launch {
            val dev = scanner.scannedDevices.value.find { it.address == address }
            val name = dev?.name ?: "Audio Device"
            val type = dev?.deviceType

            val driver = driverRegistry.createAndRegisterDriver(name, address, type)
            driver.connect()

            scanner.updateDeviceConnectionState(address, ConnectionState.CONNECTED)
            audioDeviceRepository.updateConnectionStatus(address, true)
            selectDevice(address)
        }
    }

    fun disconnectDevice(address: String) {
        viewModelScope.launch {
            val driver = driverRegistry.activeDriver.value
            if (driver?.deviceId == address || (driver as? com.android.sonokit.driver.AirPods4Driver)?.macAddress == address) {
                driver.disconnect()
            }
            scanner.updateDeviceConnectionState(address, ConnectionState.DISCONNECTED)
            audioDeviceRepository.updateConnectionStatus(address, false)
        }
    }

    fun batchConnectSelected() {
        val selected = _selectedDeviceAddresses.value
        selected.forEach { address ->
            connectDevice(address)
        }
    }

    fun batchDisconnectSelected() {
        val selected = _selectedDeviceAddresses.value
        selected.forEach { address ->
            disconnectDevice(address)
        }
    }

    fun batchApplyPresetToSelected(preset: EqPresetEntity) {
        applyEqPreset(preset)
    }

    fun setBandGain(bandIndex: Int, gainDb: Float) {
        dspEngine.setBandGain(bandIndex, gainDb)
    }

    fun set31BandGains(gainsDb: List<Float>) {
        dspEngine.set31BandGains(gainsDb)
    }

    fun applyEqPreset(preset: EqPresetEntity) {
        _activeEqPreset.value = preset
        dspEngine.set31BandGains(preset.bands)
    }

    fun setAudioBalance(balance: Float) {
        dspEngine.setAudioBalance(balance)
        viewModelScope.launch {
            userPreferencesRepository.setAudioBalance(balance)
        }
    }

    fun resetBalance() {
        setAudioBalance(0.0f)
    }

    fun setMasterLimiterEnabled(enabled: Boolean) {
        dspEngine.setLimiterEnabled(enabled)
        viewModelScope.launch {
            userPreferencesRepository.setMasterLimiterEnabled(enabled)
        }
    }

    fun setMasterLimiterThreshold(thresholdDb: Float) {
        dspEngine.setLimiterThreshold(thresholdDb)
        viewModelScope.launch {
            userPreferencesRepository.setMasterLimiterThreshold(thresholdDb)
        }
    }

    fun setAncMode(ancMode: AncMode) {
        _ancMode.value = ancMode
        viewModelScope.launch {
            driverRegistry.activeDriver.value?.setAncMode(ancMode)
        }
    }

    fun setSpatialAudioEnabled(enabled: Boolean) {
        _spatialAudioEnabled.value = enabled
        viewModelScope.launch {
            driverRegistry.activeDriver.value?.setSpatialAudio(enabled)
        }
    }

    // Brand Control Setters
    fun setAirPodsStemSqueezeAction(action: String) { _airPodsStemSqueezeAction.value = action }
    fun setAirPodsConversationAwareness(enabled: Boolean) { _airPodsConversationAwareness.value = enabled }
    fun setAirPodsInEarDetection(enabled: Boolean) { _airPodsInEarDetection.value = enabled }
    fun setAirPodsHeadTracking(enabled: Boolean) { _airPodsHeadTracking.value = enabled }
    fun setAirPodsVoiceIsolation(enabled: Boolean) { _airPodsVoiceIsolation.value = enabled }
    fun setAirPodsLoudSoundReduction(enabled: Boolean) { _airPodsLoudSoundReduction.value = enabled }
    fun setAirPodsDigitalCrownRotation(rotation: String) { _airPodsDigitalCrownRotation.value = rotation }
    fun setAirPodsHeadGestures(enabled: Boolean) { _airPodsHeadGestures.value = enabled }
    fun setAirPodsVolumeSwipe(enabled: Boolean) { _airPodsVolumeSwipe.value = enabled }
    fun setAirPodsAmbientSlider(level: Float) { _airPodsAmbientSlider.value = level }
    fun setSonyLdacHighRes(enabled: Boolean) { _sonyLdacHighRes.value = enabled }
    fun setSonyAncLevel(level: Float) { _sonyAncLevel.value = level }
    fun setSonySpeakToChat(enabled: Boolean) { _sonySpeakToChat.value = enabled }
    fun setSonySpeakToChatSensitivity(sensitivity: String) { _sonySpeakToChatSensitivity.value = sensitivity }
    fun setSonyAdaptiveSoundControl(enabled: Boolean) { _sonyAdaptiveSoundControl.value = enabled }
    fun setBoseAncLevel(level: Float) { _boseAncLevel.value = level }
    fun setBoseQuietMode(enabled: Boolean) { _boseQuietMode.value = enabled }
    fun setBoseMultiPointEnabled(enabled: Boolean) { _boseMultiPointEnabled.value = enabled }
    fun setJblAmbientAware(enabled: Boolean) { _jblAmbientAware.value = enabled }
    fun setJblTalkThru(enabled: Boolean) { _jblTalkThru.value = enabled }
    fun setJblGamingMode(enabled: Boolean) { _jblGamingMode.value = enabled }
    fun setJblFindMyRingerActive(active: Boolean) { _jblFindMyRingerActive.value = active }
    fun setGenericVolumeTrim(trimDb: Float) { _genericVolumeTrim.value = trimDb }

    // Indian Brand Control Setters
    fun setBoatBeastMode(enabled: Boolean) {
        _boatBeastMode.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? com.android.sonokit.driver.BoatDriver)?.setBeastMode(enabled)
        }
    }
    fun setBoatEnxMode(enabled: Boolean) {
        _boatEnxMode.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? com.android.sonokit.driver.BoatDriver)?.setEnxMode(enabled)
        }
    }
    fun setNoiseQuadMicEnc(enabled: Boolean) {
        _noiseQuadMicEnc.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? com.android.sonokit.driver.NoiseDriver)?.setQuadMicEnc(enabled)
        }
    }
    fun setNoiseGamingMode(enabled: Boolean) {
        _noiseGamingMode.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? com.android.sonokit.driver.NoiseDriver)?.setLowLatencyGamingMode(enabled)
        }
    }
    fun setBoultCombatMode(enabled: Boolean) {
        _boultCombatMode.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? com.android.sonokit.driver.BoultDriver)?.setCombatLowLatency(enabled)
        }
    }
    fun setBoultZenEnc(enabled: Boolean) {
        _boultZenEnc.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? com.android.sonokit.driver.BoultDriver)?.setZenEnc(enabled)
        }
    }
    fun setIndianBrandLowLatency(enabled: Boolean) {
        _indianBrandLowLatency.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? com.android.sonokit.driver.IndianBrandDriver)?.setLowLatency(enabled)
        }
    }
    fun setIndianBrandEnc(enabled: Boolean) {
        _indianBrandEnc.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? com.android.sonokit.driver.IndianBrandDriver)?.setEnc(enabled)
        }
    }

    // Product-Type Control Setters
    fun setEarbudsGestureAction(action: String) { _earbudsGestureAction.value = action }
    fun setEarbudsConversationAwareness(enabled: Boolean) { _earbudsConversationAwareness.value = enabled }
    fun setEarbudsInEarDetection(enabled: Boolean) { _earbudsInEarDetection.value = enabled }
    fun setEarbudsGameMode(enabled: Boolean) { _earbudsGameMode.value = enabled }
    fun setHeadphonesAncLevel(level: Float) { _headphonesAncLevel.value = level }
    fun setHeadbandWearingSensor(enabled: Boolean) { _headbandWearingSensor.value = enabled }
    fun setHighResLdacAptx(enabled: Boolean) { _highResLdacAptx.value = enabled }
    fun setSpeakToChatEnabled(enabled: Boolean) { _speakToChatEnabled.value = enabled }
    fun setSpeakToChatSensitivity(sensitivity: String) { _speakToChatSensitivity.value = sensitivity }
    fun toggleSpeakerStereoPair() { _speakerStereoPairLinked.value = !_speakerStereoPairLinked.value }
    fun setSpeakerBassBoost(enabled: Boolean) { _speakerBassBoost.value = enabled }
    fun setSpeakerLedMode(mode: String) { _speakerLedMode.value = mode }
    fun setSpeakerGainTrim(gainDb: Float) { _speakerGainTrim.value = gainDb }
    fun setSpeakerMultiHostEnabled(enabled: Boolean) { _speakerMultiHostEnabled.value = enabled }

    override fun onCleared() {
        scanner.stopScan()
        dspEngine.release()
    }
}
