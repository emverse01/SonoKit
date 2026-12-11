package com.android.sonokit.runtime

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.util.Log
import com.android.sonokit.data.db.AppDatabase
import com.android.sonokit.data.db.AudioDeviceEntity
import com.android.sonokit.data.db.DeviceSettingsEntity
import com.android.sonokit.data.preferences.ConfiguredDeviceSettingsStore
import com.android.sonokit.data.preferences.SavedDeviceConfig
import com.android.sonokit.data.preferences.UserPreferencesManager
import com.android.sonokit.data.repository.AudioDeviceRepository
import com.android.sonokit.data.repository.EqPresetRepository
import com.android.sonokit.data.repository.UserPreferencesRepository
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.AppleAirPodsDriver
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.driver.DriverRegistry
import com.android.sonokit.driver.WiredAudioDriver
import com.android.sonokit.dsp.AudioDspEngine
import com.android.sonokit.dsp.SpatialAudioMode
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.scanner.AudioDeviceScanner
import com.android.sonokit.service.SilentAudioCompanionService
import com.android.sonokit.service.SonoKitConnectionService
import com.android.sonokit.session.AudioSessionMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.lang.ref.WeakReference

@OptIn(ExperimentalCoroutinesApi::class)
class SonoKitRuntime private constructor(val application: Application) {

    companion object {
        private const val TAG = "SonoKitRuntime"

        @Volatile
        private var INSTANCE: SonoKitRuntime? = null

        @Volatile
        private var foregroundActivityRef: WeakReference<Activity>? = null

        fun currentForegroundActivity(): Activity? =
            foregroundActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }

        fun getInstance(application: Application): SonoKitRuntime {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SonoKitRuntime(application).also { INSTANCE = it }
            }
        }
    }

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database = AppDatabase.getInstance(application)
    val audioDeviceRepository = AudioDeviceRepository(database.audioDeviceDao())
    val eqPresetRepository = EqPresetRepository(database.eqPresetDao())
    val userPreferencesRepository = UserPreferencesRepository(UserPreferencesManager(application))
    val configuredSettingsStore = ConfiguredDeviceSettingsStore(application)
    val dspEngine = AudioDspEngine(application)
    val scanner = AudioDeviceScanner(application)
    val driverRegistry = DriverRegistry(application)
    val audioSessionMonitor = AudioSessionMonitor(
        context = application,
        dspEngine = dspEngine,
        deviceScanner = scanner
    )

    private val replayMutex = Mutex()
    private var lastReplayedAddress: String? = null
    private var lastReplayedWasHardwareLink: Boolean = false

    init {
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) {
                foregroundActivityRef = WeakReference(activity)
            }
            override fun onActivityPaused(activity: Activity) {
                if (foregroundActivityRef?.get() === activity) {
                    foregroundActivityRef = null
                }
            }
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) {
                if (foregroundActivityRef?.get() === activity) {
                    foregroundActivityRef = null
                }
            }
        })

        audioSessionMonitor.startMonitoring()
        scanner.refreshDevices()

        // Keep global DSP prefs synced into AudioDspEngine
        scope.launch {
            userPreferencesRepository.audioBalance.distinctUntilChanged().collect { bal ->
                if (dspEngine.balance.value != bal) dspEngine.setAudioBalance(bal)
            }
        }
        scope.launch {
            userPreferencesRepository.masterLimiterEnabled.distinctUntilChanged().collect { enabled ->
                if (dspEngine.limiterConfig.value.enabled != enabled) dspEngine.setLimiterEnabled(enabled)
            }
        }
        scope.launch {
            userPreferencesRepository.masterLimiterThreshold.distinctUntilChanged().collect { threshold ->
                if (dspEngine.limiterConfig.value.thresholdDb != threshold) dspEngine.setLimiterThreshold(threshold)
            }
        }
        scope.launch {
            userPreferencesRepository.dspEnabled.distinctUntilChanged().collect { enabled ->
                if (dspEngine.dspState.value.isEnabled != enabled) dspEngine.setDspEnabled(enabled)
            }
        }

        // Sync Spatial Audio DSP mode with active AppleAirPodsDriver state
        scope.launch {
            driverRegistry.activeDriver.flatMapLatest { drv ->
                when (drv) {
                    is AppleAirPodsDriver -> combine(
                        drv.spatialAudioEnabled,
                        drv.headTrackingEnabled,
                        drv.connectionState,
                        drv.isHardwareLinkActive,
                        drv.currentModelSpec
                    ) { spatial, headTracking, connState, hwActive, spec ->
                        val connected = connState == ConnectionState.CONNECTED || hwActive
                        when {
                            !connected || !spatial || !spec.supportsSpatialAudio -> SpatialAudioMode.OFF
                            headTracking && spec.supportsHeadTracking -> SpatialAudioMode.HEAD_TRACKED
                            else -> SpatialAudioMode.FIXED
                        }
                    }
                    else -> flowOf(SpatialAudioMode.OFF)
                }
            }.distinctUntilChanged().collect { mode ->
                dspEngine.setSpatialAudioMode(mode)
            }
        }

        // Feed live head orientation (yaw, pitch) into AudioDspEngine during HEAD_TRACKED spatial audio
        scope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { drv -> drv.headOrientationSample }
                .collect { sample ->
                    if (dspEngine.spatialAudioMode.value == SpatialAudioMode.HEAD_TRACKED) {
                        dspEngine.updateHeadOrientation(
                            yawDegrees = sample.yawDegrees,
                            pitchDegrees = sample.pitchDegrees
                        )
                    }
                }
        }

        // Feed Apple BLE Continuity beacons into matching AppleAirPodsDriver even when UI is closed or buds are in case
        scope.launch {
            scanner.lastAppleBeaconTimestampMs.collect { ts ->
                if ((ts ?: 0L) <= 0L) return@collect
                val beacon = scanner.latestAppleBeacon.value ?: return@collect
                val rssi = scanner.latestAppleBeaconRssi.value
                val existingDrivers = driverRegistry.availableDrivers.value.filterIsInstance<AppleAirPodsDriver>()
                val targetDrivers = if (existingDrivers.isNotEmpty()) {
                    existingDrivers
                } else {
                    val scannedAirPods = scanner.scannedDevices.value.firstOrNull { it.deviceType == DeviceType.AIRPODS4 }
                    if (scannedAirPods != null) {
                        val created = driverRegistry.createAndRegisterDriver(
                            scannedAirPods.name,
                            scannedAirPods.address,
                            scannedAirPods.deviceType
                        ) as? AppleAirPodsDriver
                        listOfNotNull(created)
                    } else {
                        emptyList()
                    }
                }
                val activeAirPods = driverRegistry.activeDriver.value as? AppleAirPodsDriver
                if (activeAirPods != null && targetDrivers.none { it.deviceId == activeAirPods.deviceId }) {
                    activeAirPods.updateFromBeacon(beacon, rssi)
                }
                targetDrivers.forEach { drv -> drv.updateFromBeacon(beacon, rssi) }
            }
        }

        // Wire CompanionDeviceService wake-ups to auto-connect configured devices & replay settings
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SilentAudioCompanionService.autoConnectHandler = { address ->
                onCompanionDeviceAppeared(address)
            }
        }

        // Watch scanned devices for configured devices becoming connected at OS level
        scope.launch {
            scanner.scannedDevices.collect { devices ->
                val configured = configuredSettingsStore.getConfiguredAddresses()
                if (configured.isEmpty()) return@collect

                val connectedConfigured = devices.firstOrNull { dev ->
                    dev.connectionState == ConnectionState.CONNECTED &&
                        configured.contains(dev.address.trim().uppercase())
                }
                if (connectedConfigured != null) {
                    val driver = driverRegistry.createAndRegisterDriver(
                        connectedConfigured.name,
                        connectedConfigured.address,
                        connectedConfigured.deviceType
                    )
                    val currentActive = driverRegistry.activeDriver.value
                    if (currentActive == null ||
                        currentActive is WiredAudioDriver ||
                        currentActive.deviceId != driver.deviceId
                    ) {
                        driverRegistry.setActiveDriver(driver.deviceId)
                    }
                    val needsConnect = (driver.connectionState.value != ConnectionState.CONNECTED &&
                        driver.connectionState.value != ConnectionState.CONNECTING) ||
                        (driver is AppleAirPodsDriver && !driver.isHardwareLinkActive.value)
                    if (needsConnect) {
                        driver.connect()
                    }
                }
            }
        }

        // Replay saved AirPods settings whenever the BR/EDR L2CAP AAP channel becomes active for a configured device
        scope.launch {
            driverRegistry.activeDriver
                .filterIsInstance<AppleAirPodsDriver>()
                .flatMapLatest { drv ->
                    kotlinx.coroutines.flow.flow {
                        drv.isHardwareLinkActive.collect { active -> emit(drv to active) }
                    }
                }
                .collect { (drv, active) ->
                    val normAddr = drv.macAddress.trim().uppercase()
                    if (active) {
                        if (configuredSettingsStore.isConfigured(normAddr) &&
                            (lastReplayedAddress != normAddr || !lastReplayedWasHardwareLink)
                        ) {
                            lastReplayedAddress = normAddr
                            lastReplayedWasHardwareLink = true
                            // Small delay lets initial 0x1D hardware info settle
                            delay(350L)
                            replaySavedSettings(drv, normAddr)
                        }
                    } else if (lastReplayedAddress == normAddr) {
                        lastReplayedWasHardwareLink = false
                    }
                }
        }

        // Sync database configured devices into ConfiguredDeviceSettingsStore on boot if needed
        scope.launch {
            audioDeviceRepository.allDevices.collect { dbDevices ->
                if (dbDevices.isNotEmpty()) {
                    dbDevices.forEach { entity ->
                        if (!configuredSettingsStore.isConfigured(entity.address)) {
                            val dbSettings = audioDeviceRepository.getSettingsForDeviceSync(entity.address)
                            configuredSettingsStore.saveConfig(
                                SavedDeviceConfig(
                                    address = entity.address,
                                    displayName = entity.name,
                                    deviceTypeName = entity.deviceType,
                                    ancMode = dbSettings?.ancMode?.let {
                                        runCatching { AncMode.valueOf(it) }.getOrNull()
                                    } ?: AncMode.OFF,
                                    spatialAudioEnabled = dbSettings?.spatialAudioEnabled ?: false,
                                    audioBalance = dbSettings?.balance ?: 0.0f,
                                    limiterEnabled = dbSettings?.limiterEnabled ?: true,
                                    limiterThresholdDb = dbSettings?.limiterThresholdDb ?: -1.0f
                                )
                            )
                        }
                    }
                    ensureBackgroundServiceRunning()
                }
            }
        }
    }

    suspend fun onCompanionDeviceAppeared(address: String) {
        Log.i(TAG, "Companion device appeared in runtime: $address")
        scanner.refreshDevices()
        val norm = address.trim().uppercase()
        val isConfigured = configuredSettingsStore.isConfigured(norm) ||
            audioDeviceRepository.getDeviceByAddress(address) != null ||
            audioDeviceRepository.getDeviceByAddress(norm) != null
        if (!isConfigured) {
            Log.d(TAG, "Ignoring unconfigured companion device $address")
            return
        }
        ensureBackgroundServiceRunning()
        val dev = scanner.scannedDevices.value.find {
            it.address.equals(address, ignoreCase = true)
        }
        val entity = audioDeviceRepository.getDeviceByAddress(address)
            ?: audioDeviceRepository.getDeviceByAddress(norm)
        val name = dev?.name ?: entity?.name ?: "Audio Device"
        val devType = dev?.deviceType ?: entity?.deviceType?.let {
            runCatching { DeviceType.valueOf(it) }.getOrNull()
        }
        val driver = driverRegistry.createAndRegisterDriver(name, dev?.address ?: address, devType)
        driverRegistry.setActiveDriver(driver.deviceId)
        driver.connect()
        if (driver is AppleAirPodsDriver) {
            replaySavedSettings(driver, norm)
        } else {
            replayDspOnly(norm)
        }
    }

    fun ensureBackgroundServiceRunning() {
        if (!configuredSettingsStore.hasAnyConfiguredDevices()) return
        SonoKitConnectionService.start(application)
    }

    fun stopBackgroundServiceIfNoConfiguredDevices() {
        if (!configuredSettingsStore.hasAnyConfiguredDevices()) {
            SonoKitConnectionService.stop(application)
        }
    }

    suspend fun replaySavedSettingsForAddress(address: String) {
        val norm = address.trim().uppercase()
        val drv = driverRegistry.activeDriver.value
        if (drv is AppleAirPodsDriver && drv.macAddress.equals(address, ignoreCase = true)) {
            replaySavedSettings(drv, norm)
        } else {
            replayDspOnly(norm)
        }
    }

    private suspend fun replayDspOnly(address: String) {
        val cfg = configuredSettingsStore.loadConfig(address) ?: return
        dspEngine.setDspEnabled(cfg.dspEnabled)
        dspEngine.setAudioBalance(cfg.audioBalance)
        dspEngine.setLimiterEnabled(cfg.limiterEnabled)
        dspEngine.setLimiterThreshold(cfg.limiterThresholdDb)
        dspEngine.set31BandGains(cfg.peqGains)
        audioSessionMonitor.refreshActiveSessions()
    }

    private suspend fun replaySavedSettings(driver: AppleAirPodsDriver, address: String) {
        val cfg = configuredSettingsStore.loadConfig(address) ?: return
        replayMutex.withLock {
            Log.i(TAG, "Replaying saved configured settings onto ${driver.deviceName} ($address)")
            val spec = driver.currentModelSpec.value

            // DSP settings
            dspEngine.setDspEnabled(cfg.dspEnabled)
            dspEngine.setAudioBalance(cfg.audioBalance)
            dspEngine.setLimiterEnabled(cfg.limiterEnabled)
            dspEngine.setLimiterThreshold(cfg.limiterThresholdDb)
            dspEngine.set31BandGains(cfg.peqGains)
            audioSessionMonitor.refreshActiveSessions()

            // AirPods hardware & AAP settings
            if (spec.supportsAnc) {
                driver.setAllowOffListeningMode(cfg.allowOffListeningMode)
                driver.setListeningModeCycle(cfg.listeningModeCycle)
                driver.setAncMode(cfg.ancMode)
                if (spec.supportsAdaptive) {
                    driver.setAdaptiveAudioSlider(cfg.adaptiveAudioSlider)
                }
            }
            if (spec.supportsOneBudAnc) {
                driver.setOneBudAnc(cfg.oneBudAnc)
            }
            if (spec.supportsStemControls) {
                driver.setStemPressHoldActions(cfg.leftStemAction, cfg.rightStemAction)
                driver.setStemCustomActions(
                    singleLeft = cfg.stemSingleLeft,
                    singleRight = cfg.stemSingleRight,
                    doubleLeft = cfg.stemDoubleLeft,
                    doubleRight = cfg.stemDoubleRight,
                    tripleLeft = cfg.stemTripleLeft,
                    tripleRight = cfg.stemTripleRight
                )
                driver.setPressHoldSpeed(cfg.pressHoldSpeed)
                driver.setPressHoldDuration(cfg.pressHoldDuration)
            }
            driver.setCallControlFlipped(cfg.callControlFlipped)
            if (spec.supportsInEarDetection) {
                driver.setInEarDetection(cfg.inEarDetection)
            }
            if (spec.supportsAutomaticHeadDetection) {
                driver.setAutomaticHeadDetection(cfg.automaticHeadDetection)
            }
            if (spec.supportsConversationAwareness) {
                driver.setConversationAwarenessDuckConfig(
                    cfg.caDuckTargetPercent,
                    cfg.caRelativeVolume,
                    cfg.caPauseMedia
                )
                driver.setConversationAwareness(cfg.conversationAwareness)
            }
            if (spec.supportsPersonalizedVolume) {
                driver.setPersonalizedVolume(cfg.personalizedVolume)
            }
            if (spec.supportsVoiceIsolation) {
                driver.setVoiceIsolation(cfg.voiceIsolation)
            }
            if (spec.supportsSpatialAudio) {
                driver.setSpatialAudio(cfg.spatialAudioEnabled)
            }
            if (spec.supportsHeadTracking) {
                driver.setHeadTracking(cfg.headTracking)
            }
            if (spec.supportsHeadGestures) {
                driver.setHeadGestures(cfg.headGestures)
            }
            driver.setAnnounceCalls(cfg.announceCalls)
            driver.recheckHeadGesturePermissions()
            if (spec.supportsMicSelection) {
                driver.setMicrophoneSelection(cfg.microphoneSelection)
            }
            if (spec.supportsToneVolume) {
                driver.setToneVolume(cfg.toneVolume)
            }
            if (spec.supportsCaseChargingSounds) {
                driver.setCaseChargingSounds(cfg.caseChargingSounds)
            }
            if (spec.supportsSleepDetection) {
                driver.setSleepDetection(cfg.sleepDetection)
            }
            if (spec.supportsVolumeSwipe) {
                driver.setVolumeSwipe(cfg.volumeSwipe)
                driver.setVolumeSwipeDuration(cfg.volumeSwipeDuration)
            }
            if (spec.supportsDigitalCrown) {
                driver.setDigitalCrownRotation(cfg.digitalCrownRotation == "Clockwise Up")
            }
            if (spec.supportsCustomEq) {
                driver.setCustomEq(cfg.customEqEnabled, cfg.customEqLow, cfg.customEqMid, cfg.customEqHigh)
            }
            driver.setOptimizedCharging(cfg.optimizedCharging)
            driver.setConnectAutomatically(cfg.connectAutomatically)
        }
    }

    suspend fun saveDeviceAndSettings(entity: AudioDeviceEntity, config: SavedDeviceConfig, dbSettings: DeviceSettingsEntity) {
        audioDeviceRepository.saveDevice(entity)
        audioDeviceRepository.saveSettings(dbSettings)
        configuredSettingsStore.saveConfig(config)
        ensureBackgroundServiceRunning()
    }

    suspend fun forgetDevice(address: String) {
        val norm = address.trim().uppercase()
        configuredSettingsStore.removeConfig(norm)
        audioDeviceRepository.getDeviceByAddress(address)?.let { audioDeviceRepository.deleteDevice(it) }
        audioDeviceRepository.getDeviceByAddress(norm)?.let { audioDeviceRepository.deleteDevice(it) }
        if (lastReplayedAddress == norm) {
            lastReplayedAddress = null
            lastReplayedWasHardwareLink = false
        }
        stopBackgroundServiceIfNoConfiguredDevices()
    }
}
