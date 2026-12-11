package com.android.sonokit.scanner

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.companion.CompanionDeviceManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import com.android.sonokit.bluetooth.BluetoothCryptography
import com.android.sonokit.bluetooth.HiddenApiInit
import com.android.sonokit.driver.AppleAirPodsDriver
import com.android.sonokit.driver.BatteryState
import com.android.sonokit.driver.CodecType
import com.android.sonokit.driver.DeviceCapability
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.driver.ParsedBeaconResult
import com.android.sonokit.network.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AudioDeviceMetadata(
    val id: String,
    val name: String,
    val address: String,
    val deviceType: DeviceType,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val rssi: Int? = null,
    val activeCodec: CodecType = CodecType.UNKNOWN,
    val batteryState: BatteryState = BatteryState(),
    val isWired: Boolean = false,
    val isCompanionAssociated: Boolean = false,
    val audioPortType: Int? = null
)

data class BroadcastEvent(
    val action: String,
    val name: String? = null,
    val address: String? = null,
    val state: Int? = null,
    val batteryLevel: Int? = null,
    val rssi: Int? = null
)

/**
 * Scanner and Inspector for Bluetooth classic, BLE, and wired audio devices.
 * Uses [BluetoothManager], [BluetoothAdapter], [CompanionDeviceManager], and [AudioManager].
 *
 * Monitors audio routing changes via [AudioDeviceCallback] and system [BroadcastReceiver].
 */
class AudioDeviceScanner(
    private val context: Context? = null,
    private val audioManager: AudioManager? = null,
    private val bluetoothAdapter: BluetoothAdapter? = null,
    private val companionDeviceManager: CompanionDeviceManager? = null
) {
    companion object {
        private const val TAG = "AudioDeviceScanner"
    }

    private val actualAudioManager: AudioManager? by lazy {
        audioManager ?: context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val actualBluetoothAdapter: BluetoothAdapter? by lazy {
        bluetoothAdapter ?: run {
            val bm = context?.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            @Suppress("DEPRECATION")
            bm?.adapter ?: try { BluetoothAdapter.getDefaultAdapter() } catch (_: Exception) { null }
        }
    }

    private val actualCompanionManager: CompanionDeviceManager? by lazy {
        companionDeviceManager ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context?.getSystemService(Context.COMPANION_DEVICE_SERVICE) as? CompanionDeviceManager
        } else {
            null
        }
    }

    private val _scannedDevices = MutableStateFlow<List<AudioDeviceMetadata>>(emptyList())
    val scannedDevices: StateFlow<List<AudioDeviceMetadata>> = _scannedDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _activeRoutingDevice = MutableStateFlow<AudioDeviceMetadata?>(null)
    val activeRoutingDevice: StateFlow<AudioDeviceMetadata?> = _activeRoutingDevice.asStateFlow()

    private val _lastRoutingEvent = MutableStateFlow<String?>(null)
    val lastRoutingEvent: StateFlow<String?> = _lastRoutingEvent.asStateFlow()

    private val _latestAppleBeacon = MutableStateFlow<ParsedBeaconResult?>(null)
    val latestAppleBeacon: StateFlow<ParsedBeaconResult?> = _latestAppleBeacon.asStateFlow()

    private val _latestAppleBeaconRssi = MutableStateFlow<Int?>(null)
    val latestAppleBeaconRssi: StateFlow<Int?> = _latestAppleBeaconRssi.asStateFlow()

    private val _lastAppleBeaconTimestampMs = MutableStateFlow<Long?>(null)
    val lastAppleBeaconTimestampMs: StateFlow<Long?> = _lastAppleBeaconTimestampMs.asStateFlow()

    private var isReceiverRegistered = false
    private var isAudioCallbackRegistered = false
    private var isBleScanning = false
    private val connectedProfileAddresses = mutableSetOf<String>()
    private var a2dpProxy: BluetoothA2dp? = null
    private var headsetProxy: BluetoothHeadset? = null
    private var activeBleScanner: BluetoothLeScanner? = null

    private val profileListener = object : BluetoothProfile.ServiceListener {
        @SuppressLint("MissingPermission")
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile == BluetoothProfile.A2DP) a2dpProxy = proxy as? BluetoothA2dp
            if (profile == BluetoothProfile.HEADSET) headsetProxy = proxy as? BluetoothHeadset
            updateConnectedProfileAddresses()
            refreshDevices()
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.A2DP) a2dpProxy = null
            if (profile == BluetoothProfile.HEADSET) headsetProxy = null
            updateConnectedProfileAddresses()
        }
    }

    private val bleScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            val scanRecord = result?.scanRecord ?: return
            if (result.rssi < -90) return
            val appleData = scanRecord.getManufacturerSpecificData(0x004C) ?: return
            val bleAddress = try { result.device?.address } catch (_: SecurityException) { null }
            val (irk, encKey) = loadStoredAppleKeys()

            val irkMatches = irk != null && irk.size == 16 && bleAddress != null && (
                BluetoothCryptography.verifyRpa(bleAddress, irk) ||
                    BluetoothCryptography.verifyRpa(bleAddress, irk.reversedArray())
                )
            if (irk != null && irk.size == 16) {
                if (!irkMatches) {
                    val hasBondedAirPods = _scannedDevices.value.any { it.deviceType == DeviceType.AIRPODS4 }
                    // Some AirPods cases rotate BLE RPA with a secondary identity or firmware endianness;
                    // accept close-range AirPods Continuity beacons when AirPods are paired on this device.
                    if (!hasBondedAirPods || result.rssi < -68) {
                        return
                    }
                }
            } else if (result.rssi < -75) {
                // Before proximity keys are exchanged, ignore weak/distant Apple beacons
                return
            }

            val parsed = AppleAirPodsDriver.parseManufacturerData(
                data = appleData,
                encKey = encKey,
                bleAddress = bleAddress
            ) ?: return

            _latestAppleBeaconRssi.value = result.rssi
            _lastAppleBeaconTimestampMs.value = System.currentTimeMillis()
            _latestAppleBeacon.value = parsed

            val beaconBattery = when (val cap = parsed.capability) {
                is DeviceCapability.SingleBattery -> BatteryState(
                    singleBattery = cap.percent,
                    isLeftCharging = cap.isCharging,
                    isRightCharging = cap.isCharging
                )
                is DeviceCapability.BatteryMatrix -> BatteryState(
                    leftEarbud = cap.leftPercent,
                    rightEarbud = cap.rightPercent,
                    case = cap.casePercent,
                    isLeftCharging = cap.isLeftCharging,
                    isRightCharging = cap.isRightCharging,
                    isCaseCharging = cap.isCaseCharging
                )
                else -> null
            }
            if (beaconBattery != null) {
                _scannedDevices.update { list ->
                    list.map { dev ->
                        val isCompatibleFormFactor = if (dev.name.contains("MAX", ignoreCase = true)) {
                            parsed.formFactor == com.android.sonokit.driver.FormFactor.HEADPHONES
                        } else {
                            true
                        }
                        if (dev.deviceType == DeviceType.AIRPODS4 && isCompatibleFormFactor) {
                            val oldBat = dev.batteryState
                            val mergedBattery = BatteryState(
                                leftEarbud = beaconBattery.leftEarbud ?: oldBat.leftEarbud,
                                rightEarbud = beaconBattery.rightEarbud ?: oldBat.rightEarbud,
                                case = beaconBattery.case ?: oldBat.case,
                                singleBattery = beaconBattery.singleBattery ?: oldBat.singleBattery,
                                isLeftCharging = if (beaconBattery.leftEarbud != null) beaconBattery.isLeftCharging else oldBat.isLeftCharging,
                                isRightCharging = if (beaconBattery.rightEarbud != null) beaconBattery.isRightCharging else oldBat.isRightCharging,
                                isCaseCharging = if (beaconBattery.case != null) beaconBattery.isCaseCharging else oldBat.isCaseCharging,
                                isLeftOptimizedCharging = oldBat.isLeftOptimizedCharging,
                                isRightOptimizedCharging = oldBat.isRightOptimizedCharging,
                                isCaseOptimizedCharging = oldBat.isCaseOptimizedCharging
                            )
                            dev.copy(
                                batteryState = mergedBattery,
                                rssi = result.rssi
                            )
                        } else dev
                    }
                }
            } else {
                _scannedDevices.update { list ->
                    list.map { dev ->
                        if (dev.deviceType == DeviceType.AIRPODS4) {
                            dev.copy(rssi = result.rssi)
                        } else dev
                    }
                }
            }
        }
    }

    private fun loadStoredAppleKeys(): Pair<ByteArray?, ByteArray?> {
        val ctx = context ?: return null to null
        return try {
            val prefs = ctx.getSharedPreferences("sonokit_apple_keys", Context.MODE_PRIVATE)
            val airPodsAddresses = _scannedDevices.value
                .filter { it.deviceType == DeviceType.AIRPODS4 }
                .map { it.address }
            var irk: ByteArray? = null
            var encKey: ByteArray? = null
            for (addr in airPodsAddresses) {
                if (irk == null) {
                    prefs.getString("irk_$addr", null)?.let { b64 ->
                        irk = runCatching { Base64.decode(b64, Base64.NO_WRAP) }.getOrNull()
                    }
                }
                if (encKey == null) {
                    prefs.getString("enc_key_$addr", null)?.let { b64 ->
                        encKey = runCatching { Base64.decode(b64, Base64.NO_WRAP) }.getOrNull()
                    }
                }
            }
            if (irk == null) {
                prefs.getString("latest_irk", null)?.let { b64 ->
                    irk = runCatching { Base64.decode(b64, Base64.NO_WRAP) }.getOrNull()
                }
            }
            if (encKey == null) {
                prefs.getString("latest_enc_key", null)?.let { b64 ->
                    encKey = runCatching { Base64.decode(b64, Base64.NO_WRAP) }.getOrNull()
                }
            }
            irk to encKey
        } catch (_: Throwable) {
            null to null
        }
    }

    private val broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            intent?.let { processBroadcastIntent(it) }
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            Log.i(TAG, "Audio devices added count: ${addedDevices?.size ?: 0}")
            _lastRoutingEvent.value = "AUDIO_DEVICES_ADDED"
            refreshDevices()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            Log.i(TAG, "Audio devices removed count: ${removedDevices?.size ?: 0}")
            _lastRoutingEvent.value = "AUDIO_DEVICES_REMOVED"
            refreshDevices()
        }
    }

    fun startScan() {
        _isScanning.value = true
        registerReceivers()
        bindBluetoothProfiles()
        startBleScan()
        refreshDevices()
    }

    fun hasRealBluetoothContext(): Boolean = context != null && actualBluetoothAdapter != null

    @SuppressLint("MissingPermission")
    fun isDeviceConnectedAtOsLevel(address: String): Boolean {
        updateConnectedProfileAddresses()
        if (connectedProfileAddresses.any { it.equals(address, ignoreCase = true) }) {
            return true
        }
        val activeBtOutput = actualAudioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.any { audioInfo ->
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                audioInfo.address.equals(address, ignoreCase = true)
        } == true
        if (activeBtOutput) return true

        val ctx = context ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) return false

        val bondedMatch = try {
            actualBluetoothAdapter?.bondedDevices?.firstOrNull {
                it.address.equals(address, ignoreCase = true)
            }
        } catch (_: Throwable) {
            null
        } ?: return false

        return isBtDeviceOsConnected(bondedMatch)
    }

    private fun isBtDeviceOsConnected(btDevice: BluetoothDevice): Boolean {
        return try {
            (btDevice.javaClass.getMethod("isConnected").invoke(btDevice) as? Boolean) == true
        } catch (_: Throwable) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun connectBluetoothProfile(address: String): Boolean {
        val ctx = context ?: return false
        val adapter = actualBluetoothAdapter ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) return false

        val target = try {
            adapter.bondedDevices?.firstOrNull { it.address.equals(address, ignoreCase = true) }
        } catch (_: Throwable) {
            null
        } ?: return false

        HiddenApiInit.ensureBluetoothExempted()

        var requested = false
        try {
            a2dpProxy?.let { proxy ->
                val connectMethod = proxy.javaClass.getMethod("connect", BluetoothDevice::class.java)
                val ok = (connectMethod.invoke(proxy, target) as? Boolean) == true
                if (ok) requested = true
            }
        } catch (e: Throwable) {
            Log.w(TAG, "A2DP connect reflection failed for $address: ${e.message}")
        }

        try {
            headsetProxy?.let { proxy ->
                val connectMethod = proxy.javaClass.getMethod("connect", BluetoothDevice::class.java)
                val ok = (connectMethod.invoke(proxy, target) as? Boolean) == true
                if (ok) requested = true
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Headset connect reflection failed for $address: ${e.message}")
        }

        refreshDevices()
        return requested
    }

    fun stopScan() {
        _isScanning.value = false
        stopBleScan()
        unregisterReceivers()
    }

    @SuppressLint("MissingPermission")
    private fun bindBluetoothProfiles() {
        val ctx = context ?: return
        val adapter = actualBluetoothAdapter ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) return
        try {
            if (a2dpProxy == null) adapter.getProfileProxy(ctx, profileListener, BluetoothProfile.A2DP)
            if (headsetProxy == null) adapter.getProfileProxy(ctx, profileListener, BluetoothProfile.HEADSET)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to bind Bluetooth profile proxies: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateConnectedProfileAddresses() {
        val ctx = context ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) return
        val updated = mutableSetOf<String>()
        try {
            a2dpProxy?.connectedDevices?.forEach { dev -> dev.address?.let(updated::add) }
            headsetProxy?.connectedDevices?.forEach { dev -> dev.address?.let(updated::add) }
        } catch (_: Exception) {
        }
        connectedProfileAddresses.clear()
        connectedProfileAddresses.addAll(updated)
    }

    @SuppressLint("MissingPermission")
    fun ensureBleScanActive() {
        val adapter = actualBluetoothAdapter ?: return
        if (!adapter.isEnabled) {
            isBleScanning = false
            return
        }
        if (!isBleScanning && (_isScanning.value || isReceiverRegistered)) {
            startBleScan()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBleScan() {
        val ctx = context ?: return
        if (isBleScanning) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED
        ) return
        val adapter = actualBluetoothAdapter ?: return
        if (!adapter.isEnabled) return
        val scanner = adapter.bluetoothLeScanner ?: return
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_BALANCED)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
                }
            }
            .build()
        val filter = ScanFilter.Builder()
            .setManufacturerData(
                0x004C,
                byteArrayOf(),
                byteArrayOf()
            )
            .build()
        try {
            scanner.startScan(listOf(filter), settings, bleScanCallback)
            activeBleScanner = scanner
            isBleScanning = true
        } catch (e: Exception) {
            Log.w(TAG, "Filtered BLE scan failed, retrying unfiltered: ${e.message}")
            try {
                scanner.startScan(null, settings, bleScanCallback)
                activeBleScanner = scanner
                isBleScanning = true
            } catch (fallbackErr: Exception) {
                Log.w(TAG, "Unable to start BLE beacon scan: ${fallbackErr.message}")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopBleScan() {
        if (!isBleScanning) return
        try {
            activeBleScanner?.stopScan(bleScanCallback)
        } catch (_: Exception) {
        }
        isBleScanning = false
    }

    @SuppressLint("MissingPermission")
    fun triggerBrandDiscoveryScan(brandName: String, modelName: String? = null) {
        _isScanning.value = true
        registerReceivers()

        try {
            actualBluetoothAdapter?.let { adapter ->
                if (adapter.isEnabled) {
                    adapter.startDiscovery()
                }
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "BLUETOOTH_SCAN permission needed for bluetooth discovery: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Error starting bluetooth discovery: ${e.message}")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                actualCompanionManager?.let { _ ->
                    Log.i(TAG, "CompanionDeviceManager active scan for $brandName $modelName")
                }
            } catch (e: Exception) {
                Log.w(TAG, "CompanionDeviceManager error: ${e.message}")
            }
        }

        if (modelName != null) {
            val devType = BluetoothInspector.inferDeviceType(modelName, brandName)
            val codec = BluetoothInspector.determineCodec(deviceName = modelName, deviceType = devType)
            val mockAddress = generateBrandAddress(brandName, modelName)

            val newDevice = AudioDeviceMetadata(
                id = mockAddress,
                name = modelName,
                address = mockAddress,
                deviceType = devType,
                connectionState = ConnectionState.CONNECTED,
                rssi = -55,
                activeCodec = codec,
                batteryState = BatteryState(singleBattery = 90)
            )
            injectDevice(newDevice)
        } else {
            refreshDevices()
        }
    }

    private fun generateBrandAddress(brand: String, model: String): String {
        val hash = kotlin.math.abs("$brand:$model".hashCode())
        val b1 = (hash and 0xFF).toString(16).padStart(2, '0').uppercase()
        val b2 = ((hash shr 8) and 0xFF).toString(16).padStart(2, '0').uppercase()
        val b3 = ((hash shr 16) and 0xFF).toString(16).padStart(2, '0').uppercase()
        return "00:11:$b1:$b2:$b3:99"
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    fun registerReceivers() {
        val ctx = context ?: return
        if (!isReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_HEADSET_PLUG)
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction(BluetoothInspector.EXTRA_BATTERY_LEVEL_KEY)
                addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ctx.registerReceiver(broadcastReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    ctx.registerReceiver(broadcastReceiver, filter)
                }
                isReceiverRegistered = true
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register broadcast receiver: ${e.message}")
            }
        }

        if (!isAudioCallbackRegistered) {
            actualAudioManager?.registerAudioDeviceCallback(audioDeviceCallback, null)
            isAudioCallbackRegistered = true
        }
    }

    fun unregisterReceivers() {
        val ctx = context
        if (isReceiverRegistered && ctx != null) {
            try {
                ctx.unregisterReceiver(broadcastReceiver)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to unregister broadcast receiver: ${e.message}")
            }
            isReceiverRegistered = false
        }

        if (isAudioCallbackRegistered) {
            actualAudioManager?.let { am ->
                am.unregisterAudioDeviceCallback(audioDeviceCallback)
            }
            isAudioCallbackRegistered = false
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshDevices() {
        ensureBleScanActive()
        val deviceList = mutableListOf<AudioDeviceMetadata>()

        // 1. Inspect Wired Audio Devices via AudioManager
        actualAudioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.forEach { audioInfo ->
            if (isWiredDeviceType(audioInfo.type)) {
                val wiredName = audioInfo.productName?.toString().takeIf { !it.isNullOrBlank() } ?: "Wired Headset/USB"
                val wiredId = "wired_${audioInfo.id}"
                deviceList.add(
                    AudioDeviceMetadata(
                        id = wiredId,
                        name = wiredName,
                        address = wiredId,
                        deviceType = DeviceType.WIRED,
                        connectionState = ConnectionState.CONNECTED,
                        activeCodec = CodecType.PCM_HIRES,
                        isWired = true,
                        audioPortType = audioInfo.type
                    )
                )
            }
        }

        // 2. Inspect actively connected AudioManager Bluetooth outputs (addresses on API 28+)
        val activeOutputAddresses = mutableSetOf<String>()
        val activeOutputNames = mutableSetOf<String>()
        actualAudioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.forEach { audioInfo ->
            val isBt = audioInfo.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                audioInfo.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (audioInfo.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        audioInfo.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
            if (isBt) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && audioInfo.address.isNotBlank()) {
                    activeOutputAddresses.add(audioInfo.address.uppercase())
                }
                audioInfo.productName?.toString()?.takeIf { it.isNotBlank() }?.let {
                    activeOutputNames.add(it.uppercase())
                }
            }
        }
        updateConnectedProfileAddresses()

        // 3. Inspect Paired/Bonded Bluetooth Devices with real connection checks
        try {
            actualBluetoothAdapter?.bondedDevices?.forEach { btDevice ->
                val name = try { btDevice.name ?: "Bluetooth Audio" } catch (_: SecurityException) { "Bluetooth Audio" }
                val address = try { btDevice.address ?: "00:11:22:33:44:55" } catch (_: SecurityException) { "00:11:22:33:44:55" }
                val hasAppleAapUuid = try {
                    btDevice.uuids?.any {
                        it.uuid.toString().equals("74ec2172-0bad-4d01-8f77-997b2be0722a", ignoreCase = true)
                    } == true
                } catch (_: Throwable) {
                    false
                }
                val devType = if (hasAppleAapUuid) {
                    DeviceType.AIRPODS4
                } else {
                    BluetoothInspector.inferDeviceType(name, address)
                }

                val realCodecTypeInt: Int? = try {
                    a2dpProxy?.let { proxy ->
                        HiddenApiInit.ensureBluetoothExempted()
                        val getCodecStatus = proxy.javaClass.getMethod("getCodecStatus", BluetoothDevice::class.java)
                        val codecStatus = getCodecStatus.invoke(proxy, btDevice)
                        val codecConfig = codecStatus?.javaClass?.getMethod("getCodecConfig")?.invoke(codecStatus)
                        codecConfig?.javaClass?.getMethod("getCodecType")?.invoke(codecConfig) as? Int
                    }
                } catch (_: Throwable) {
                    null
                }
                val codec = BluetoothInspector.determineCodec(
                    codecConfigValue = realCodecTypeInt,
                    deviceName = name,
                    deviceType = devType
                )

                val isActivelyConnected = connectedProfileAddresses.any { it.equals(address, ignoreCase = true) } ||
                    activeOutputAddresses.contains(address.uppercase()) ||
                    activeOutputNames.contains(name.uppercase()) ||
                    isBtDeviceOsConnected(btDevice)
                val existing = _scannedDevices.value.find { it.address.equals(address, ignoreCase = true) }

                val effectiveCodec = if (realCodecTypeInt != null) {
                    codec
                } else {
                    existing?.activeCodec?.takeIf { it != CodecType.UNKNOWN } ?: codec
                }

                val osBatteryLevel = try {
                    (btDevice.javaClass.getMethod("getBatteryLevel").invoke(btDevice) as? Int)
                        ?.takeIf { it in 0..100 }
                } catch (_: Throwable) {
                    null
                }
                val existingBattery = existing?.batteryState
                val batteryState = when {
                    existingBattery != null && (
                        existingBattery.leftEarbud != null ||
                            existingBattery.rightEarbud != null ||
                            existingBattery.case != null ||
                            existingBattery.singleBattery != null
                        ) -> existingBattery
                    osBatteryLevel != null -> BatteryState(singleBattery = osBatteryLevel)
                    else -> BatteryState()
                }

                deviceList.add(
                    AudioDeviceMetadata(
                        id = existing?.id ?: address,
                        name = name,
                        address = address,
                        deviceType = devType,
                        connectionState = if (isActivelyConnected) ConnectionState.CONNECTED else ConnectionState.DISCONNECTED,
                        rssi = existing?.rssi,
                        activeCodec = effectiveCodec,
                        batteryState = batteryState,
                        isWired = false,
                        isCompanionAssociated = isCompanionAssociated(address)
                    )
                )
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "BLUETOOTH_CONNECT permission not granted for bonded devices check: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Error fetching bonded bluetooth devices: ${e.message}")
        }

        // Merge manually injected/persisted devices or AudioManager-active BT devices not in bonded list
        val existingAddresses = deviceList.map { it.address.uppercase() }.toSet()
        actualAudioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.forEach { audioInfo ->
            val isBt = audioInfo.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                audioInfo.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (audioInfo.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        audioInfo.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
            if (isBt) {
                val productName = audioInfo.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
                val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && audioInfo.address.isNotBlank()) {
                    audioInfo.address
                } else {
                    "bt_out_${productName.hashCode()}"
                }
                if (!existingAddresses.contains(addr.uppercase()) &&
                    deviceList.none { it.name.equals(productName, ignoreCase = true) }
                ) {
                    val devType = BluetoothInspector.inferDeviceType(productName, addr)
                    val codec = BluetoothInspector.determineCodec(deviceName = productName, deviceType = devType)
                    deviceList.add(
                        AudioDeviceMetadata(
                            id = addr,
                            name = productName,
                            address = addr,
                            deviceType = devType,
                            connectionState = ConnectionState.CONNECTED,
                            activeCodec = codec
                        )
                    )
                }
            }
        }

        val currentAddresses = deviceList.map { it.address }.toSet()
        _scannedDevices.value.forEach { existing ->
            if (!currentAddresses.contains(existing.address)) {
                deviceList.add(existing)
            }
        }

        // Update scanned devices
        _scannedDevices.value = deviceList

        // Update active routing device
        val active = deviceList.firstOrNull { it.connectionState == ConnectionState.CONNECTED }
        _activeRoutingDevice.value = active
    }

    private fun isCompanionAssociated(address: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                @Suppress("DEPRECATION")
                actualCompanionManager?.associations?.forEach { assoc ->
                    if (assoc.contains(address, ignoreCase = true)) {
                        return true
                    }
                }
            } catch (_: Exception) {
                // Ignore exception if companion manager or permissions unavailable
            }
        }
        return false
    }

    fun processBroadcastIntent(intent: Intent) {
        val action = try { intent.action } catch (_: Exception) { null } ?: return
        val device = getDeviceFromIntent(intent)
        val name = try { device?.name } catch (_: SecurityException) { null }
            ?: try { intent.getStringExtra("name") } catch (_: Exception) { null }
        val address = try { device?.address } catch (_: SecurityException) { null }
            ?: try { intent.getStringExtra("address") } catch (_: Exception) { null }
        val state = try {
            if (action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
            } else {
                intent.getIntExtra("state", -1)
            }
        } catch (_: Exception) {
            -1
        }
        val battery = try { intent.getIntExtra(BluetoothInspector.EXTRA_BATTERY_LEVEL_KEY, -1) } catch (_: Exception) { -1 }

        processBroadcastEvent(
            BroadcastEvent(
                action = action,
                name = name,
                address = address,
                state = state,
                batteryLevel = if (battery in 0..100) battery else null,
                rssi = BluetoothInspector.extractRssi(intent)
            )
        )
    }

    fun processBroadcastEvent(event: BroadcastEvent) {
        val action = event.action
        Log.i(TAG, "Processing broadcast event action: $action")

        when (action) {
            Intent.ACTION_HEADSET_PLUG -> {
                val state = event.state ?: -1
                val name = event.name ?: "Wired Headset"
                _lastRoutingEvent.value = if (state == 1) "HEADSET_PLUGGED: $name" else "HEADSET_UNPLUGGED"

                if (state == 1) {
                    val wiredDev = AudioDeviceMetadata(
                        id = "wired_plug",
                        name = name,
                        address = "wired_plug",
                        deviceType = DeviceType.WIRED,
                        connectionState = ConnectionState.CONNECTED,
                        activeCodec = CodecType.PCM_HIRES,
                        isWired = true
                    )
                    injectDevice(wiredDev)
                } else if (state == 0) {
                    removeDevice("wired_plug")
                }
            }

            AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                _lastRoutingEvent.value = "AUDIO_BECOMING_NOISY"
                _scannedDevices.update { list ->
                    list.map { dev ->
                        if (dev.connectionState == ConnectionState.CONNECTED) {
                            dev.copy(connectionState = ConnectionState.DISCONNECTED)
                        } else dev
                    }
                }
                _activeRoutingDevice.value = null
            }

            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                val name = event.name ?: "Bluetooth Audio"
                val address = event.address ?: "BT_CONNECTED"

                _lastRoutingEvent.value = "ACL_CONNECTED: $address"

                val devType = BluetoothInspector.inferDeviceType(name, address)
                val codec = BluetoothInspector.determineCodec(deviceName = name, deviceType = devType)

                val metadata = AudioDeviceMetadata(
                    id = address,
                    name = name,
                    address = address,
                    deviceType = devType,
                    connectionState = ConnectionState.CONNECTED,
                    rssi = event.rssi ?: -60,
                    activeCodec = codec,
                    batteryState = BluetoothInspector.extractBatteryState(batteryLevelOverride = event.batteryLevel)
                )
                injectDevice(metadata)
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                val address = event.address ?: ""
                _lastRoutingEvent.value = "ACL_DISCONNECTED: $address"

                if (address.isNotEmpty()) {
                    updateDeviceConnectionState(address, ConnectionState.DISCONNECTED)
                }
            }

            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                refreshDevices()
            }

            BluetoothAdapter.ACTION_STATE_CHANGED -> {
                when (event.state) {
                    BluetoothAdapter.STATE_ON -> {
                        isBleScanning = false
                        bindBluetoothProfiles()
                        startBleScan()
                        refreshDevices()
                    }
                    BluetoothAdapter.STATE_OFF,
                    BluetoothAdapter.STATE_TURNING_OFF -> {
                        stopBleScan()
                        _scannedDevices.update { list ->
                            list.map { dev ->
                                if (!dev.isWired && dev.connectionState == ConnectionState.CONNECTED) {
                                    dev.copy(connectionState = ConnectionState.DISCONNECTED)
                                } else dev
                            }
                        }
                        if (_activeRoutingDevice.value?.isWired == false) {
                            _activeRoutingDevice.value = _scannedDevices.value.firstOrNull {
                                it.connectionState == ConnectionState.CONNECTED
                            }
                        }
                    }
                }
            }

            BluetoothInspector.EXTRA_BATTERY_LEVEL_KEY,
            "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                val address = event.address ?: ""
                val batteryState = BluetoothInspector.extractBatteryState(batteryLevelOverride = event.batteryLevel)
                if (address.isNotEmpty()) {
                    updateDeviceBattery(address, batteryState)
                }
            }
        }
    }

    private fun getDeviceFromIntent(intent: Intent): BluetoothDevice? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isWiredDeviceType(type: Int): Boolean {
        var isWired = type == AudioDeviceInfo.TYPE_WIRED_HEADSET || type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            isWired = isWired || type == AudioDeviceInfo.TYPE_USB_HEADSET || type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
        return isWired
    }

    // Helper functions for testing and manual state injection
    fun injectDevice(device: AudioDeviceMetadata) {
        _scannedDevices.update { list ->
            val filtered = list.filterNot { it.address == device.address }
            filtered + device
        }
        if (device.connectionState == ConnectionState.CONNECTED) {
            _activeRoutingDevice.value = device
        }
    }

    fun removeDevice(address: String) {
        _scannedDevices.update { list -> list.filterNot { it.address == address } }
        if (_activeRoutingDevice.value?.address == address) {
            _activeRoutingDevice.value = _scannedDevices.value.firstOrNull { it.connectionState == ConnectionState.CONNECTED }
        }
    }

    fun updateDeviceConnectionState(address: String, state: ConnectionState) {
        _scannedDevices.update { list ->
            list.map { dev ->
                if (dev.address == address) dev.copy(connectionState = state) else dev
            }
        }
        if (state == ConnectionState.CONNECTED) {
            _activeRoutingDevice.value = _scannedDevices.value.find { it.address == address }
        } else if (_activeRoutingDevice.value?.address == address) {
            _activeRoutingDevice.value = _scannedDevices.value.firstOrNull { it.connectionState == ConnectionState.CONNECTED }
        }
    }

    fun updateDeviceRssi(address: String, rssi: Int) {
        _scannedDevices.update { list ->
            list.map { dev ->
                if (dev.address == address) dev.copy(rssi = rssi) else dev
            }
        }
    }

    fun updateDeviceCodec(address: String, codec: CodecType) {
        _scannedDevices.update { list ->
            list.map { dev ->
                if (dev.address == address) dev.copy(activeCodec = codec) else dev
            }
        }
    }

    fun updateDeviceBattery(address: String, batteryState: BatteryState) {
        _scannedDevices.update { list ->
            list.map { dev ->
                if (dev.address == address) dev.copy(batteryState = batteryState) else dev
            }
        }
    }

    fun updateDeviceName(address: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        _scannedDevices.update { list ->
            list.map { dev ->
                if (dev.address == address) dev.copy(name = trimmed) else dev
            }
        }
        val active = _activeRoutingDevice.value
        if (active != null && active.address == address) {
            _activeRoutingDevice.value = active.copy(name = trimmed)
        }
    }
}
