package com.android.sonokit.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.InetAddress
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * LAN Transport for WiFi/Ethernet connected audio devices.
 * Uses mDNS (NSD) for discovery and HTTP/REST for control.
 *
 * Supported device types:
 * - LG Soundbars (2022+) via Audio Control API on port 8080
 * - Sony Audio Control API devices
 * - Denon/Marantz HEOS
 * - Yamaha MusicCast
 * - Custom REST APIs
 */
open class LanTransport(
    private val context: Context,
    private val serviceType: String = "_http._tcp.local.",
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) : Transport {

    private val TAG = "LanTransport"
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val discoveryListener = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(serviceType: String) {
            Log.d(TAG, "mDNS discovery started: $serviceType")
        }
        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
            if (!serviceInfo.serviceType.contains(serviceType)) return
            nsdManager.resolveService(serviceInfo, resolveListener)
        }
        override fun onServiceLost(serviceInfo: NsdServiceInfo) {
            Log.d(TAG, "Service lost: ${serviceInfo.serviceName}")
        }
        override fun onDiscoveryStopped(serviceType: String) {
            Log.d(TAG, "mDNS discovery stopped")
        }
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            Log.e(TAG, "Discovery start failed: $errorCode")
        }
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
            Log.e(TAG, "Discovery stop failed: $errorCode")
        }
    }

    private val resolveListener = object : NsdManager.ResolveListener {
        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            Log.e(TAG, "Resolve failed: ${serviceInfo.serviceName} - $errorCode")
        }
        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
            val host = serviceInfo.host ?: return
            val port = serviceInfo.port
            val name = serviceInfo.serviceName
            Log.d(TAG, "Resolved: $name at $host:$port")
            // Convert Map<String, ByteArray> to Map<String, String>
            val attrs = mutableMapOf<String, String>()
            serviceInfo.attributes.forEach { (k, v) ->
                attrs[k] = String(v)
            }
            onDeviceDiscovered(host, port, name, attrs)
        }
    }

    // State
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.DISCONNECTED)
    override val connectionState = _connectionState.asStateFlow()

    private var currentHost: InetAddress? = null
    private var currentPort: Int = -1
    private var currentDeviceName: String = ""
    private var currentDeviceInfo: Map<String, String> = emptyMap()

    // Callbacks
    private var onDeviceDiscoveredCallback: ((InetAddress, Int, String, Map<String, String>) -> Unit)? = null

    override val type: TransportType = TransportType.WIFI_LAN
    override val deviceAddress: String
        get() = currentHost?.hostAddress ?: "disconnected"

    override val isConnected: Boolean
        get() = _connectionState.value == ConnectionState.CONNECTED && currentHost != null

    fun setDeviceDiscoveredCallback(callback: (InetAddress, Int, String, Map<String, String>) -> Unit) {
        onDeviceDiscoveredCallback = callback
    }

    fun startDiscovery() {
        try {
            nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start discovery", e)
        }
    }

    fun stopDiscovery() {
        try {
            nsdManager.stopServiceDiscovery(discoveryListener)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop discovery", e)
        }
    }

    override suspend fun connect(): Boolean {
        return try {
            _connectionState.value = ConnectionState.CONNECTING

            // Test connection with a simple GET
            val testUrl = "http://${currentHost?.hostAddress}:$currentPort/"
            val request = Request.Builder().url(testUrl).method("HEAD", null).build()
            val response = okHttpClient.newCall(request).execute()
            response.close()

            if (response.isSuccessful) {
                _connectionState.value = ConnectionState.CONNECTED
                true
            } else {
                _connectionState.value = ConnectionState.ERROR
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Connection failed", e)
            _connectionState.value = ConnectionState.ERROR
            false
        }
    }

    override suspend fun disconnect() {
        currentHost = null
        currentPort = -1
        currentDeviceName = ""
        currentDeviceInfo = emptyMap()
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun sendCommand(command: ByteArray): ByteArray? {
        return try {
            val url = "http://${currentHost?.hostAddress}:$currentPort/api/command"
            val body = command.toRequestBody("application/octet-stream".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(body)
                .build()
            val response = okHttpClient.newCall(request).execute()
            response.body?.bytes()
        } catch (e: Exception) {
            Log.e(TAG, "Send command failed", e)
            _connectionState.value = ConnectionState.ERROR
            null
        }
    }

    override suspend fun sendCommandAsync(command: ByteArray) {
        CoroutineScope(Dispatchers.IO).launch {
            sendCommand(command)
        }
    }

    // Convenience methods for REST APIs (LG, Sony, etc.)
    suspend fun sendGet(path: String): String? {
        return try {
            val url = "http://${currentHost?.hostAddress}:$currentPort$path"
            val request = Request.Builder().url(url).get().build()
            val response = okHttpClient.newCall(request).execute()
            response.body?.string()
        } catch (e: Exception) {
            Log.e(TAG, "GET $path failed", e)
            null
        }
    }

    suspend fun sendPost(path: String, jsonBody: String): String? {
        return try {
            val url = "http://${currentHost?.hostAddress}:$currentPort$path"
            val body = jsonBody.toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(url).post(body).build()
            val response = okHttpClient.newCall(request).execute()
            response.body?.string()
        } catch (e: Exception) {
            Log.e(TAG, "POST $path failed", e)
            null
        }
    }

    suspend fun sendPut(path: String, jsonBody: String): String? {
        return try {
            val url = "http://${currentHost?.hostAddress}:$currentPort$path"
            val body = jsonBody.toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(url).put(body).build()
            val response = okHttpClient.newCall(request).execute()
            response.body?.string()
        } catch (e: Exception) {
            Log.e(TAG, "PUT $path failed", e)
            null
        }
    }

    // Device targeting
    fun setTargetDevice(host: InetAddress, port: Int, name: String, info: Map<String, String> = emptyMap()) {
        currentHost = host
        currentPort = port
        currentDeviceName = name
        currentDeviceInfo = info
    }

    private fun onDeviceDiscovered(host: InetAddress, port: Int, name: String, attributes: Map<String, String>) {
        onDeviceDiscoveredCallback?.invoke(host, port, name, attributes)
    }
}

/**
 * LG Soundbar specific LAN transport (2022+ models with Audio Control API)
 */
class LgSoundbarLanTransport(context: Context) : LanTransport(context, "_http._tcp.local.") {

    companion object {
        private const val AUDIO_CTRL_PORT = 8080
        private const val BASE_PATH = "/audio"
    }

    suspend fun getVolume(): Int? {
        val response = sendGet("$BASE_PATH/volume")
        return response?.let { org.json.JSONObject(it).optInt("volume", -1) }?.takeIf { it >= 0 }
    }

    suspend fun setVolume(volume: Int): Boolean {
        val json = org.json.JSONObject().put("volume", volume.coerceIn(0, 100)).toString()
        val response = sendPut("$BASE_PATH/volume", json)
        return response != null
    }

    suspend fun getSoundMode(): String? {
        return sendGet("$BASE_PATH/sound_mode")
    }

    suspend fun setSoundMode(mode: String): Boolean {
        val json = org.json.JSONObject().put("sound_mode", mode).toString()
        val response = sendPut("$BASE_PATH/sound_mode", json)
        return response != null
    }

    suspend fun getPowerState(): String? {
        return sendGet("$BASE_PATH/power")
    }

    suspend fun setPowerState(on: Boolean): Boolean {
        val json = org.json.JSONObject().put("power", if (on) "on" else "off").toString()
        val response = sendPut("$BASE_PATH/power", json)
        return response != null
    }

    suspend fun getInput(): String? {
        return sendGet("$BASE_PATH/input")
    }

    suspend fun setInput(input: String): Boolean {
        val json = org.json.JSONObject().put("input", input).toString()
        val response = sendPut("$BASE_PATH/input", json)
        return response != null
    }

    // Surround/Atmos controls
    suspend fun getSurroundMode(): String? {
        return sendGet("$BASE_PATH/surround_mode")
    }

    suspend fun setSurroundMode(mode: String): Boolean {
        val json = org.json.JSONObject().put("surround_mode", mode).toString()
        val response = sendPut("$BASE_PATH/surround_mode", json)
        return response != null
    }

    // AI Room Calibration (2023+)
    suspend fun startRoomCalibration(): Boolean {
        val response = sendPost("$BASE_PATH/calibration/start", "{}")
        return response != null
    }
}

/**
 * Sony Audio Control API transport (local network)
 */
class SonyAudioControlLanTransport(context: Context) : LanTransport(context, "_http._tcp.local.") {

    companion object {
        private const val BASE_PATH = "/sony/audio"
    }

    suspend fun getVolume(): Int? {
        val response = sendGet("$BASE_PATH/volume")
        return response?.let { org.json.JSONObject(it).optInt("volume", -1) }?.takeIf { it >= 0 }
    }

    suspend fun setVolume(volume: Int): Boolean {
        val json = org.json.JSONObject()
            .put("method", "setAudioVolume")
            .put("params", org.json.JSONArray().put(org.json.JSONObject()
                .put("volume", volume)
                .put("target", "speaker")
            ))
            .put("id", 1)
            .put("version", "1.0")
            .toString()
        val response = sendPost("$BASE_PATH", json)
        return response != null
    }

    suspend fun getSoundSettings(): String? {
        return sendGet("$BASE_PATH/soundSettings")
    }

    suspend fun setSoundSetting(key: String, value: String): Boolean {
        val json = org.json.JSONObject()
            .put("method", "setSoundSettings")
            .put("params", org.json.JSONArray().put(org.json.JSONObject().put(key, value)))
            .put("id", 1)
            .put("version", "1.0")
            .toString()
        val response = sendPost("$BASE_PATH", json)
        return response != null
    }
}