package com.android.sonokit.network

import android.content.Context
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.network.Transport
import com.android.sonokit.network.TransportType
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.net.InetSocketAddress
import java.net.StandardSocketOptions
import java.net.UnknownHostException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.SocketChannel
import java.nio.channels.UnresolvedAddressException
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

/**
 * LG Soundbar TCP Transport (Port 9741) with AES-256-CBC encryption.
 * Protocol reverse-engineered from python-temescal / aiotemescal.
 */
class LgSoundbarTcpTransport(
    private val context: Context,
    private val host: String,
    private val port: Int = 9741,
    private val lifecycle: Lifecycle? = null
) : Transport, LifecycleObserver {

    companion object {
        private const val TAG = "LgSoundbarTcpTransport"
        // Static key/IV from python-temescal (32-byte key, 16-byte IV)
        private const val AES_KEY = "T^&*J%^7tr~4^%^&I(o%^!jIJ__+a0 k"
        private const val AES_IV = "'%^Ur7gy$~t+f)%@"
        private const val PACKET_PREFIX = 0x10.toByte()
        private const val RECONNECT_BASE_DELAY_MS = 1000L
        private const val RECONNECT_MAX_DELAY_MS = 5000L
        private const val HEARTBEAT_INTERVAL_MS = 30000L
        private const val CONNECTION_TIMEOUT_MS = 10000L
        private const val IDLE_QUERY_INTERVAL_MS = 30000L
    }

    // Encryption
    private val cipher: Cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
    private val secretKey = SecretKeySpec(AES_KEY.toByteArray(StandardCharsets.UTF_8), "AES")
    private val ivSpec = IvParameterSpec(AES_IV.toByteArray(StandardCharsets.UTF_8))

    // Connection state
    private var socketChannel: SocketChannel? = null
    private val readBuffer = ByteBuffer.allocate(8192).order(ByteOrder.BIG_ENDIAN)
    private val writeMutex = Mutex()
    private val commandQueue = Channel<PendingCommand>(Channel.CONFLATED)
    private val responseCompleters = mutableMapOf<Int, CompletableDeferred<String>>()
    private val sequenceId = AtomicInteger(1)
    private val _isConnected = AtomicBoolean(false)
    private val _isConnecting = AtomicBoolean(false)
    private val _shouldReconnect = AtomicBoolean(true)
    private var reconnectAttempts = 0
    private var readerJob: Job? = null
    private var writerJob: Job? = null
    private var heartbeatJob: Job? = null
    private var idleQueryJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // State observation
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.DISCONNECTED)
    override val connectionState: kotlinx.coroutines.flow.StateFlow<ConnectionState> = _connectionState

    // Transport interface implementation
    override val type: TransportType = TransportType.WIFI_LAN
    override val deviceAddress: String = host

    override val isConnected: Boolean
        get() = _isConnected.get()

    init {
        lifecycle?.addObserver(this)
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    fun onDestroy() {
        scope.launch { disconnect() }
        scope.cancel()
    }

    override suspend fun connect(): Boolean {
        if (_isConnected.get() || _isConnecting.getAndSet(true)) {
            return _isConnected.get()
        }

        _connectionState.value = ConnectionState.CONNECTING

        return try {
            val channel = SocketChannel.open()
            channel.configureBlocking(false)
            // Set socket options before connecting
            channel.setOption(StandardSocketOptions.TCP_NODELAY, true)
            channel.setOption(StandardSocketOptions.SO_KEEPALIVE, true)
            // Connection timeout handled via connect() + finishConnect()

            val connected = channel.connect(InetSocketAddress(host, port))
            if (!connected) {
                // Wait for connection to complete
                val startTime = System.currentTimeMillis()
                while (!channel.finishConnect()) {
                    if (System.currentTimeMillis() - startTime > CONNECTION_TIMEOUT_MS) {
                        throw IOException("Connection timeout")
                    }
                    delay(10)
                }
            }

            // Set SO_TIMEOUT after connection is established
            channel.socket()?.soTimeout = CONNECTION_TIMEOUT_MS.toInt()

            socketChannel = channel
            _isConnected.set(true)
            _isConnecting.set(false)
            reconnectAttempts = 0
            _connectionState.value = ConnectionState.CONNECTED

            // Start reader/writer/heartbeat
            readerJob = scope.launch { readLoop() }
            writerJob = scope.launch { writeLoop() }
            heartbeatJob = scope.launch { heartbeatLoop() }
            idleQueryJob = scope.launch { idleQueryLoop() }

            // Request full state on connect (per aiotemescal behavior)
            requestStateRefresh()

            Log.i(TAG, "Connected to LG soundbar at $host:$port")
            true
        } catch (e: UnresolvedAddressException) {
            _isConnecting.set(false)
            _shouldReconnect.set(false)
            _connectionState.value = ConnectionState.ERROR
            Log.w(TAG, "Invalid or non-LAN host '$host' for LG Temescal TCP transport; skipping reconnect")
            false
        } catch (e: UnknownHostException) {
            _isConnecting.set(false)
            _shouldReconnect.set(false)
            _connectionState.value = ConnectionState.ERROR
            Log.w(TAG, "Unknown host '$host' for LG Temescal TCP transport; skipping reconnect")
            false
        } catch (e: Exception) {
            _isConnecting.set(false)
            _connectionState.value = ConnectionState.ERROR
            Log.e(TAG, "Connection failed", e)
            scheduleReconnect()
            false
        }
    }

    override suspend fun disconnect() {
        _shouldReconnect.set(false)
        _isConnected.set(false)
        readerJob?.cancel()
        writerJob?.cancel()
        heartbeatJob?.cancel()
        idleQueryJob?.cancel()
        try {
            socketChannel?.close()
        } catch (e: IOException) {
            Log.w(TAG, "Error closing socket", e)
        } finally {
            socketChannel = null
        }
        _connectionState.value = ConnectionState.DISCONNECTED
        // Complete pending commands with error
        responseCompleters.values.forEach { it.completeExceptionally(IOException("Disconnected")) }
        responseCompleters.clear()
        Log.i(TAG, "Disconnected from LG soundbar")
    }

    override suspend fun sendCommand(command: ByteArray): ByteArray? {
        if (!_isConnected.get()) return null
        val seq = sequenceId.getAndIncrement()
        val deferred = CompletableDeferred<String>()
        responseCompleters[seq] = deferred
        val packet = buildPacket(seq, command)
        commandQueue.send(PendingCommand(seq, packet))
        return try {
            val response = deferred.await()
            response.toByteArray(StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Command $seq failed", e)
            null
        }
    }

    override suspend fun sendCommandAsync(command: ByteArray) {
        val seq = sequenceId.getAndIncrement()
        val packet = buildPacket(seq, command)
        commandQueue.send(PendingCommand(seq, packet))
    }

    // Build encrypted packet: 0x10 + 4-byte BE length + encrypted JSON
    private fun buildPacket(seq: Int, payload: ByteArray): ByteArray {
        val json = String(payload, StandardCharsets.UTF_8)
        val encrypted = encrypt(json)
        val packet = ByteBuffer.allocate(1 + 4 + encrypted.size).order(ByteOrder.BIG_ENDIAN)
        packet.put(PACKET_PREFIX)
        packet.putInt(encrypted.size)
        packet.put(encrypted)
        return packet.array()
    }

    private fun encrypt(plaintext: String): ByteArray {
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec)
        return cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
    }

    private fun decrypt(ciphertext: ByteArray): String {
        cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec)
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    private suspend fun readLoop() {
        val buffer = ByteArray(8192)
        while (_isConnected.get()) {
            try {
                val read = socketChannel?.read(java.nio.ByteBuffer.wrap(buffer)) ?: break
                if (read <= 0) {
                    delay(10)
                    continue
                }
                processIncomingData(buffer, read)
            } catch (e: IOException) {
                if (_isConnected.get()) {
                    Log.w(TAG, "Read error", e)
                    handleDisconnect()
                }
                break
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected read error", e)
            }
        }
    }

    private fun processIncomingData(data: ByteArray, length: Int) {
        readBuffer.put(data, 0, length)
        readBuffer.flip()

        while (readBuffer.remaining() >= 5) { // prefix + length
            readBuffer.mark()
            val prefix = readBuffer.get()
            if (prefix != PACKET_PREFIX) {
                Log.w(TAG, "Invalid packet prefix: 0x${prefix.toInt().toString(16)}")
                readBuffer.reset()
                // Try to resync - find next 0x10
                while (readBuffer.hasRemaining() && readBuffer.get() != PACKET_PREFIX) {}
                if (!readBuffer.hasRemaining()) break
                readBuffer.position(readBuffer.position() - 1)
                continue
            }

            if (readBuffer.remaining() < 4) {
                readBuffer.reset()
                break
            }
            val payloadLength = readBuffer.getInt()
            if (readBuffer.remaining() < payloadLength) {
                readBuffer.reset()
                break
            }

            val encrypted = ByteArray(payloadLength)
            readBuffer.get(encrypted)
            try {
                val decrypted = decrypt(encrypted)
                handleResponse(decrypted)
            } catch (e: Exception) {
                Log.e(TAG, "Decryption failed", e)
            }
        }
        readBuffer.compact()
    }

    private fun handleResponse(json: String) {
        Log.d(TAG, "Received: $json")
        // Parse JSON to extract sequence ID and complete pending command
        // Format: {"seq":123,"cmd":"get","msg":"SPK_LIST_VIEW_INFO","data":{...}}
        try {
            val start = json.indexOf("\"seq\":")
            if (start >= 0) {
                val seqStart = start + 6
                val seqEnd = json.indexOf(",", seqStart)
                if (seqEnd > seqStart) {
                    val seq = json.substring(seqStart, seqEnd).toIntOrNull()
                    seq?.let { s ->
                        responseCompleters.remove(s)?.complete(json)
                    }
                }
            }
            // Also handle unsolicited updates (no seq)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse response", e)
        }
    }

    private suspend fun writeLoop() {
        while (_isConnected.get()) {
            val result = commandQueue.receiveCatching()
            if (result.isClosed) break
            val cmd = result.getOrNull() ?: continue
            writeMutex.withLock {
                try {
                    socketChannel?.write(java.nio.ByteBuffer.wrap(cmd.packet))
                } catch (e: IOException) {
                    Log.w(TAG, "Write failed", e)
                    handleDisconnect()
                    return@withLock
                }
            }
        }
    }

    private suspend fun heartbeatLoop() {
        while (_isConnected.get()) {
            delay(HEARTBEAT_INTERVAL_MS)
            if (_isConnected.get()) {
                // Send a lightweight query as heartbeat
                sendSimpleQuery("PLAY_INFO")
            }
        }
    }

    private suspend fun idleQueryLoop() {
        while (_isConnected.get()) {
            delay(IDLE_QUERY_INTERVAL_MS)
            if (_isConnected.get()) {
                // Per aiotemescal: query SPK_LIST_VIEW_INFO after 30s idle for silent devices
                sendSimpleQuery("SPK_LIST_VIEW_INFO")
            }
        }
    }

    private fun sendSimpleQuery(msgType: String) {
        val seq = sequenceId.getAndIncrement()
        val json = "{\"cmd\":\"get\",\"msg\":\"$msgType\",\"seq\":$seq}"
        try {
            val packet = buildPacket(seq, json.toByteArray(StandardCharsets.UTF_8))
            commandQueue.trySend(PendingCommand(seq, packet))
        } catch (e: Exception) {
            Log.w(TAG, "Failed to queue $msgType", e)
        }
    }

    private fun requestStateRefresh() {
        // Per aiotemescal: request full state on connect
        listOf("SPK_LIST_VIEW_INFO", "EQ_VIEW_INFO", "FUNC_VIEW_INFO", "SETTING_VIEW_INFO", "PRODUCT_INFO")
            .forEach { sendSimpleQuery(it) }
    }

    private fun handleDisconnect() {
        if (_isConnected.getAndSet(false)) {
            _connectionState.value = ConnectionState.DISCONNECTED
            _shouldReconnect.set(true)
            scheduleReconnect()
        }
    }

    private fun scheduleReconnect() {
        if (!_shouldReconnect.get()) return
        scope.launch {
            val delayMs = minOf(RECONNECT_BASE_DELAY_MS * (2.0.pow(reconnectAttempts.toDouble())).toLong(), RECONNECT_MAX_DELAY_MS)
            reconnectAttempts++
            Log.i(TAG, "Reconnecting in ${delayMs}ms (attempt $reconnectAttempts)")
            delay(delayMs)
            if (_shouldReconnect.get()) {
                connect()
            }
        }
    }

    // getTransportInfo is not in the Transport interface, keeping as custom method
    fun getTransportInfo(): String = "LG Soundbar TCP/$host:$port (AES-256-CBC)"

    private data class PendingCommand(val sequence: Int, val packet: ByteArray)
}