package com.android.sonokit.ui

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.sonokit.data.db.AudioDeviceEntity
import com.android.sonokit.data.db.DeviceSettingsEntity
import com.android.sonokit.data.db.EqPresetEntity
import com.android.sonokit.data.preferences.ConfiguredDeviceSettingsStore
import com.android.sonokit.data.preferences.SavedDeviceConfig
import com.android.sonokit.data.preferences.UserPreferencesManager
import com.android.sonokit.data.repository.AudioDeviceRepository
import com.android.sonokit.data.repository.EqPresetRepository
import com.android.sonokit.data.repository.UserPreferencesRepository
import com.android.sonokit.driver.AirPodPlacementState
import com.android.sonokit.driver.AirPodsCustomEqState
import com.android.sonokit.driver.AirPodsHardwareInfo
import com.android.sonokit.driver.AirPodsHeadGestureEngine
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.AppleAirPodsDriver
import com.android.sonokit.driver.AppleModelSpec
import com.android.sonokit.driver.BatteryState
import com.android.sonokit.driver.CodecType
import com.android.sonokit.driver.DeviceCapability
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.driver.DriverRegistry
import com.android.sonokit.driver.SonyMdrDriver
import com.android.sonokit.driver.SonyMdrCapabilities
import com.android.sonokit.driver.WiredAudioDriver
import com.android.sonokit.dsp.AudioDspEngine
import com.android.sonokit.dsp.DspState
import com.android.sonokit.dsp.SpatialAudioMode
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.runtime.SonoKitRuntime
import com.android.sonokit.scanner.AudioDeviceMetadata
import com.android.sonokit.scanner.AudioDeviceScanner
import com.android.sonokit.session.AudioSessionMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(
    application: Application,
    val audioDeviceRepository: AudioDeviceRepository,
    val eqPresetRepository: EqPresetRepository,
    val userPreferencesRepository: UserPreferencesRepository,
    val dspEngine: AudioDspEngine,
    val scanner: AudioDeviceScanner,
    val driverRegistry: DriverRegistry,
    val audioSessionMonitor: AudioSessionMonitor = AudioSessionMonitor(
        context = application,
        dspEngine = dspEngine,
        deviceScanner = scanner
    ),
    private val configuredSettingsStore: ConfiguredDeviceSettingsStore = ConfiguredDeviceSettingsStore(application),
    private val sharedRuntime: SonoKitRuntime? = null
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        runtime = SonoKitRuntime.getInstance(application)
    )

    private constructor(application: Application, runtime: SonoKitRuntime) : this(
        application = application,
        audioDeviceRepository = runtime.audioDeviceRepository,
        eqPresetRepository = runtime.eqPresetRepository,
        userPreferencesRepository = runtime.userPreferencesRepository,
        dspEngine = runtime.dspEngine,
        scanner = runtime.scanner,
        driverRegistry = runtime.driverRegistry,
        audioSessionMonitor = runtime.audioSessionMonitor,
        configuredSettingsStore = runtime.configuredSettingsStore,
        sharedRuntime = runtime
    )

    private val _selectedDeviceAddresses = MutableStateFlow<Set<String>>(emptySet())
    private var isUiStateReady = false
    private val _isRssiBottomSheetOpen = MutableStateFlow(false)
    private val _isConnectDeviceSheetOpen = MutableStateFlow(false)
    private val _isBrandCatalogOpen = MutableStateFlow(false)
    private val _selectedBrandId = MutableStateFlow<String?>(null)
    private val _currentNavigationTab = MutableStateFlow(0)
    private val _navigateToDetail = MutableStateFlow<String?>(null)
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
    private val _airPodsPersonalizedVolume = MutableStateFlow(true)
    private val _airPodsSleepDetection = MutableStateFlow(true)
    private val _airPodsAdaptiveAudioSlider = MutableStateFlow(50.0f)
    private val _airPodsAutomaticHeadDetection = MutableStateFlow(true)
    private val _airPodsLeftStemAction = MutableStateFlow("Listening Modes")
    private val _airPodsRightStemAction = MutableStateFlow("Listening Modes")
    private val _airPodsListeningModeCycle = MutableStateFlow(
        setOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE)
    )
    private val _airPodsOneBudAnc = MutableStateFlow(false)
    private val _airPodsMicrophoneSelection = MutableStateFlow("Automatic")
    private val _airPodsPressHoldSpeed = MutableStateFlow("Default")
    private val _airPodsPressHoldDuration = MutableStateFlow("Default")
    private val _airPodsToneVolume = MutableStateFlow(80)
    private val _airPodsCaseChargingSounds = MutableStateFlow(true)
    private val _airPodsConnectAutomatically = MutableStateFlow(true)
    private val _airPodsEarDetectionStatus = MutableStateFlow(false to false)
    private val _airPodsBudPlacementStatus = MutableStateFlow(
        AirPodPlacementState.OUT_OF_EAR to AirPodPlacementState.OUT_OF_EAR
    )
    private val _airPodsAnnounceCalls = MutableStateFlow(true)
    private val _airPodsCallMicMuted = MutableStateFlow(false)
    private val _airPodsHardwareSerial = MutableStateFlow<String?>(null)
    private val _airPodsHardwareFirmware = MutableStateFlow<String?>(null)
    private val _airPodsHardwareModelNumber = MutableStateFlow<String?>(null)
    private val _airPodsAccommodationTone = MutableStateFlow("Balanced")

    // Apple AirPods Driver-Bridged State (reactive from AppleAirPodsDriver)
    private val _airPodsCapabilities = MutableStateFlow<Set<DeviceCapability>>(emptySet())
    private val _airPodsModelSpec = MutableStateFlow<AppleModelSpec?>(null)
    private val _airPodsBatteryStatus = MutableStateFlow<BatteryState?>(null)
    private val _airPodsHardwareLinkActive = MutableStateFlow(false)
    private val _airPodsLinkStatus = MutableStateFlow("Disconnected")
    private val _airPodsConversationDucking = MutableStateFlow(false)
    private val _airPodsHeadTrackingStatus = MutableStateFlow("Idle")
    private val _airPodsLastHeadGesture = MutableStateFlow<String?>(null)
    private val _airPodsSpatializerStatus = MutableStateFlow("Unavailable")
    private val _airPodsDisplayName = MutableStateFlow<String?>(null)
    private val _airPodsAllowOffListeningMode = MutableStateFlow(true)
    private val _airPodsCallControlFlipped = MutableStateFlow(false)
    private val _airPodsVolumeSwipeDuration = MutableStateFlow("Default")
    private val _airPodsOptimizedCharging = MutableStateFlow(false)
    private val _airPodsCustomEq = MutableStateFlow(AirPodsCustomEqState())
    private val _airPodsHardwareInfo = MutableStateFlow(AirPodsHardwareInfo())
    private val _airPodsCaDuckTargetPercent = MutableStateFlow(44)
    private val _airPodsCaRelativeVolume = MutableStateFlow(true)
    private val _airPodsCaPauseMedia = MutableStateFlow(false)
    private val _airPodsHeadGestureTesting = MutableStateFlow(false)
    private val _airPodsStemSingleLeft = MutableStateFlow("Default")
    private val _airPodsStemSingleRight = MutableStateFlow("Default")
    private val _airPodsStemDoubleLeft = MutableStateFlow("Default")
    private val _airPodsStemDoubleRight = MutableStateFlow("Default")
    private val _airPodsStemTripleLeft = MutableStateFlow("Default")
    private val _airPodsStemTripleRight = MutableStateFlow("Default")
    private val _airPodsHeadOrientation = MutableStateFlow(AirPodsHeadGestureEngine.HeadOrientationSample())
    private val _airPodsCaseLidOpen = MutableStateFlow<Boolean?>(null)
    private val _airPodsCaseLastSeenMs = MutableStateFlow<Long?>(null)
    private val _airPodsBleRssi = MutableStateFlow<Int?>(null)
    private val _airPodsLastLocationLabel = MutableStateFlow<String?>(null)
    private val _airPodsLastLocationCoords = MutableStateFlow<Pair<Double, Double>?>(null)
    private val _airPodsHasProximityKeys = MutableStateFlow(false)

    private val _sonyLdacHighRes = MutableStateFlow(true)
    private val _sonyAncLevel = MutableStateFlow(15.0f)
    private val _sonySpeakToChat = MutableStateFlow(false)
    private val _sonySpeakToChatSensitivity = MutableStateFlow("Auto")
    private val _sonySpeakToChatPauseTime = MutableStateFlow("10s")
    private val _sonyAdaptiveSoundControl = MutableStateFlow(true)
    private val _sonyAdaptiveSoundControlMode = MutableStateFlow("Adaptive")
    private val _sonyWearingDetection = MutableStateFlow(true)
    private val _sonyQuickAttention = MutableStateFlow(false)
    private val _sonyAutoNCOptimizer = MutableStateFlow(true)
    private val _sonyDseeEnabled = MutableStateFlow(true)
    private val _sonyDseeMode = MutableStateFlow("Auto")
    private val _sonySpatialSoundMode = MutableStateFlow("Off")
    private val _sonyHeadTracking = MutableStateFlow(false)
    private val _sonyEqPreset = MutableStateFlow("Clear Bass")
    private val _sonyMultipointEnabled = MutableStateFlow(true)
    private val _sonyActiveMultipointDevice = MutableStateFlow(0)
    private val _sonyCodecPriority = MutableStateFlow("Auto")
    private val _sonyButtonLeftAction = MutableStateFlow("NC/Ambient")
    private val _sonyButtonRightAction = MutableStateFlow("Voice Assistant")
    private val _sonyAutoPowerOff = MutableStateFlow("30m")
    private val _sonyVoiceGuidance = MutableStateFlow(true)
    private val _sonyVoiceGuidanceLanguage = MutableStateFlow("English")
    private val _sonyNCAlert = MutableStateFlow(false)
    private val _sonyWindNoiseReduction = MutableStateFlow(true)
    private val _sonyCapabilities = MutableStateFlow<SonyMdrCapabilities?>(null)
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
    private var lastLocationSnapshotMs: Long = 0L

    init {
        restoreSavedAirPodsLocationSnapshot()
        audioSessionMonitor.startMonitoring()
        scanner.refreshDevices()
        val activeDev = scanner.activeRoutingDevice.value ?: scanner.scannedDevices.value.firstOrNull()
        activeDev?.let { dev ->
            val driver = driverRegistry.createAndRegisterDriver(dev.name, dev.address, dev.deviceType)
            if (dev.connectionState == ConnectionState.CONNECTED) {
                driverRegistry.setActiveDriver(driver.deviceId)
                viewModelScope.launch { driver.connect() }
            }
        }

        // Restore persisted DSP settings into AudioDspEngine
        viewModelScope.launch {
            userPreferencesRepository.audioBalance.distinctUntilChanged().collect { bal ->
                if (dspEngine.balance.value != bal) dspEngine.setAudioBalance(bal)
            }
        }
        viewModelScope.launch {
            userPreferencesRepository.masterLimiterEnabled.distinctUntilChanged().collect { enabled ->
                if (dspEngine.limiterConfig.value.enabled != enabled) dspEngine.setLimiterEnabled(enabled)
            }
        }
        viewModelScope.launch {
            userPreferencesRepository.masterLimiterThreshold.distinctUntilChanged().collect { threshold ->
                if (dspEngine.limiterConfig.value.thresholdDb != threshold) dspEngine.setLimiterThreshold(threshold)
            }
        }
        viewModelScope.launch {
            userPreferencesRepository.dspEnabled.distinctUntilChanged().collect { enabled ->
                if (dspEngine.dspState.value.isEnabled != enabled) dspEngine.setDspEnabled(enabled)
            }
        }

        // Auto-register and auto-connect driver whenever active OS routing device changes
        viewModelScope.launch {
            scanner.activeRoutingDevice
                .distinctUntilChanged { old, new ->
                    old?.address == new?.address && old?.connectionState == new?.connectionState
                }
                .collect { dev ->
                    if (dev != null) {
                        val driver = driverRegistry.createAndRegisterDriver(dev.name, dev.address, dev.deviceType)
                        val currentActive = driverRegistry.activeDriver.value
                        if (currentActive == null ||
                            currentActive is WiredAudioDriver ||
                            currentActive.deviceId != driver.deviceId
                        ) {
                            driverRegistry.setActiveDriver(driver.deviceId)
                        }
                        val driverConn = driver.connectionState.value
                        val needsAppleHardwareLink = driver is AppleAirPodsDriver &&
                            !driver.isHardwareLinkActive.value &&
                            dev.connectionState == ConnectionState.CONNECTED
                        if ((driverConn != ConnectionState.CONNECTED && driverConn != ConnectionState.CONNECTING) ||
                            needsAppleHardwareLink
                        ) {
                            viewModelScope.launch { driver.connect() }
                        }
                        if (driver is AppleAirPodsDriver) {
                            refreshAirPodsLocationSnapshot()
                        }
                    }
                }
        }

        viewModelScope.launch {
            eqPresetRepository.allPresets.collect { presets ->
                if (_activeEqPreset.value == null && presets.isNotEmpty()) {
                    val defaultPreset = presets.find { it.name.equals("Flat", ignoreCase = true) } ?: presets.first()
                    applyEqPreset(defaultPreset)
                }
            }
        }

        // Bridge Sony MDR driver capabilities and feature StateFlows directly
        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.capabilitiesFlow }
                .distinctUntilChanged()
                .collect { capabilities ->
                    _sonyCapabilities.value = capabilities
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.ncLevel }
                .distinctUntilChanged()
                .collect { level ->
                    _sonyAncLevel.value = level.toFloat()
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.speakToChatEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonySpeakToChat.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.speakToChatSensitivity }
                .distinctUntilChanged()
                .collect { sensitivity ->
                    _sonySpeakToChatSensitivity.value = sensitivity
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.speakToChatPauseTime }
                .distinctUntilChanged()
                .collect { pauseTime ->
                    _sonySpeakToChatPauseTime.value = pauseTime
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.adaptiveSoundControlEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyAdaptiveSoundControl.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.adaptiveSoundControlMode }
                .distinctUntilChanged()
                .collect { mode ->
                    _sonyAdaptiveSoundControlMode.value = mode
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.wearingDetectionEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyWearingDetection.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.quickAttentionEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyQuickAttention.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.autoNCOptimizerEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyAutoNCOptimizer.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.dseeEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyDseeEnabled.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.dseeMode }
                .distinctUntilChanged()
                .collect { mode ->
                    _sonyDseeMode.value = mode
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.spatialSoundMode }
                .distinctUntilChanged()
                .collect { mode ->
                    _sonySpatialSoundMode.value = mode
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.headTrackingEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyHeadTracking.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.eqPreset }
                .distinctUntilChanged()
                .collect { preset ->
                    _sonyEqPreset.value = preset
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.multipointEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyMultipointEnabled.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.activeMultipointDevice }
                .distinctUntilChanged()
                .collect { deviceIndex ->
                    _sonyActiveMultipointDevice.value = deviceIndex
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.codecPriority }
                .distinctUntilChanged()
                .collect { codec ->
                    _sonyCodecPriority.value = codec
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.buttonLeftAction }
                .distinctUntilChanged()
                .collect { action ->
                    _sonyButtonLeftAction.value = action
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.buttonRightAction }
                .distinctUntilChanged()
                .collect { action ->
                    _sonyButtonRightAction.value = action
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.autoPowerOffTime }
                .distinctUntilChanged()
                .collect { time ->
                    _sonyAutoPowerOff.value = time
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.voiceGuidanceEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyVoiceGuidance.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.voiceGuidanceLanguage }
                .distinctUntilChanged()
                .collect { language ->
                    _sonyVoiceGuidanceLanguage.value = language
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.ncAlertEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyNCAlert.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<SonyMdrDriver>()
                .flatMapLatest { it.windNoiseReductionEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _sonyWindNoiseReduction.value = enabled
                }
        }

        // Bridge Apple AirPods driver capabilities and feature StateFlows directly
        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.capabilitiesFlow }
                .distinctUntilChanged()
                .collect { capabilities ->
                    _airPodsCapabilities.value = capabilities
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.currentModelSpec }
                .distinctUntilChanged()
                .collect { spec ->
                    _airPodsModelSpec.value = spec
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.batteryStatus }
                .distinctUntilChanged()
                .collect { battery ->
                    _airPodsBatteryStatus.value = battery
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.isHardwareLinkActive }
                .distinctUntilChanged()
                .collect { active ->
                    _airPodsHardwareLinkActive.value = active
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.currentAncMode }
                .distinctUntilChanged()
                .collect { mode ->
                    _ancMode.value = mode
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.spatialAudioEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _spatialAudioEnabled.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.conversationAwareness }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsConversationAwareness.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.inEarDetection }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsInEarDetection.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.headTrackingEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsHeadTracking.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.voiceIsolationEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsVoiceIsolation.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.loudSoundReductionEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsLoudSoundReduction.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.digitalCrownRotation }
                .distinctUntilChanged()
                .collect { rotation ->
                    _airPodsDigitalCrownRotation.value = rotation
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.headGesturesEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsHeadGestures.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.volumeSwipeEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsVolumeSwipe.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.ambientSliderLevel }
                .distinctUntilChanged()
                .collect { level ->
                    _airPodsAmbientSlider.value = level
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.personalizedVolumeEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsPersonalizedVolume.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.sleepDetectionEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsSleepDetection.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.adaptiveAudioSlider }
                .distinctUntilChanged()
                .collect { level ->
                    _airPodsAdaptiveAudioSlider.value = level
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.automaticHeadDetectionEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    _airPodsAutomaticHeadDetection.value = enabled
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.stemSqueezeAction }
                .distinctUntilChanged()
                .collect { action ->
                    _airPodsStemSqueezeAction.value = action
                }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.leftStemPressHoldAction }
                .distinctUntilChanged()
                .collect { action -> _airPodsLeftStemAction.value = action }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.rightStemPressHoldAction }
                .distinctUntilChanged()
                .collect { action -> _airPodsRightStemAction.value = action }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.listeningModeCycleSet }
                .distinctUntilChanged()
                .collect { cycle -> _airPodsListeningModeCycle.value = cycle }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.oneBudAncEnabled }
                .distinctUntilChanged()
                .collect { enabled -> _airPodsOneBudAnc.value = enabled }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.microphoneSelection }
                .distinctUntilChanged()
                .collect { mic -> _airPodsMicrophoneSelection.value = mic }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.pressHoldSpeed }
                .distinctUntilChanged()
                .collect { speed -> _airPodsPressHoldSpeed.value = speed }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.pressHoldDuration }
                .distinctUntilChanged()
                .collect { dur -> _airPodsPressHoldDuration.value = dur }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.toneVolume }
                .distinctUntilChanged()
                .collect { vol -> _airPodsToneVolume.value = vol }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.caseChargingSoundsEnabled }
                .distinctUntilChanged()
                .collect { enabled -> _airPodsCaseChargingSounds.value = enabled }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.connectAutomatically }
                .distinctUntilChanged()
                .collect { auto -> _airPodsConnectAutomatically.value = auto }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.earDetectionStatus }
                .distinctUntilChanged()
                .collect { status -> _airPodsEarDetectionStatus.value = status }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.deviceSerialNumber }
                .distinctUntilChanged()
                .collect { serial -> _airPodsHardwareSerial.value = serial }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.deviceFirmwareVersion }
                .distinctUntilChanged()
                .collect { fw -> _airPodsHardwareFirmware.value = fw }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.deviceModelNumber }
                .distinctUntilChanged()
                .collect { modelNo -> _airPodsHardwareModelNumber.value = modelNo }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.linkStatus }
                .distinctUntilChanged()
                .collect { status -> _airPodsLinkStatus.value = status }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.conversationAwarenessDucking }
                .distinctUntilChanged()
                .collect { ducking -> _airPodsConversationDucking.value = ducking }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.headTrackingLiveStatus }
                .distinctUntilChanged()
                .collect { status -> _airPodsHeadTrackingStatus.value = status }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.lastHeadGesture }
                .distinctUntilChanged()
                .collect { gesture -> _airPodsLastHeadGesture.value = gesture }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.spatializerStatus }
                .distinctUntilChanged()
                .collect { status -> _airPodsSpatializerStatus.value = status }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.deviceDisplayName }
                .distinctUntilChanged()
                .collect { name -> _airPodsDisplayName.value = name }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.allowOffListeningMode }
                .distinctUntilChanged()
                .collect { allowOff -> _airPodsAllowOffListeningMode.value = allowOff }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.callControlFlipped }
                .distinctUntilChanged()
                .collect { flipped -> _airPodsCallControlFlipped.value = flipped }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.volumeSwipeDuration }
                .distinctUntilChanged()
                .collect { dur -> _airPodsVolumeSwipeDuration.value = dur }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.optimizedChargingEnabled }
                .distinctUntilChanged()
                .collect { enabled -> _airPodsOptimizedCharging.value = enabled }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.customEq }
                .distinctUntilChanged()
                .collect { eq -> _airPodsCustomEq.value = eq }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.hardwareInfo }
                .distinctUntilChanged()
                .collect { info -> _airPodsHardwareInfo.value = info }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.caDuckTargetPercent }
                .distinctUntilChanged()
                .collect { pct -> _airPodsCaDuckTargetPercent.value = pct }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.caRelativeVolume }
                .distinctUntilChanged()
                .collect { rel -> _airPodsCaRelativeVolume.value = rel }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.caPauseMedia }
                .distinctUntilChanged()
                .collect { pause -> _airPodsCaPauseMedia.value = pause }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.headGestureTesting }
                .distinctUntilChanged()
                .collect { testing -> _airPodsHeadGestureTesting.value = testing }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.stemSinglePressLeft }
                .distinctUntilChanged()
                .collect { action -> _airPodsStemSingleLeft.value = action }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.stemSinglePressRight }
                .distinctUntilChanged()
                .collect { action -> _airPodsStemSingleRight.value = action }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.stemDoublePressLeft }
                .distinctUntilChanged()
                .collect { action -> _airPodsStemDoubleLeft.value = action }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.stemDoublePressRight }
                .distinctUntilChanged()
                .collect { action -> _airPodsStemDoubleRight.value = action }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.stemTriplePressLeft }
                .distinctUntilChanged()
                .collect { action -> _airPodsStemTripleLeft.value = action }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.stemTriplePressRight }
                .distinctUntilChanged()
                .collect { action -> _airPodsStemTripleRight.value = action }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.headOrientationSample }
                .distinctUntilChanged()
                .collect { sample -> _airPodsHeadOrientation.value = sample }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.caseLidOpen }
                .distinctUntilChanged()
                .collect { open -> _airPodsCaseLidOpen.value = open }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.caseLastSeenMs }
                .distinctUntilChanged()
                .collect { ts -> if (ts != null) _airPodsCaseLastSeenMs.value = ts }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.bleRssi }
                .distinctUntilChanged()
                .collect { rssi -> if (rssi != null) _airPodsBleRssi.value = rssi }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.proximityKeysAvailable }
                .distinctUntilChanged()
                .collect { hasKeys -> _airPodsHasProximityKeys.value = hasKeys }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.budPlacementStatus }
                .distinctUntilChanged()
                .collect { placement -> _airPodsBudPlacementStatus.value = placement }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.announceCallsEnabled }
                .distinctUntilChanged()
                .collect { enabled -> _airPodsAnnounceCalls.value = enabled }
        }

        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { it.callMicMuted }
                .distinctUntilChanged()
                .collect { muted -> _airPodsCallMicMuted.value = muted }
        }

        // Feed live Apple BLE 0x004C beacons into the active/registered Apple driver
        viewModelScope.launch {
            scanner.lastAppleBeaconTimestampMs.collect { ts ->
                val beacon = scanner.latestAppleBeacon.value
                val rssi = scanner.latestAppleBeaconRssi.value
                if (beacon != null) {
                    val targetDriver = (driverRegistry.activeDriver.value as? AppleAirPodsDriver)
                        ?: driverRegistry.availableDrivers.value.filterIsInstance<AppleAirPodsDriver>().firstOrNull()
                    targetDriver?.updateFromBeacon(beacon, rssi)
                    ts?.let { _airPodsCaseLastSeenMs.value = it }
                    rssi?.let { _airPodsBleRssi.value = it }
                    beacon.lidOpen?.let { _airPodsCaseLidOpen.value = it }
                    val now = System.currentTimeMillis()
                    if (now - lastLocationSnapshotMs >= 30_000L) {
                        lastLocationSnapshotMs = now
                        refreshAirPodsLocationSnapshot()
                    }
                }
            }
        }

        // Sync live Apple AAP battery telemetry back into scanner metadata for dashboard & chips
        viewModelScope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { drv -> drv.batteryStatus.map { drv.macAddress to it } }
                .distinctUntilChanged()
                .collect { (mac, battery) ->
                    if (battery.leftEarbud != null ||
                        battery.rightEarbud != null ||
                        battery.case != null ||
                        battery.singleBattery != null
                    ) {
                        scanner.updateDeviceBattery(mac, battery)
                    }
                }
        }
    }

    private data class ScannerStateCombined(
        val scannedDevices: List<AudioDeviceMetadata>,
        val configuredDevices: List<AudioDeviceMetadata>,
        val isScanning: Boolean,
        val activeRoutingDevice: AudioDeviceMetadata?,
        val lastRoutingEvent: String?
    )

    private val scannerFlow = combine(
        scanner.scannedDevices,
        audioDeviceRepository.allDevices,
        scanner.isScanning,
        scanner.activeRoutingDevice,
        scanner.lastRoutingEvent
    ) { scanned, configuredEntities, scanning, active, lastEvent ->
        val configuredList = configuredEntities.map { entity ->
            val live = scanned.find { it.address.equals(entity.address, ignoreCase = true) }
            val parsedType = runCatching { DeviceType.valueOf(entity.deviceType) }.getOrDefault(DeviceType.GENERIC_BLUETOOTH)
            val parsedCodec = runCatching { CodecType.valueOf(entity.activeCodec) }.getOrDefault(CodecType.UNKNOWN)
            val savedBattery = BatteryState(
                leftEarbud = entity.batteryLeft,
                rightEarbud = entity.batteryRight,
                case = entity.batteryCase
            )
            AudioDeviceMetadata(
                id = live?.id ?: entity.address,
                name = live?.name?.takeIf { it.isNotBlank() } ?: entity.name,
                address = entity.address,
                deviceType = live?.deviceType ?: parsedType,
                connectionState = live?.connectionState ?: ConnectionState.DISCONNECTED,
                rssi = live?.rssi,
                activeCodec = live?.activeCodec?.takeIf { it != CodecType.UNKNOWN } ?: parsedCodec,
                batteryState = live?.batteryState?.takeIf {
                    it.leftEarbud != null || it.rightEarbud != null || it.case != null || it.singleBattery != null
                } ?: savedBattery,
                isWired = live?.isWired ?: (parsedType == DeviceType.WIRED),
                isCompanionAssociated = live?.isCompanionAssociated ?: false,
                audioPortType = live?.audioPortType
            )
        }
        ScannerStateCombined(scanned, configuredList, scanning, active, lastEvent)
    }

    private data class DspPrefsCombined(
        val balance: Float,
        val limiterEnabled: Boolean,
        val limiterThreshold: Float,
        val bandGains: List<Float>,
        val savedSelectedAddress: String?,
        val dspState: DspState,
        val attachedSessions: Set<Int>
    )

    private val dspEngineStatusFlow = combine(
        dspEngine.dspState,
        dspEngine.attachedSessionIds
    ) { state, sessions ->
        state to sessions
    }

    private val dspPrefsFlow = combine(
        combine(
            userPreferencesRepository.audioBalance,
            userPreferencesRepository.masterLimiterEnabled,
            userPreferencesRepository.masterLimiterThreshold
        ) { bal, limEn, limThr -> Triple(bal, limEn, limThr) },
        dspEngine.currentBandGains,
        userPreferencesRepository.selectedDeviceAddress,
        dspEngineStatusFlow
    ) { (balance, limiterEnabled, limiterThreshold), gains, savedAddress, (dspState, sessions) ->
        DspPrefsCombined(balance, limiterEnabled, limiterThreshold, gains, savedAddress, dspState, sessions)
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
        val spatial: Boolean,
        val navigateToDetail: String?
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
        eqPresetRepository.allPresets,
        _navigateToDetail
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
            allPresets = array[10] as List<EqPresetEntity>,
            navigateToDetail = array[11] as String?
        )
    }

    private data class AirPodsExtendedState(
        val leftStemAction: String = "Listening Modes",
        val rightStemAction: String = "Listening Modes",
        val listeningModeCycle: Set<AncMode> = setOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE),
        val oneBudAnc: Boolean = false,
        val microphoneSelection: String = "Automatic",
        val pressHoldSpeed: String = "Default",
        val pressHoldDuration: String = "Default",
        val toneVolume: Int = 80,
        val caseChargingSounds: Boolean = true,
        val connectAutomatically: Boolean = true,
        val earDetectionStatus: Pair<Boolean, Boolean> = false to false,
        val budPlacementStatus: Pair<AirPodPlacementState, AirPodPlacementState> =
            AirPodPlacementState.OUT_OF_EAR to AirPodPlacementState.OUT_OF_EAR,
        val announceCalls: Boolean = true,
        val callMicMuted: Boolean = false,
        val hardwareSerial: String? = null,
        val hardwareFirmware: String? = null,
        val hardwareModelNumber: String? = null,
        val accommodationTone: String = "Balanced",
        val linkStatus: String = "Disconnected",
        val conversationDucking: Boolean = false,
        val headTrackingStatus: String = "Idle",
        val lastHeadGesture: String? = null,
        val spatializerStatus: String = "Unavailable",
        val displayName: String? = null,
        val allowOffListeningMode: Boolean = true,
        val callControlFlipped: Boolean = false,
        val volumeSwipeDuration: String = "Default",
        val optimizedCharging: Boolean = false,
        val customEq: AirPodsCustomEqState = AirPodsCustomEqState(),
        val hardwareInfo: AirPodsHardwareInfo = AirPodsHardwareInfo(),
        val caDuckTargetPercent: Int = 44,
        val caRelativeVolume: Boolean = true,
        val caPauseMedia: Boolean = false,
        val headGestureTesting: Boolean = false,
        val stemSingleLeft: String = "Default",
        val stemSingleRight: String = "Default",
        val stemDoubleLeft: String = "Default",
        val stemDoubleRight: String = "Default",
        val stemTripleLeft: String = "Default",
        val stemTripleRight: String = "Default",
        val headOrientation: AirPodsHeadGestureEngine.HeadOrientationSample = AirPodsHeadGestureEngine.HeadOrientationSample(),
        val caseLidOpen: Boolean? = null,
        val caseLastSeenMs: Long? = null,
        val bleRssi: Int? = null,
        val lastLocationLabel: String? = null,
        val lastLocationCoords: Pair<Double, Double>? = null,
        val hasProximityKeys: Boolean = false
    )

    private data class BrandControlsCombined(
        val squeezeAction: String,
        val conversation: Boolean,
        val inEar: Boolean,
        val airPodsHeadTracking: Boolean,
        val voiceIsolation: Boolean,
        val loudSoundReduction: Boolean,
        val digitalCrownRotation: String,
        val headGestures: Boolean,
        val volumeSwipe: Boolean,
        val ambientSlider: Float,
        val personalizedVolume: Boolean,
        val sleepDetection: Boolean,
        val adaptiveAudioSlider: Float,
        val automaticHeadDetection: Boolean,
        val airPodsModelSpec: AppleModelSpec?,
        val airPodsCapabilities: Set<DeviceCapability>,
        val airPodsBatteryStatus: BatteryState?,
        val airPodsHardwareLinkActive: Boolean,
        val airPodsExtended: AirPodsExtendedState,
        val sonyLdac: Boolean,
        val sonyAnc: Float,
        val speakToChat: Boolean,
        val speakSensitivity: String,
        val speakToChatPauseTime: String,
        val adaptiveSound: Boolean,
        val adaptiveSoundMode: String,
        val wearingDetection: Boolean,
        val quickAttention: Boolean,
        val autoNCOptimizer: Boolean,
        val dseeEnabled: Boolean,
        val dseeMode: String,
        val spatialSoundMode: String,
        val sonyHeadTracking: Boolean,
        val eqPreset: String,
        val multipointEnabled: Boolean,
        val activeMultipointDevice: Int,
        val codecPriority: String,
        val buttonLeftAction: String,
        val buttonRightAction: String,
        val autoPowerOff: String,
        val voiceGuidance: Boolean,
        val voiceGuidanceLanguage: String,
        val ncAlert: Boolean,
        val windNoiseReduction: Boolean,
        val sonyCapabilities: SonyMdrCapabilities?,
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

    // Data classes for each group to ensure distinct types for combine
    private data class AirPodsGroup(
        val squeezeAction: String,
        val conversation: Boolean,
        val inEar: Boolean,
        val airPodsHeadTracking: Boolean,
        val voiceIsolation: Boolean,
        val loudSoundReduction: Boolean,
        val digitalCrownRotation: String,
        val headGestures: Boolean,
        val volumeSwipe: Boolean,
        val ambientSlider: Float,
        val personalizedVolume: Boolean,
        val sleepDetection: Boolean,
        val adaptiveAudioSlider: Float,
        val automaticHeadDetection: Boolean,
        val modelSpec: AppleModelSpec?,
        val capabilities: Set<DeviceCapability>,
        val batteryStatus: BatteryState?,
        val hardwareLinkActive: Boolean,
        val extended: AirPodsExtendedState
    )

    private data class SonyGroup1(
        val sonyLdac: Boolean,
        val sonyAnc: Float,
        val speakToChat: Boolean,
        val speakSensitivity: String,
        val speakToChatPauseTime: String,
        val adaptiveSound: Boolean,
        val adaptiveSoundMode: String,
        val wearingDetection: Boolean,
        val quickAttention: Boolean,
        val autoNCOptimizer: Boolean,
        val dseeEnabled: Boolean,
        val dseeMode: String,
        val spatialSoundMode: String,
        val sonyHeadTracking: Boolean,
        val eqPreset: String,
        val capabilities: SonyMdrCapabilities?
    )

    private data class SonyGroup2(
        val multipointEnabled: Boolean,
        val activeMultipointDevice: Int,
        val codecPriority: String,
        val buttonLeftAction: String,
        val buttonRightAction: String,
        val autoPowerOff: String,
        val voiceGuidance: Boolean,
        val voiceGuidanceLanguage: String,
        val ncAlert: Boolean,
        val windNoiseReduction: Boolean
    )

    private data class BoseJblGroup(
        val boseAnc: Float,
        val boseQuiet: Boolean,
        val boseMultiPoint: Boolean,
        val jblAmbient: Boolean,
        val jblTalk: Boolean
    )

    private data class JblBoatGroup(
        val jblGaming: Boolean,
        val jblRinger: Boolean,
        val genericTrim: Float,
        val boatBeast: Boolean,
        val boatEnx: Boolean
    )

    private data class IndianGroup(
        val noiseHyper: Boolean,
        val noiseEnc: Boolean,
        val noiseGaming: Boolean,
        val boultCombat: Boolean,
        val boultZen: Boolean,
        val indLatency: Boolean,
        val indEnc: Boolean
    )

    @Suppress("UNCHECKED_CAST")
    private val airPodsAppleProFlow = combine(
        combine(_airPodsDisplayName, _airPodsAllowOffListeningMode, _airPodsCallControlFlipped, _airPodsVolumeSwipeDuration, _airPodsOptimizedCharging) { dn, ao, cc, vsd, oc ->
            listOf<Any?>(dn, ao, cc, vsd, oc)
        },
        combine(_airPodsCustomEq, _airPodsHardwareInfo, _airPodsCaDuckTargetPercent, _airPodsCaRelativeVolume, _airPodsCaPauseMedia) { eq, hi, dt, rv, pm ->
            listOf<Any?>(eq, hi, dt, rv, pm)
        },
        combine(_airPodsHeadGestureTesting, _airPodsStemSingleLeft, _airPodsStemSingleRight, _airPodsStemDoubleLeft, _airPodsStemDoubleRight) { hgt, sl, sr, dl, dr ->
            listOf<Any?>(hgt, sl, sr, dl, dr)
        },
        combine(_airPodsStemTripleLeft, _airPodsStemTripleRight, _airPodsHeadOrientation, _airPodsCaseLidOpen, _airPodsCaseLastSeenMs) { tl, tr, ho, lid, seen ->
            listOf<Any?>(tl, tr, ho, lid, seen)
        },
        combine(
            _airPodsBleRssi,
            _airPodsLastLocationLabel,
            _airPodsLastLocationCoords,
            _airPodsHasProximityKeys,
            combine(_airPodsBudPlacementStatus, _airPodsAnnounceCalls, _airPodsCallMicMuted) { bp, ac, cm ->
                Triple(bp, ac, cm)
            }
        ) { rssi, locLbl, coords, hasKeys, callStateTriple ->
            listOf<Any?>(
                rssi,
                locLbl,
                coords,
                hasKeys,
                callStateTriple.first,
                callStateTriple.second,
                callStateTriple.third
            )
        }
    ) { p1: List<Any?>, p2: List<Any?>, p3: List<Any?>, p4: List<Any?>, p5: List<Any?> ->
        p1 + p2 + p3 + p4 + p5
    }

    @Suppress("UNCHECKED_CAST")
    private val airPodsExtendedFlow = combine(
        combine(_airPodsLeftStemAction, _airPodsRightStemAction, _airPodsListeningModeCycle, _airPodsOneBudAnc, _airPodsMicrophoneSelection) { l, r, cyc, ob, mic ->
            listOf(l, r, cyc, ob, mic)
        },
        combine(_airPodsPressHoldSpeed, _airPodsPressHoldDuration, _airPodsToneVolume, _airPodsCaseChargingSounds, _airPodsConnectAutomatically) { sp, du, tv, cc, ca ->
            listOf(sp, du, tv, cc, ca)
        },
        combine(_airPodsEarDetectionStatus, _airPodsHardwareSerial, _airPodsHardwareFirmware, _airPodsHardwareModelNumber, _airPodsAccommodationTone) { ed, ser, fw, mn, acc ->
            listOf<Any?>(ed, ser, fw, mn, acc)
        },
        combine(_airPodsLinkStatus, _airPodsConversationDucking, _airPodsHeadTrackingStatus, _airPodsLastHeadGesture, _airPodsSpatializerStatus) { ls, cd, ht, hg, sp ->
            listOf<Any?>(ls, cd, ht, hg, sp)
        },
        airPodsAppleProFlow
    ) { e1: List<Any>, e2: List<Any>, e3: List<Any?>, e4: List<Any?>, pro: List<Any?> ->
        AirPodsExtendedState(
            leftStemAction = e1[0] as String,
            rightStemAction = e1[1] as String,
            listeningModeCycle = e1[2] as Set<AncMode>,
            oneBudAnc = e1[3] as Boolean,
            microphoneSelection = e1[4] as String,
            pressHoldSpeed = e2[0] as String,
            pressHoldDuration = e2[1] as String,
            toneVolume = e2[2] as Int,
            caseChargingSounds = e2[3] as Boolean,
            connectAutomatically = e2[4] as Boolean,
            earDetectionStatus = e3[0] as Pair<Boolean, Boolean>,
            hardwareSerial = e3[1] as String?,
            hardwareFirmware = e3[2] as String?,
            hardwareModelNumber = e3[3] as String?,
            accommodationTone = e3[4] as String,
            linkStatus = e4[0] as String,
            conversationDucking = e4[1] as Boolean,
            headTrackingStatus = e4[2] as String,
            lastHeadGesture = e4[3] as String?,
            spatializerStatus = e4[4] as String,
            displayName = pro[0] as String?,
            allowOffListeningMode = pro[1] as Boolean,
            callControlFlipped = pro[2] as Boolean,
            volumeSwipeDuration = pro[3] as String,
            optimizedCharging = pro[4] as Boolean,
            customEq = pro[5] as AirPodsCustomEqState,
            hardwareInfo = pro[6] as AirPodsHardwareInfo,
            caDuckTargetPercent = pro[7] as Int,
            caRelativeVolume = pro[8] as Boolean,
            caPauseMedia = pro[9] as Boolean,
            headGestureTesting = pro[10] as Boolean,
            stemSingleLeft = pro[11] as String,
            stemSingleRight = pro[12] as String,
            stemDoubleLeft = pro[13] as String,
            stemDoubleRight = pro[14] as String,
            stemTripleLeft = pro[15] as String,
            stemTripleRight = pro[16] as String,
            headOrientation = pro[17] as AirPodsHeadGestureEngine.HeadOrientationSample,
            caseLidOpen = pro[18] as Boolean?,
            caseLastSeenMs = pro[19] as Long?,
            bleRssi = pro[20] as Int?,
            lastLocationLabel = pro[21] as String?,
            lastLocationCoords = pro[22] as Pair<Double, Double>?,
            hasProximityKeys = pro[23] as Boolean,
            budPlacementStatus = pro[24] as Pair<AirPodPlacementState, AirPodPlacementState>,
            announceCalls = pro[25] as Boolean,
            callMicMuted = pro[26] as Boolean
        )
    }

    @Suppress("UNCHECKED_CAST")
    private val airPodsGroupFlow = combine(
        combine(_airPodsStemSqueezeAction, _airPodsConversationAwareness, _airPodsInEarDetection, _airPodsHeadTracking, _airPodsVoiceIsolation) { s, c, i, t, v -> listOf(s, c, i, t, v) },
        combine(_airPodsLoudSoundReduction, _airPodsDigitalCrownRotation, _airPodsHeadGestures, _airPodsVolumeSwipe, _airPodsAmbientSlider) { l, cr, g, sw, a -> listOf(l, cr, g, sw, a) },
        combine(_airPodsPersonalizedVolume, _airPodsSleepDetection, _airPodsAdaptiveAudioSlider, _airPodsAutomaticHeadDetection) { p, sl, ad, au -> listOf(p, sl, ad, au) },
        combine(_airPodsBatteryStatus, _airPodsHardwareLinkActive, airPodsExtendedFlow) { bat, link, ext -> Triple(bat, link, ext) },
        combine(_airPodsModelSpec, _airPodsCapabilities) { spec, caps -> spec to caps }
    ) { g1: List<Any>, g2: List<Any>, g3: List<Any>, batLinkExt: Triple<BatteryState?, Boolean, AirPodsExtendedState>, specCaps: Pair<AppleModelSpec?, Set<DeviceCapability>> ->
        AirPodsGroup(
            squeezeAction = g1[0] as String,
            conversation = g1[1] as Boolean,
            inEar = g1[2] as Boolean,
            airPodsHeadTracking = g1[3] as Boolean,
            voiceIsolation = g1[4] as Boolean,
            loudSoundReduction = g2[0] as Boolean,
            digitalCrownRotation = g2[1] as String,
            headGestures = g2[2] as Boolean,
            volumeSwipe = g2[3] as Boolean,
            ambientSlider = g2[4] as Float,
            personalizedVolume = g3[0] as Boolean,
            sleepDetection = g3[1] as Boolean,
            adaptiveAudioSlider = g3[2] as Float,
            automaticHeadDetection = g3[3] as Boolean,
            modelSpec = specCaps.first,
            capabilities = specCaps.second,
            batteryStatus = batLinkExt.first,
            hardwareLinkActive = batLinkExt.second,
            extended = batLinkExt.third
        )
    }

    @Suppress("UNCHECKED_CAST")
    private val sonyGroup1Flow = combine(
        combine(_sonyLdacHighRes, _sonyAncLevel, _sonySpeakToChat, _sonySpeakToChatSensitivity, _sonySpeakToChatPauseTime) { ldac, anc, stc, stcSens, stcPause -> listOf(ldac, anc, stc, stcSens, stcPause) },
        combine(_sonyAdaptiveSoundControl, _sonyAdaptiveSoundControlMode, _sonyWearingDetection, _sonyQuickAttention, _sonyAutoNCOptimizer) { asc, ascMode, wearing, qa, autoNC -> listOf(asc, ascMode, wearing, qa, autoNC) },
        combine(_sonyDseeEnabled, _sonyDseeMode, _sonySpatialSoundMode, _sonyHeadTracking, _sonyEqPreset) { dsee, dseeMode, spatial, ht, eq -> listOf(dsee, dseeMode, spatial, ht, eq) },
        _sonyCapabilities
    ) { g1: List<Any>, g2: List<Any>, g3: List<Any>, capabilities: SonyMdrCapabilities? ->
        SonyGroup1(
            sonyLdac = g1[0] as Boolean,
            sonyAnc = g1[1] as Float,
            speakToChat = g1[2] as Boolean,
            speakSensitivity = g1[3] as String,
            speakToChatPauseTime = g1[4] as String,
            adaptiveSound = g2[0] as Boolean,
            adaptiveSoundMode = g2[1] as String,
            wearingDetection = g2[2] as Boolean,
            quickAttention = g2[3] as Boolean,
            autoNCOptimizer = g2[4] as Boolean,
            dseeEnabled = g3[0] as Boolean,
            dseeMode = g3[1] as String,
            spatialSoundMode = g3[2] as String,
            sonyHeadTracking = g3[3] as Boolean,
            eqPreset = g3[4] as String,
            capabilities = capabilities
        )
    }

    @Suppress("UNCHECKED_CAST")
    private val sonyGroup2Flow = combine(
        combine(_sonyMultipointEnabled, _sonyActiveMultipointDevice, _sonyCodecPriority, _sonyButtonLeftAction, _sonyButtonRightAction) { mp, amp, cp, bla, bra -> listOf(mp, amp, cp, bla, bra) },
        combine(_sonyAutoPowerOff, _sonyVoiceGuidance, _sonyVoiceGuidanceLanguage, _sonyNCAlert, _sonyWindNoiseReduction) { apo, vg, vgl, nca, wnr -> listOf(apo, vg, vgl, nca, wnr) }
    ) { g1: List<Any>, g2: List<Any> ->
        SonyGroup2(
            multipointEnabled = g1[0] as Boolean,
            activeMultipointDevice = g1[1] as Int,
            codecPriority = g1[2] as String,
            buttonLeftAction = g1[3] as String,
            buttonRightAction = g1[4] as String,
            autoPowerOff = g2[0] as String,
            voiceGuidance = g2[1] as Boolean,
            voiceGuidanceLanguage = g2[2] as String,
            ncAlert = g2[3] as Boolean,
            windNoiseReduction = g2[4] as Boolean
        )
    }

    @Suppress("UNCHECKED_CAST")
    private val boseJblGroupFlow = combine(_boseAncLevel, _boseQuietMode, _boseMultiPointEnabled, _jblAmbientAware, _jblTalkThru) { bAnc, bQuiet, bMulti, jAmb, jTalk ->
        BoseJblGroup(bAnc as Float, bQuiet as Boolean, bMulti as Boolean, jAmb as Boolean, jTalk as Boolean)
    }

    @Suppress("UNCHECKED_CAST")
    private val jblBoatGroupFlow = combine(_jblGamingMode, _jblFindMyRingerActive, _genericVolumeTrim, _boatBeastMode, _boatEnxMode) { jGam, jRing, gTrim, bBeast, bEnx ->
        JblBoatGroup(jGam as Boolean, jRing as Boolean, gTrim as Float, bBeast as Boolean, bEnx as Boolean)
    }

    @Suppress("UNCHECKED_CAST")
    private val indianGroupFlow = combine(
        combine(_noiseHyperSync, _noiseQuadMicEnc, _noiseGamingMode, _boultCombatMode, _boultZenEnc) { nh, ne, ng, bc, bz -> listOf(nh, ne, ng, bc, bz) },
        combine(_indianBrandLowLatency, _indianBrandEnc) { il, ie -> listOf(il, ie) }
    ) { g1: List<Any>, g2: List<Any> ->
        IndianGroup(
            noiseHyper = g1[0] as Boolean,
            noiseEnc = g1[1] as Boolean,
            noiseGaming = g1[2] as Boolean,
            boultCombat = g1[3] as Boolean,
            boultZen = g1[4] as Boolean,
            indLatency = g2[0] as Boolean,
            indEnc = g2[1] as Boolean
        )
    }

    // Intermediate combine for first 3 groups
    @Suppress("UNCHECKED_CAST")
    private val brandGroup1Flow = combine(airPodsGroupFlow, sonyGroup1Flow, sonyGroup2Flow) { g1, g2, g3 ->
        Triple(g1, g2, g3)
    }

    // Intermediate combine for last 3 groups
    @Suppress("UNCHECKED_CAST")
    private val brandGroup2Flow = combine(boseJblGroupFlow, jblBoatGroupFlow, indianGroupFlow) { g1, g2, g3 ->
        Triple(g1, g2, g3)
    }

    @Suppress("UNCHECKED_CAST")
    private val brandControlsFlow: StateFlow<BrandControlsCombined> = combine(
        brandGroup1Flow,
        brandGroup2Flow
    ) { group1: Triple<AirPodsGroup, SonyGroup1, SonyGroup2>, group2: Triple<BoseJblGroup, JblBoatGroup, IndianGroup> ->
        val g1 = group1.first
        val g2 = group1.second
        val g3 = group1.third
        val g4 = group2.first
        val g5 = group2.second
        val g6 = group2.third
        BrandControlsCombined(
            squeezeAction = g1.squeezeAction,
            conversation = g1.conversation,
            inEar = g1.inEar,
            airPodsHeadTracking = g1.airPodsHeadTracking,
            voiceIsolation = g1.voiceIsolation,
            loudSoundReduction = g1.loudSoundReduction,
            digitalCrownRotation = g1.digitalCrownRotation,
            headGestures = g1.headGestures,
            volumeSwipe = g1.volumeSwipe,
            ambientSlider = g1.ambientSlider,
            personalizedVolume = g1.personalizedVolume,
            sleepDetection = g1.sleepDetection,
            adaptiveAudioSlider = g1.adaptiveAudioSlider,
            automaticHeadDetection = g1.automaticHeadDetection,
            airPodsModelSpec = g1.modelSpec,
            airPodsCapabilities = g1.capabilities,
            airPodsBatteryStatus = g1.batteryStatus,
            airPodsHardwareLinkActive = g1.hardwareLinkActive,
            airPodsExtended = g1.extended,
            sonyLdac = g2.sonyLdac,
            sonyAnc = g2.sonyAnc,
            speakToChat = g2.speakToChat,
            speakSensitivity = g2.speakSensitivity,
            speakToChatPauseTime = g2.speakToChatPauseTime,
            adaptiveSound = g2.adaptiveSound,
            adaptiveSoundMode = g2.adaptiveSoundMode,
            wearingDetection = g2.wearingDetection,
            quickAttention = g2.quickAttention,
            autoNCOptimizer = g2.autoNCOptimizer,
            dseeEnabled = g2.dseeEnabled,
            dseeMode = g2.dseeMode,
            spatialSoundMode = g2.spatialSoundMode,
            sonyHeadTracking = g2.sonyHeadTracking,
            eqPreset = g2.eqPreset,
            multipointEnabled = g3.multipointEnabled,
            activeMultipointDevice = g3.activeMultipointDevice,
            codecPriority = g3.codecPriority,
            buttonLeftAction = g3.buttonLeftAction,
            buttonRightAction = g3.buttonRightAction,
            autoPowerOff = g3.autoPowerOff,
            voiceGuidance = g3.voiceGuidance,
            voiceGuidanceLanguage = g3.voiceGuidanceLanguage,
            ncAlert = g3.ncAlert,
            windNoiseReduction = g3.windNoiseReduction,
            sonyCapabilities = g2.capabilities,
            boseAnc = g4.boseAnc,
            boseQuiet = g4.boseQuiet,
            boseMultiPoint = g4.boseMultiPoint,
            jblAmbient = g4.jblAmbient,
            jblTalk = g4.jblTalk,
            jblGaming = g5.jblGaming,
            jblRinger = g5.jblRinger,
            genericTrim = g5.genericTrim,
            boatBeast = g5.boatBeast,
            boatEnx = g5.boatEnx,
            noiseHyper = g6.noiseHyper,
            noiseEnc = g6.noiseEnc,
            noiseGaming = g6.noiseGaming,
            boultCombat = g6.boultCombat,
            boultZen = g6.boultZen,
            indLatency = g6.indLatency,
            indEnc = g6.indEnc
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BrandControlsCombined(
        squeezeAction = "ANC Toggle",
        conversation = true,
        inEar = true,
        airPodsHeadTracking = true,
        voiceIsolation = true,
        loudSoundReduction = true,
        digitalCrownRotation = "Clockwise Up",
        headGestures = true,
        volumeSwipe = true,
        ambientSlider = 1.0f,
        personalizedVolume = true,
        sleepDetection = true,
        adaptiveAudioSlider = 50.0f,
        automaticHeadDetection = true,
        airPodsModelSpec = null,
        airPodsCapabilities = emptySet(),
        airPodsBatteryStatus = null,
        airPodsHardwareLinkActive = false,
        airPodsExtended = AirPodsExtendedState(),
        sonyLdac = true,
        sonyAnc = 15.0f,
        speakToChat = false,
        speakSensitivity = "Auto",
        speakToChatPauseTime = "10s",
        adaptiveSound = true,
        adaptiveSoundMode = "Adaptive",
        wearingDetection = true,
        quickAttention = false,
        autoNCOptimizer = true,
        dseeEnabled = true,
        dseeMode = "Auto",
        spatialSoundMode = "Off",
        sonyHeadTracking = false,
        eqPreset = "Clear Bass",
        multipointEnabled = true,
        activeMultipointDevice = 0,
        codecPriority = "Auto",
        buttonLeftAction = "NC/Ambient",
        buttonRightAction = "Voice Assistant",
        autoPowerOff = "30m",
        voiceGuidance = true,
        voiceGuidanceLanguage = "English",
        ncAlert = false,
        windNoiseReduction = true,
        sonyCapabilities = null,
        boseAnc = 8.0f,
        boseQuiet = true,
        boseMultiPoint = true,
        jblAmbient = false,
        jblTalk = false,
        jblGaming = false,
        jblRinger = false,
        genericTrim = 0.0f,
        boatBeast = false,
        boatEnx = true,
        noiseHyper = true,
        noiseEnc = true,
        noiseGaming = false,
        boultCombat = false,
        boultZen = true,
        indLatency = false,
        indEnc = true
    ))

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
            ?: scannerState.configuredDevices.firstOrNull()?.address
            ?: scannerState.activeRoutingDevice?.address
            ?: scannerState.scannedDevices.firstOrNull()?.address

        val activeDev = scannerState.activeRoutingDevice
            ?: scannerState.scannedDevices.find { it.connectionState == ConnectionState.CONNECTED }

        SonoKitUiState(
            activeConnectedDevice = activeDev,
            discoveredDevices = scannerState.scannedDevices,
            configuredDevices = scannerState.configuredDevices,
            configuredDeviceAddresses = scannerState.configuredDevices.map { it.address.uppercase() }.toSet(),
            selectedDeviceAddress = selectedAddr,
            selectedDeviceAddresses = selState.selectedAddresses,
            batteryState = activeDev?.batteryState ?: BatteryState(),
            rssi = activeDev?.rssi ?: scannerState.scannedDevices.find { it.address == selectedAddr }?.rssi,
            activeCodec = activeDev?.activeCodec ?: scannerState.scannedDevices.find { it.address == selectedAddr }?.activeCodec ?: CodecType.UNKNOWN,
            peqGains = dspState.bandGains,
            audioBalance = dspState.balance,
            masterLimiterEnabled = dspState.limiterEnabled,
            masterLimiterThreshold = dspState.limiterThreshold,
            dspIsSupported = dspState.dspState.isSupported,
            dspIsEnabled = dspState.dspState.isEnabled,
            dspAttachedSessionIds = dspState.attachedSessions,
            dspErrorMessage = dspState.dspState.errorMessage,
            dspSpatialAudioMode = dspState.dspState.spatialAudioMode,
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
            navigateToDetail = selState.navigateToDetail,

            // Brand controls mapping
            airPodsStemSqueezeAction = brandState.squeezeAction,
            airPodsConversationAwareness = brandState.conversation,
            airPodsInEarDetection = brandState.inEar,
            airPodsHeadTracking = brandState.airPodsHeadTracking,
            airPodsVoiceIsolation = brandState.voiceIsolation,
            airPodsLoudSoundReduction = brandState.loudSoundReduction,
            airPodsDigitalCrownRotation = brandState.digitalCrownRotation,
            airPodsHeadGestures = brandState.headGestures,
            airPodsVolumeSwipe = brandState.volumeSwipe,
            airPodsAmbientSlider = brandState.ambientSlider,
            airPodsPersonalizedVolume = brandState.personalizedVolume,
            airPodsSleepDetection = brandState.sleepDetection,
            airPodsAdaptiveAudioSlider = brandState.adaptiveAudioSlider,
            airPodsAutomaticHeadDetection = brandState.automaticHeadDetection,
            airPodsModelSpec = brandState.airPodsModelSpec,
            airPodsCapabilities = brandState.airPodsCapabilities,
            airPodsBatteryStatus = brandState.airPodsBatteryStatus,
            airPodsHardwareLinkActive = brandState.airPodsHardwareLinkActive,
            airPodsLinkStatus = brandState.airPodsExtended.linkStatus,
            airPodsConversationDucking = brandState.airPodsExtended.conversationDucking,
            airPodsHeadTrackingStatus = brandState.airPodsExtended.headTrackingStatus,
            airPodsLastHeadGesture = brandState.airPodsExtended.lastHeadGesture,
            airPodsSpatializerStatus = brandState.airPodsExtended.spatializerStatus,
            airPodsLeftStemAction = brandState.airPodsExtended.leftStemAction,
            airPodsRightStemAction = brandState.airPodsExtended.rightStemAction,
            airPodsListeningModeCycle = brandState.airPodsExtended.listeningModeCycle,
            airPodsOneBudAnc = brandState.airPodsExtended.oneBudAnc,
            airPodsMicrophoneSelection = brandState.airPodsExtended.microphoneSelection,
            airPodsPressHoldSpeed = brandState.airPodsExtended.pressHoldSpeed,
            airPodsPressHoldDuration = brandState.airPodsExtended.pressHoldDuration,
            airPodsToneVolume = brandState.airPodsExtended.toneVolume,
            airPodsCaseChargingSounds = brandState.airPodsExtended.caseChargingSounds,
            airPodsConnectAutomatically = brandState.airPodsExtended.connectAutomatically,
            airPodsEarDetectionStatus = brandState.airPodsExtended.earDetectionStatus,
            airPodsBudPlacementStatus = brandState.airPodsExtended.budPlacementStatus,
            airPodsAnnounceCalls = brandState.airPodsExtended.announceCalls,
            airPodsCallMicMuted = brandState.airPodsExtended.callMicMuted,
            airPodsHardwareSerial = brandState.airPodsExtended.hardwareSerial,
            airPodsHardwareFirmware = brandState.airPodsExtended.hardwareFirmware,
            airPodsHardwareModelNumber = brandState.airPodsExtended.hardwareModelNumber,
            airPodsAccommodationTone = brandState.airPodsExtended.accommodationTone,
            airPodsDisplayName = brandState.airPodsExtended.displayName,
            airPodsAllowOffListeningMode = brandState.airPodsExtended.allowOffListeningMode,
            airPodsCallControlFlipped = brandState.airPodsExtended.callControlFlipped,
            airPodsVolumeSwipeDuration = brandState.airPodsExtended.volumeSwipeDuration,
            airPodsOptimizedCharging = brandState.airPodsExtended.optimizedCharging,
            airPodsCustomEq = brandState.airPodsExtended.customEq,
            airPodsHardwareInfo = brandState.airPodsExtended.hardwareInfo,
            airPodsCaDuckTargetPercent = brandState.airPodsExtended.caDuckTargetPercent,
            airPodsCaRelativeVolume = brandState.airPodsExtended.caRelativeVolume,
            airPodsCaPauseMedia = brandState.airPodsExtended.caPauseMedia,
            airPodsHeadGestureTesting = brandState.airPodsExtended.headGestureTesting,
            airPodsStemSingleLeft = brandState.airPodsExtended.stemSingleLeft,
            airPodsStemSingleRight = brandState.airPodsExtended.stemSingleRight,
            airPodsStemDoubleLeft = brandState.airPodsExtended.stemDoubleLeft,
            airPodsStemDoubleRight = brandState.airPodsExtended.stemDoubleRight,
            airPodsStemTripleLeft = brandState.airPodsExtended.stemTripleLeft,
            airPodsStemTripleRight = brandState.airPodsExtended.stemTripleRight,
            airPodsHeadOrientation = brandState.airPodsExtended.headOrientation,
            airPodsCaseLidOpen = brandState.airPodsExtended.caseLidOpen,
            airPodsCaseLastSeenMs = brandState.airPodsExtended.caseLastSeenMs,
            airPodsBleRssi = brandState.airPodsExtended.bleRssi,
            airPodsLastLocationLabel = brandState.airPodsExtended.lastLocationLabel,
            airPodsLastLocationCoords = brandState.airPodsExtended.lastLocationCoords,
            airPodsHasProximityKeys = brandState.airPodsExtended.hasProximityKeys,
            sonyLdacHighRes = brandState.sonyLdac,
            sonyAncLevel = brandState.sonyAnc,
            sonySpeakToChat = brandState.speakToChat,
            sonySpeakToChatSensitivity = brandState.speakSensitivity,
            sonySpeakToChatPauseTime = brandState.speakToChatPauseTime,
            sonyAdaptiveSoundControl = brandState.adaptiveSound,
            sonyAdaptiveSoundControlMode = brandState.adaptiveSoundMode,
            sonyWearingDetection = brandState.wearingDetection,
            sonyQuickAttention = brandState.quickAttention,
            sonyAutoNCOptimizer = brandState.autoNCOptimizer,
            sonyDseeEnabled = brandState.dseeEnabled,
            sonyDseeMode = brandState.dseeMode,
            sonySpatialSoundMode = brandState.spatialSoundMode,
            sonyHeadTracking = brandState.sonyHeadTracking,
            sonyEqPreset = brandState.eqPreset,
            sonyMultipointEnabled = brandState.multipointEnabled,
            sonyActiveMultipointDevice = brandState.activeMultipointDevice,
            sonyCodecPriority = brandState.codecPriority,
            sonyButtonLeftAction = brandState.buttonLeftAction,
            sonyButtonRightAction = brandState.buttonRightAction,
            sonyAutoPowerOff = brandState.autoPowerOff,
            sonyVoiceGuidance = brandState.voiceGuidance,
            sonyVoiceGuidanceLanguage = brandState.voiceGuidanceLanguage,
            sonyNCAlert = brandState.ncAlert,
            sonyWindNoiseReduction = brandState.windNoiseReduction,
            sonyCapabilities = brandState.sonyCapabilities,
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

    init {
        isUiStateReady = true
    }

    fun startScan() {
        scanner.startScan()
    }

    fun onBluetoothPermissionsGranted() {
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
                    val driver = driverRegistry.createAndRegisterDriver(dev.name, dev.address, dev.deviceType)
                    driverRegistry.setActiveDriver(driver.deviceId)
                    if (driver is AppleAirPodsDriver) {
                        scanner.latestAppleBeacon.value?.let { beacon ->
                            driver.updateFromBeacon(beacon, scanner.latestAppleBeaconRssi.value)
                            beacon.lidOpen?.let { _airPodsCaseLidOpen.value = it }
                        }
                        scanner.lastAppleBeaconTimestampMs.value?.let { _airPodsCaseLastSeenMs.value = it }
                        scanner.latestAppleBeaconRssi.value?.let { _airPodsBleRssi.value = it }
                    }
                    val needsConnect = dev.connectionState == ConnectionState.CONNECTED &&
                        ((driver.connectionState.value != ConnectionState.CONNECTED &&
                            driver.connectionState.value != ConnectionState.CONNECTING) ||
                            (driver is AppleAirPodsDriver && !driver.isHardwareLinkActive.value))
                    if (needsConnect) {
                        driver.connect()
                    }
                }
            }
        }
    }

    fun onAppResumed() {
        scanner.refreshDevices()
        val activeDriver = driverRegistry.activeDriver.value
        if (activeDriver is AppleAirPodsDriver) {
            activeDriver.recheckHeadGesturePermissions()
            if (!activeDriver.isHardwareLinkActive.value) {
                viewModelScope.launch {
                    activeDriver.reconnectHardwareLink()
                }
            }
        }
    }

    fun reconnectAirPodsLink() {
        val activeDriver = driverRegistry.activeDriver.value
        if (activeDriver is AppleAirPodsDriver) {
            viewModelScope.launch {
                activeDriver.reconnectHardwareLink()
            }
        }
    }

    fun openDeviceFromCatalog(device: AudioDeviceMetadata) {
        if (scanner.scannedDevices.value.none { it.address == device.address }) {
            scanner.injectDevice(device)
        }
        _currentNavigationTab.value = 0
        if (device.connectionState != ConnectionState.CONNECTED) {
            connectDevice(device.address)
        } else {
            viewModelScope.launch {
                val driver = driverRegistry.createAndRegisterDriver(device.name, device.address, device.deviceType)
                driverRegistry.setActiveDriver(driver.deviceId)
                driver.connect()
                selectDevice(device.address)
                _navigateToDetail.value = device.address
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
        val allAddresses = uiState.value.configuredDevices.map { it.address }.toSet()
        _selectedDeviceAddresses.value = allAddresses
    }

    fun clearDeviceSelection() {
        _selectedDeviceAddresses.value = emptySet()
    }

    fun saveConfiguredDevice(device: AudioDeviceMetadata) {
        viewModelScope.launch {
            val snapshot = uiState.value
            val effectiveName = if (device.deviceType == DeviceType.AIRPODS4) {
                snapshot.airPodsDisplayName?.takeIf { it.isNotBlank() } ?: device.name
            } else {
                device.name
            }
            val effectiveBattery = if (device.deviceType == DeviceType.AIRPODS4) {
                snapshot.airPodsBatteryStatus ?: device.batteryState
            } else {
                device.batteryState
            }
            val entity = AudioDeviceEntity(
                address = device.address,
                name = effectiveName,
                deviceType = device.deviceType.name,
                isConnected = device.connectionState == ConnectionState.CONNECTED,
                batteryLeft = effectiveBattery.leftEarbud,
                batteryRight = effectiveBattery.rightEarbud,
                batteryCase = effectiveBattery.case ?: effectiveBattery.singleBattery,
                activeCodec = device.activeCodec.name,
                lastConnectedTimestamp = System.currentTimeMillis(),
                extraMetadata = snapshot.airPodsModelSpec?.name
            )
            val dbSettings = DeviceSettingsEntity(
                deviceAddress = device.address,
                ancMode = snapshot.ancMode.name,
                spatialAudioEnabled = snapshot.spatialAudioEnabled,
                customProfileName = snapshot.activeEqPreset?.name ?: "Default",
                activePresetId = snapshot.activeEqPreset?.id ?: 1L,
                limiterEnabled = snapshot.masterLimiterEnabled,
                limiterThresholdDb = snapshot.masterLimiterThreshold,
                balance = snapshot.audioBalance
            )
            val config = buildSavedDeviceConfig(device.address, effectiveName, device.deviceType.name, snapshot)
            if (sharedRuntime != null) {
                sharedRuntime.saveDeviceAndSettings(entity, config, dbSettings)
            } else {
                audioDeviceRepository.saveDevice(entity)
                audioDeviceRepository.saveSettings(dbSettings)
                configuredSettingsStore.saveConfig(config)
            }
            selectDevice(device.address)
        }
    }

    fun forgetConfiguredDevice(address: String) {
        viewModelScope.launch {
            if (sharedRuntime != null) {
                sharedRuntime.forgetDevice(address)
            } else {
                configuredSettingsStore.removeConfig(address)
                audioDeviceRepository.getDeviceByAddress(address)?.let { audioDeviceRepository.deleteDevice(it) }
            }
            val updatedSel = _selectedDeviceAddresses.value.filterNot { it.equals(address, ignoreCase = true) }.toSet()
            _selectedDeviceAddresses.value = updatedSel
            if (_customSelectedDeviceAddress.value.equals(address, ignoreCase = true)) {
                _customSelectedDeviceAddress.value = null
            }
            userPreferencesRepository.setSelectedDeviceAddress(null)
            val driver = driverRegistry.activeDriver.value
            if (driver?.deviceId.equals(address, ignoreCase = true) ||
                (driver as? AppleAirPodsDriver)?.macAddress.equals(address, ignoreCase = true)
            ) {
                driver?.disconnect()
            }
        }
    }

    private fun buildSavedDeviceConfig(
        address: String,
        displayName: String,
        deviceTypeName: String,
        snapshot: SonoKitUiState
    ): SavedDeviceConfig {
        return SavedDeviceConfig(
            address = address,
            displayName = displayName,
            deviceTypeName = deviceTypeName,
            ancMode = snapshot.ancMode,
            spatialAudioEnabled = snapshot.spatialAudioEnabled,
            audioBalance = snapshot.audioBalance,
            limiterEnabled = snapshot.masterLimiterEnabled,
            limiterThresholdDb = snapshot.masterLimiterThreshold,
            dspEnabled = snapshot.dspIsEnabled,
            accommodationTone = snapshot.airPodsAccommodationTone,
            peqGains = snapshot.peqGains,
            leftStemAction = snapshot.airPodsLeftStemAction,
            rightStemAction = snapshot.airPodsRightStemAction,
            stemSingleLeft = snapshot.airPodsStemSingleLeft,
            stemSingleRight = snapshot.airPodsStemSingleRight,
            stemDoubleLeft = snapshot.airPodsStemDoubleLeft,
            stemDoubleRight = snapshot.airPodsStemDoubleRight,
            stemTripleLeft = snapshot.airPodsStemTripleLeft,
            stemTripleRight = snapshot.airPodsStemTripleRight,
            listeningModeCycle = snapshot.airPodsListeningModeCycle,
            allowOffListeningMode = snapshot.airPodsAllowOffListeningMode,
            oneBudAnc = snapshot.airPodsOneBudAnc,
            inEarDetection = snapshot.airPodsInEarDetection,
            automaticHeadDetection = snapshot.airPodsAutomaticHeadDetection,
            conversationAwareness = snapshot.airPodsConversationAwareness,
            caDuckTargetPercent = snapshot.airPodsCaDuckTargetPercent,
            caRelativeVolume = snapshot.airPodsCaRelativeVolume,
            caPauseMedia = snapshot.airPodsCaPauseMedia,
            personalizedVolume = snapshot.airPodsPersonalizedVolume,
            voiceIsolation = snapshot.airPodsVoiceIsolation,
            headTracking = snapshot.airPodsHeadTracking,
            headGestures = snapshot.airPodsHeadGestures,
            announceCalls = snapshot.airPodsAnnounceCalls,
            microphoneSelection = snapshot.airPodsMicrophoneSelection,
            pressHoldSpeed = snapshot.airPodsPressHoldSpeed,
            pressHoldDuration = snapshot.airPodsPressHoldDuration,
            toneVolume = snapshot.airPodsToneVolume,
            caseChargingSounds = snapshot.airPodsCaseChargingSounds,
            optimizedCharging = snapshot.airPodsOptimizedCharging,
            sleepDetection = snapshot.airPodsSleepDetection,
            volumeSwipe = snapshot.airPodsVolumeSwipe,
            volumeSwipeDuration = snapshot.airPodsVolumeSwipeDuration,
            digitalCrownRotation = snapshot.airPodsDigitalCrownRotation,
            callControlFlipped = snapshot.airPodsCallControlFlipped,
            connectAutomatically = snapshot.airPodsConnectAutomatically,
            customEqEnabled = snapshot.airPodsCustomEq.enabled,
            customEqLow = snapshot.airPodsCustomEq.low,
            customEqMid = snapshot.airPodsCustomEq.mid,
            customEqHigh = snapshot.airPodsCustomEq.high,
            adaptiveAudioSlider = snapshot.airPodsAdaptiveAudioSlider
        )
    }

    private fun persistActiveDeviceConfigIfConfigured() {
        if (!isUiStateReady) return
        val snapshot = uiState.value
        val dev = snapshot.selectedDeviceMetadata ?: return
        if (!configuredSettingsStore.isConfigured(dev.address)) return
        viewModelScope.launch {
            val effectiveName = if (dev.deviceType == DeviceType.AIRPODS4) {
                snapshot.airPodsDisplayName?.takeIf { it.isNotBlank() } ?: dev.name
            } else {
                dev.name
            }
            val cfg = buildSavedDeviceConfig(dev.address, effectiveName, dev.deviceType.name, snapshot)
            configuredSettingsStore.saveConfig(cfg)
            audioDeviceRepository.saveSettings(
                DeviceSettingsEntity(
                    deviceAddress = dev.address,
                    ancMode = snapshot.ancMode.name,
                    spatialAudioEnabled = snapshot.spatialAudioEnabled,
                    customProfileName = snapshot.activeEqPreset?.name ?: "Default",
                    activePresetId = snapshot.activeEqPreset?.id ?: 1L,
                    limiterEnabled = snapshot.masterLimiterEnabled,
                    limiterThresholdDb = snapshot.masterLimiterThreshold,
                    balance = snapshot.audioBalance
                )
            )
        }
    }

    fun connectDevice(address: String, onConnected: (() -> Unit)? = null) {
        viewModelScope.launch {
            val dev = scanner.scannedDevices.value.find { it.address == address }
            val name = dev?.name ?: "Audio Device"
            val type = dev?.deviceType

            val isRealDisconnectedBt = scanner.hasRealBluetoothContext() &&
                BluetoothAdapter.checkBluetoothAddress(address) &&
                !scanner.isDeviceConnectedAtOsLevel(address)

            if (isRealDisconnectedBt) {
                scanner.connectBluetoothProfile(address)
                selectDevice(address)
                _currentNavigationTab.value = 0
                _navigateToDetail.value = address
                onConnected?.invoke()
                return@launch
            }

            val driver = driverRegistry.createAndRegisterDriver(name, address, type)
            driverRegistry.setActiveDriver(driver.deviceId)
            driver.connect()

            scanner.updateDeviceConnectionState(address, ConnectionState.CONNECTED)
            audioDeviceRepository.updateConnectionStatus(address, true)
            selectDevice(address)
            _currentNavigationTab.value = 0
            _navigateToDetail.value = address
            onConnected?.invoke()
        }
    }

    fun clearNavigateToDetail() {
        _navigateToDetail.value = null
    }

    fun disconnectDevice(address: String) {
        viewModelScope.launch {
            val driver = driverRegistry.activeDriver.value
            if (driver?.deviceId == address ||
                (driver as? AppleAirPodsDriver)?.macAddress == address ||
                (driver as? com.android.sonokit.driver.AirPods4Driver)?.macAddress == address
            ) {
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
        persistActiveDeviceConfigIfConfigured()
    }

    fun set31BandGains(gainsDb: List<Float>) {
        dspEngine.set31BandGains(gainsDb)
        persistActiveDeviceConfigIfConfigured()
    }

    fun applyEqPreset(preset: EqPresetEntity) {
        _activeEqPreset.value = preset
        dspEngine.set31BandGains(preset.bands)
        persistActiveDeviceConfigIfConfigured()
    }

    fun setAudioBalance(balance: Float) {
        if (kotlin.math.abs(balance) > 0.01f && !dspEngine.dspState.value.isEnabled) {
            setDspEnabled(true)
        }
        audioSessionMonitor.refreshActiveSessions()
        dspEngine.setAudioBalance(balance)
        persistActiveDeviceConfigIfConfigured()
        viewModelScope.launch {
            userPreferencesRepository.setAudioBalance(balance)
        }
    }

    fun resetBalance() {
        setAudioBalance(0.0f)
    }

    fun setMasterLimiterEnabled(enabled: Boolean) {
        dspEngine.setLimiterEnabled(enabled)
        persistActiveDeviceConfigIfConfigured()
        viewModelScope.launch {
            userPreferencesRepository.setMasterLimiterEnabled(enabled)
        }
    }

    fun setMasterLimiterThreshold(thresholdDb: Float) {
        dspEngine.setLimiterThreshold(thresholdDb)
        persistActiveDeviceConfigIfConfigured()
        viewModelScope.launch {
            userPreferencesRepository.setMasterLimiterThreshold(thresholdDb)
        }
    }

    fun setDspEnabled(enabled: Boolean) {
        dspEngine.setDspEnabled(enabled)
        persistActiveDeviceConfigIfConfigured()
        viewModelScope.launch {
            userPreferencesRepository.setDspEnabled(enabled)
        }
    }

    fun setAncMode(ancMode: AncMode) {
        val driver = driverRegistry.activeDriver.value
        _ancMode.value = ancMode
        viewModelScope.launch {
            val ok = driver?.setAncMode(ancMode) ?: true
            if (!ok && driver is AppleAirPodsDriver) {
                _ancMode.value = driver.currentAncMode.value
            } else {
                persistActiveDeviceConfigIfConfigured()
            }
        }
    }

    fun setSpatialAudioEnabled(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value
        _spatialAudioEnabled.value = enabled
        val nextMode = when {
            !enabled -> SpatialAudioMode.OFF
            driver is AppleAirPodsDriver && _airPodsHeadTracking.value && driver.currentModelSpec.value.supportsHeadTracking ->
                SpatialAudioMode.HEAD_TRACKED
            else -> SpatialAudioMode.FIXED
        }
        dspEngine.setSpatialAudioMode(nextMode)
        viewModelScope.launch {
            val ok = driver?.setSpatialAudio(enabled) ?: true
            if (!ok && driver is AppleAirPodsDriver) {
                _spatialAudioEnabled.value = driver.spatialAudioEnabled.value
            } else {
                persistActiveDeviceConfigIfConfigured()
            }
        }
    }

    fun selectAirPodsSpatialAudioMode(mode: SpatialAudioMode) {
        val driver = driverRegistry.activeDriver.value
        when (mode) {
            SpatialAudioMode.OFF -> {
                _spatialAudioEnabled.value = false
                dspEngine.setSpatialAudioMode(SpatialAudioMode.OFF)
                viewModelScope.launch {
                    driver?.setSpatialAudio(false)
                    persistActiveDeviceConfigIfConfigured()
                }
            }
            SpatialAudioMode.FIXED -> {
                _spatialAudioEnabled.value = true
                _airPodsHeadTracking.value = false
                dspEngine.setSpatialAudioMode(SpatialAudioMode.FIXED)
                viewModelScope.launch {
                    driver?.setSpatialAudio(true)
                    (driver as? AppleAirPodsDriver)?.setHeadTracking(false)
                    persistActiveDeviceConfigIfConfigured()
                }
            }
            SpatialAudioMode.HEAD_TRACKED -> {
                _spatialAudioEnabled.value = true
                _airPodsHeadTracking.value = true
                dspEngine.setSpatialAudioMode(SpatialAudioMode.HEAD_TRACKED)
                viewModelScope.launch {
                    (driver as? AppleAirPodsDriver)?.setHeadTracking(true)
                    driver?.setSpatialAudio(true)
                    (driver as? AppleAirPodsDriver)?.recenterHeadOrientation()
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }

    fun recenterAirPodsSpatialAudio() {
        (driverRegistry.activeDriver.value as? AppleAirPodsDriver)?.recenterHeadOrientation()
        dspEngine.updateHeadOrientation(0f, 0f)
    }

    // Brand Control Setters
    fun setAirPodsStemSqueezeAction(action: String) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsStemSqueezeAction.value = action
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setStemSqueezeAction(action)) {
                    _airPodsStemSqueezeAction.value = driver.stemSqueezeAction.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsConversationAwareness(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsConversationAwareness.value = enabled
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setConversationAwareness(enabled)) {
                    _airPodsConversationAwareness.value = driver.conversationAwareness.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsInEarDetection(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsInEarDetection.value = enabled
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setInEarDetection(enabled)) {
                    _airPodsInEarDetection.value = driver.inEarDetection.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsHeadTracking(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsHeadTracking.value = enabled
        if (_spatialAudioEnabled.value) {
            dspEngine.setSpatialAudioMode(
                if (enabled) SpatialAudioMode.HEAD_TRACKED else SpatialAudioMode.FIXED
            )
        }
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setHeadTracking(enabled)) {
                    _airPodsHeadTracking.value = driver.headTrackingEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsVoiceIsolation(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsVoiceIsolation.value = enabled
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setVoiceIsolation(enabled)) {
                    _airPodsVoiceIsolation.value = driver.voiceIsolationEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsLoudSoundReduction(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsLoudSoundReduction.value = enabled
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setLoudSoundReduction(enabled)) {
                    _airPodsLoudSoundReduction.value = driver.loudSoundReductionEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsDigitalCrownRotation(rotation: String) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsDigitalCrownRotation.value = rotation
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setDigitalCrownRotation(rotation == "Clockwise Up")) {
                    _airPodsDigitalCrownRotation.value = driver.digitalCrownRotation.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsHeadGestures(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsHeadGestures.value = enabled
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setHeadGestures(enabled)) {
                    _airPodsHeadGestures.value = driver.headGesturesEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsVolumeSwipe(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsVolumeSwipe.value = enabled
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setVolumeSwipe(enabled)) {
                    _airPodsVolumeSwipe.value = driver.volumeSwipeEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsAmbientSlider(level: Float) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsAmbientSlider.value = level
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setAmbientSlider(level)) {
                    _airPodsAmbientSlider.value = driver.ambientSliderLevel.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsPersonalizedVolume(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsPersonalizedVolume.value = enabled
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setPersonalizedVolume(enabled)) {
                    _airPodsPersonalizedVolume.value = driver.personalizedVolumeEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsSleepDetection(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsSleepDetection.value = enabled
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setSleepDetection(enabled)) {
                    _airPodsSleepDetection.value = driver.sleepDetectionEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsAdaptiveAudioSlider(level: Float) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsAdaptiveAudioSlider.value = level
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setAdaptiveAudioSlider(level)) {
                    _airPodsAdaptiveAudioSlider.value = driver.adaptiveAudioSlider.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsAutomaticHeadDetection(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsAutomaticHeadDetection.value = enabled
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setAutomaticHeadDetection(enabled)) {
                    _airPodsAutomaticHeadDetection.value = driver.automaticHeadDetectionEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        } else {
            persistActiveDeviceConfigIfConfigured()
        }
    }
    fun setAirPodsStemPressHoldActions(leftAction: String, rightAction: String) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsLeftStemAction.value = leftAction
        _airPodsRightStemAction.value = rightAction
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setStemPressHoldActions(leftAction, rightAction)) {
                    _airPodsLeftStemAction.value = driver.leftStemPressHoldAction.value
                    _airPodsRightStemAction.value = driver.rightStemPressHoldAction.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsListeningModeCycle(modes: Set<AncMode>) {
        if (modes.isEmpty()) return
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsListeningModeCycle.value = modes
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setListeningModeCycle(modes)) {
                    _airPodsListeningModeCycle.value = driver.listeningModeCycleSet.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsOneBudAnc(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsOneBudAnc.value = enabled
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setOneBudAnc(enabled)) {
                    _airPodsOneBudAnc.value = driver.oneBudAncEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsMicrophoneSelection(selection: String) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsMicrophoneSelection.value = selection
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setMicrophoneSelection(selection)) {
                    _airPodsMicrophoneSelection.value = driver.microphoneSelection.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsPressHoldSpeed(speed: String) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsPressHoldSpeed.value = speed
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setPressHoldSpeed(speed)) {
                    _airPodsPressHoldSpeed.value = driver.pressHoldSpeed.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsPressHoldDuration(duration: String) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsPressHoldDuration.value = duration
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setPressHoldDuration(duration)) {
                    _airPodsPressHoldDuration.value = driver.pressHoldDuration.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsToneVolume(volume: Int) {
        val clamped = volume.coerceIn(15, 100)
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsToneVolume.value = clamped
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setToneVolume(clamped)) {
                    _airPodsToneVolume.value = driver.toneVolume.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsCaseChargingSounds(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsCaseChargingSounds.value = enabled
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setCaseChargingSounds(enabled)) {
                    _airPodsCaseChargingSounds.value = driver.caseChargingSoundsEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsConnectAutomatically(auto: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsConnectAutomatically.value = auto
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setConnectAutomatically(auto)) {
                    _airPodsConnectAutomatically.value = driver.connectAutomatically.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun triggerAirPodsVoiceAssistant() {
        (driverRegistry.activeDriver.value as? AppleAirPodsDriver)?.triggerVoiceAssistant()
    }
    fun setAirPodsAllowOffListeningMode(allowOff: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsAllowOffListeningMode.value = allowOff
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setAllowOffListeningMode(allowOff)) {
                    _airPodsAllowOffListeningMode.value = driver.allowOffListeningMode.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsCallControlFlipped(flipped: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsCallControlFlipped.value = flipped
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setCallControlFlipped(flipped)) {
                    _airPodsCallControlFlipped.value = driver.callControlFlipped.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsAnnounceCalls(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsAnnounceCalls.value = enabled
        persistActiveDeviceConfigIfConfigured()
        driver?.setAnnounceCalls(enabled)
    }
    fun toggleAirPodsCallMicMute() {
        (driverRegistry.activeDriver.value as? AppleAirPodsDriver)?.toggleCallMicrophoneMute()
    }
    fun setAirPodsVolumeSwipeDuration(duration: String) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsVolumeSwipeDuration.value = duration
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setVolumeSwipeDuration(duration)) {
                    _airPodsVolumeSwipeDuration.value = driver.volumeSwipeDuration.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsOptimizedCharging(enabled: Boolean) {
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsOptimizedCharging.value = enabled
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setOptimizedCharging(enabled)) {
                    _airPodsOptimizedCharging.value = driver.optimizedChargingEnabled.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsCustomEq(enabled: Boolean, low: Int, mid: Int, high: Int) {
        val clampedLow = low.coerceIn(0, 100)
        val clampedMid = mid.coerceIn(0, 100)
        val clampedHigh = high.coerceIn(0, 100)
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsCustomEq.value = AirPodsCustomEqState(enabled, clampedLow, clampedMid, clampedHigh)
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.setCustomEq(enabled, clampedLow, clampedMid, clampedHigh)) {
                    _airPodsCustomEq.value = driver.customEq.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun renameAirPodsDevice(newName: String) {
        val trimmed = newName.trim().take(32)
        if (trimmed.isEmpty()) return
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        _airPodsDisplayName.value = trimmed
        _airPodsHardwareInfo.value = _airPodsHardwareInfo.value.copy(name = trimmed)
        val addr = driver?.macAddress ?: uiState.value.selectedDeviceAddress
        if (addr != null) {
            scanner.updateDeviceName(addr, trimmed)
        }
        persistActiveDeviceConfigIfConfigured()
        if (driver != null) {
            viewModelScope.launch {
                if (!driver.renameDevice(trimmed)) {
                    _airPodsDisplayName.value = driver.deviceDisplayName.value
                } else {
                    persistActiveDeviceConfigIfConfigured()
                }
            }
        }
    }
    fun setAirPodsConversationAwarenessDuckConfig(targetPercent: Int, relative: Boolean, pauseMedia: Boolean) {
        val clamped = targetPercent.coerceIn(10, 85)
        _airPodsCaDuckTargetPercent.value = clamped
        _airPodsCaRelativeVolume.value = relative
        _airPodsCaPauseMedia.value = pauseMedia
        (driverRegistry.activeDriver.value as? AppleAirPodsDriver)
            ?.setConversationAwarenessDuckConfig(clamped, relative, pauseMedia)
        persistActiveDeviceConfigIfConfigured()
    }
    fun setAirPodsStemCustomActions(
        singleLeft: String = _airPodsStemSingleLeft.value,
        singleRight: String = _airPodsStemSingleRight.value,
        doubleLeft: String = _airPodsStemDoubleLeft.value,
        doubleRight: String = _airPodsStemDoubleRight.value,
        tripleLeft: String = _airPodsStemTripleLeft.value,
        tripleRight: String = _airPodsStemTripleRight.value
    ) {
        _airPodsStemSingleLeft.value = singleLeft
        _airPodsStemSingleRight.value = singleRight
        _airPodsStemDoubleLeft.value = doubleLeft
        _airPodsStemDoubleRight.value = doubleRight
        _airPodsStemTripleLeft.value = tripleLeft
        _airPodsStemTripleRight.value = tripleRight
        persistActiveDeviceConfigIfConfigured()
        val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
        if (driver != null) {
            viewModelScope.launch {
                driver.setStemCustomActions(
                    singleLeft = singleLeft,
                    singleRight = singleRight,
                    doubleLeft = doubleLeft,
                    doubleRight = doubleRight,
                    tripleLeft = tripleLeft,
                    tripleRight = tripleRight
                )
            }
        }
    }
    fun startAirPodsHeadGestureTest(onResult: (Boolean) -> Unit = {}) {
        _airPodsHeadGestureTesting.value = true
        (driverRegistry.activeDriver.value as? AppleAirPodsDriver)?.startHeadGestureTest(onResult)
    }
    fun stopAirPodsHeadGestureTest() {
        _airPodsHeadGestureTesting.value = false
        (driverRegistry.activeDriver.value as? AppleAirPodsDriver)?.stopHeadGestureTest()
    }
    fun disconnectActiveAirPods() {
        viewModelScope.launch {
            val driver = driverRegistry.activeDriver.value as? AppleAirPodsDriver
            val addr = driver?.macAddress ?: uiState.value.selectedDeviceAddress
            driver?.disconnectBluetoothAudio()
            if (addr != null) {
                scanner.updateDeviceConnectionState(addr, ConnectionState.DISCONNECTED)
                audioDeviceRepository.updateConnectionStatus(addr, false)
            }
        }
    }
    fun setAirPodsAccommodationTone(tone: String) {
        _airPodsAccommodationTone.value = tone
        if (tone != "Balanced" && !dspEngine.dspState.value.isEnabled) {
            setDspEnabled(true)
        }
        // Apply Headphone Accommodations tone shaping across the 31-band OS DSP pipeline
        val curve = when (tone) {
            "Vocal Clarity" -> List(31) { idx ->
                when (idx) {
                    in 0..6 -> -1.5f
                    in 13..22 -> 3.0f
                    in 23..26 -> 1.5f
                    else -> 0.0f
                }
            }
            "Brightness" -> List(31) { idx ->
                when (idx) {
                    in 0..8 -> -1.0f
                    in 20..30 -> 3.5f
                    else -> 0.5f
                }
            }
            "Warm" -> List(31) { idx ->
                when (idx) {
                    in 0..9 -> 2.5f
                    in 22..30 -> -1.5f
                    else -> 0.0f
                }
            }
            else -> List(31) { 0.0f } // Balanced
        }
        dspEngine.set31BandGains(curve)
        persistActiveDeviceConfigIfConfigured()
    }
    fun openSystemAccessibilitySettings() {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        } catch (_: Throwable) {
        }
    }
    fun openSoundSettings() {
        try {
            val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        } catch (_: Throwable) {
        }
    }
    fun recheckAirPodsHeadGesturePermissions() {
        (driverRegistry.activeDriver.value as? AppleAirPodsDriver)?.recheckHeadGesturePermissions()
    }
    fun playAirPodsFindMySound() {
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? AppleAirPodsDriver)?.playFindMyPing()
        }
    }
    fun openAirPodsFindMyMap() {
        val coords = _airPodsLastLocationCoords.value ?: return
        val label = Uri.encode(_airPodsDisplayName.value ?: "AirPods")
        try {
            val uri = Uri.parse("geo:${coords.first},${coords.second}?q=${coords.first},${coords.second}($label)")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        } catch (_: Throwable) {
        }
    }
    private fun restoreSavedAirPodsLocationSnapshot() {
        try {
            val prefs = getApplication<Application>().getSharedPreferences("sonokit_apple_location", Context.MODE_PRIVATE)
            val lat = prefs.getString("lat", null)?.toDoubleOrNull()
            val lon = prefs.getString("lon", null)?.toDoubleOrNull()
            val timeMs = prefs.getLong("timeMs", 0L)
            val savedLabel = prefs.getString("label", null)
            if (lat != null && lon != null) {
                _airPodsLastLocationCoords.value = lat to lon
                _airPodsLastLocationLabel.value = savedLabel ?: formatLocationLabel(lat, lon, timeMs)
            }
        } catch (_: Throwable) {
        }
    }
    fun refreshAirPodsLocationSnapshot() {
        val app = getApplication<Application>()
        val hasFine = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return

        try {
            val lm = app.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var best: Location? = null
            for (provider in providers) {
                val loc = try {
                    @Suppress("MissingPermission")
                    lm.getLastKnownLocation(provider)
                } catch (_: SecurityException) {
                    null
                } catch (_: Throwable) {
                    null
                }
                if (loc != null && (best == null || loc.time > best.time)) {
                    best = loc
                }
            }
            best?.let { loc ->
                val now = loc.time.takeIf { it > 0L } ?: System.currentTimeMillis()
                val label = formatLocationLabel(loc.latitude, loc.longitude, now)
                _airPodsLastLocationCoords.value = loc.latitude to loc.longitude
                _airPodsLastLocationLabel.value = label
                app.getSharedPreferences("sonokit_apple_location", Context.MODE_PRIVATE)
                    .edit()
                    .putString("lat", loc.latitude.toString())
                    .putString("lon", loc.longitude.toString())
                    .putLong("timeMs", now)
                    .putString("label", label)
                    .apply()
            }
        } catch (_: Throwable) {
        }
    }
    private fun formatLocationLabel(lat: Double, lon: Double, timeMs: Long): String {
        val coordsStr = String.format(Locale.US, "%.4f, %.4f", lat, lon)
        val timeStr = if (timeMs > 0L) {
            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(timeMs))
        } else {
            "Just now"
        }
        return "$coordsStr · $timeStr"
    }
    fun setSonyLdacHighRes(enabled: Boolean) { _sonyLdacHighRes.value = enabled }
    fun setSonyAncLevel(level: Float) { _sonyAncLevel.value = level }
    fun setSonySpeakToChat(enabled: Boolean) {
        _sonySpeakToChat.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setSpeakToChat(enabled)
        }
    }
    fun setSonySpeakToChatSensitivity(sensitivity: String) { _sonySpeakToChatSensitivity.value = sensitivity }
    fun setSonySpeakToChatPauseTime(pauseTime: String) { _sonySpeakToChatPauseTime.value = pauseTime }
    fun setSonyAdaptiveSoundControl(enabled: Boolean) {
        _sonyAdaptiveSoundControl.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setAdaptiveSoundControl(enabled)
        }
    }
    fun setSonyAdaptiveSoundControlMode(mode: String) { _sonyAdaptiveSoundControlMode.value = mode }
    fun setSonyWearingDetection(enabled: Boolean) {
        _sonyWearingDetection.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setWearingDetection(enabled)
        }
    }
    fun setSonyQuickAttention(enabled: Boolean) {
        _sonyQuickAttention.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setQuickAttention(enabled)
        }
    }
    fun setSonyAutoNCOptimizer(enabled: Boolean) {
        _sonyAutoNCOptimizer.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setAutoNCOptimizer(enabled)
        }
    }
    fun setSonyDseeEnabled(enabled: Boolean) {
        _sonyDseeEnabled.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setDSEE(enabled)
        }
    }
    fun setSonyDseeMode(mode: String) { _sonyDseeMode.value = mode }
    fun setSonySpatialSoundMode(mode: String) {
        _sonySpatialSoundMode.value = mode
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setSpatialSoundMode(mode)
        }
    }
    fun setSonyHeadTracking(enabled: Boolean) {
        _sonyHeadTracking.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setHeadTracking(enabled)
        }
    }
    fun setSonyEqPreset(preset: String) {
        _sonyEqPreset.value = preset
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setEQPreset(preset)
        }
    }
    fun setSonyMultipointEnabled(enabled: Boolean) {
        _sonyMultipointEnabled.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setMultipoint(enabled)
        }
    }
    fun setSonyActiveMultipointDevice(deviceIndex: Int) {
        _sonyActiveMultipointDevice.value = deviceIndex
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.switchMultipointDevice(deviceIndex)
        }
    }
    fun setSonyCodecPriority(codec: String) {
        _sonyCodecPriority.value = codec
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setCodecPriority(codec)
        }
    }
    fun setSonyButtonMapping(leftAction: String, rightAction: String) {
        _sonyButtonLeftAction.value = leftAction
        _sonyButtonRightAction.value = rightAction
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setButtonMapping(leftAction, rightAction)
        }
    }
    fun setSonyAutoPowerOff(time: String) {
        _sonyAutoPowerOff.value = time
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setAutoPowerOff(time)
        }
    }
    fun setSonyVoiceGuidance(enabled: Boolean, language: String = "English") {
        _sonyVoiceGuidance.value = enabled
        _sonyVoiceGuidanceLanguage.value = language
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setVoiceGuidance(enabled, language)
        }
    }
    fun setSonyNCAlert(enabled: Boolean) {
        _sonyNCAlert.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setNCAlert(enabled)
        }
    }
    fun setSonyWindNoiseReduction(enabled: Boolean) {
        _sonyWindNoiseReduction.value = enabled
        viewModelScope.launch {
            (driverRegistry.activeDriver.value as? SonyMdrDriver)?.setWindNoiseReduction(enabled)
        }
    }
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
        if (sharedRuntime == null) {
            audioSessionMonitor.stopMonitoring()
            scanner.stopScan()
            dspEngine.release()
        }
    }
}
