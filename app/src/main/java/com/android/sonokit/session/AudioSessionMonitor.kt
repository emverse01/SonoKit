package com.android.sonokit.session

import android.content.Context
import android.media.AudioPlaybackConfiguration
import android.media.AudioManager
import android.os.Build
import android.util.Log
import com.android.sonokit.bluetooth.HiddenApiInit
import com.android.sonokit.dsp.AudioDspEngine
import com.android.sonokit.scanner.AudioDeviceMetadata
import com.android.sonokit.scanner.AudioDeviceScanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

data class AudioSessionState(
    val sessionId: Int = 0,
    val isPlaybackActive: Boolean = false,
    val activeDevice: AudioDeviceMetadata? = null,
    val isDspBound: Boolean = false,
    val dspError: String? = null
)

/**
 * Monitors system audio session changes and active media playback via [AudioManager.AudioPlaybackCallback].
 *
 * Automatically binds and re-configures [AudioDspEngine] when active audio streams,
 * session IDs, or audio device connections change.
 */
class AudioSessionMonitor(
    private val context: Context? = null,
    private var dspEngine: AudioDspEngine? = null,
    private val audioManager: AudioManager? = null,
    private val deviceScanner: AudioDeviceScanner? = null
) {
    companion object {
        private const val TAG = "AudioSessionMonitor"
    }

    private val monitorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val actualAudioManager: AudioManager? by lazy {
        audioManager ?: context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val _sessionState = MutableStateFlow(AudioSessionState())
    val sessionState: StateFlow<AudioSessionState> = _sessionState.asStateFlow()

    private var isMonitoring = false
    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null
    private var lastActiveSessionIds: Set<Int> = emptySet()

    init {
        // Observe scanner's active routing device changes
        deviceScanner?.activeRoutingDevice?.onEach { activeDevice ->
            onActiveDeviceChanged(activeDevice)
        }?.launchIn(monitorScope)
    }

    fun startMonitoring() {
        if (isMonitoring) return
        isMonitoring = true
        HiddenApiInit.ensureBluetoothExempted()
        Log.i(TAG, "Starting AudioSessionMonitor")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            actualAudioManager?.let { am ->
                playbackCallback = object : AudioManager.AudioPlaybackCallback() {
                    override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>?) {
                        handlePlaybackConfigChanged(configs)
                    }
                }
                playbackCallback?.let { cb ->
                    am.registerAudioPlaybackCallback(cb, null)
                }
                try {
                    handlePlaybackConfigChanged(am.activePlaybackConfigurations)
                } catch (e: Exception) {
                    Log.w(TAG, "Unable to read initial activePlaybackConfigurations: ${e.message}")
                }
            }
        }

        // Initialize DSP binding with initial session ID if available
        bindDspForCurrentState()
    }

    fun refreshActiveSessions() {
        HiddenApiInit.ensureBluetoothExempted()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                handlePlaybackConfigChanged(actualAudioManager?.activePlaybackConfigurations)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to refresh activePlaybackConfigurations: ${e.message}")
            }
        }
    }

    fun stopMonitoring() {
        if (!isMonitoring) return
        isMonitoring = false
        Log.i(TAG, "Stopping AudioSessionMonitor")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            actualAudioManager?.let { am ->
                playbackCallback?.let { cb ->
                    am.unregisterAudioPlaybackCallback(cb)
                }
            }
        }
        playbackCallback = null
    }

    fun bindDspEngine(engine: AudioDspEngine) {
        this.dspEngine = engine
        bindDspForCurrentState()
    }

    fun unbindDspEngine() {
        this.dspEngine = null
        _sessionState.update { it.copy(isDspBound = false) }
    }

    private fun handlePlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>?) {
        if (configs.isNullOrEmpty()) {
            lastActiveSessionIds = emptySet()
            _sessionState.update { it.copy(isPlaybackActive = false) }
            dspEngine?.syncActiveSessions(emptySet())
            return
        }

        val activeIds = mutableSetOf<Int>()
        var activeSessionId = _sessionState.value.sessionId
        var hasActivePlayback = false

        for (config in configs) {
            val sessionId = extractSessionId(config)
            if (sessionId > 0) {
                activeIds.add(sessionId)
                activeSessionId = sessionId
            }
            if (checkPlaybackActive(config)) {
                hasActivePlayback = true
            }
        }

        lastActiveSessionIds = activeIds
        Log.i(TAG, "Audio playback config updated: activeSessionIds=$activeIds, primary=$activeSessionId, activePlayback=$hasActivePlayback")
        dspEngine?.syncActiveSessions(activeIds)
        onAudioSessionChanged(activeSessionId, hasActivePlayback)
    }

    private fun extractSessionId(config: AudioPlaybackConfiguration): Int {
        return try {
            val method = config.javaClass.getMethod("getClientAudioSessionId")
            (method.invoke(config) as? Int) ?: 0
        } catch (_: Exception) {
            try {
                val method2 = config.javaClass.getMethod("getAudioSessionId")
                (method2.invoke(config) as? Int) ?: 0
            } catch (_: Exception) {
                0
            }
        }
    }

    private fun checkPlaybackActive(config: AudioPlaybackConfiguration): Boolean {
        return try {
            val method = config.javaClass.getMethod("getPlayerState")
            val state = (method.invoke(config) as? Int) ?: -1
            state == 2 // PLAYER_STATE_STARTED = 2
        } catch (_: Exception) {
            true
        }
    }

    fun onAudioSessionChanged(newSessionId: Int, isPlaybackActive: Boolean = true) {
        val oldSessionId = _sessionState.value.sessionId
        _sessionState.update {
            it.copy(
                sessionId = newSessionId,
                isPlaybackActive = isPlaybackActive
            )
        }

        if (oldSessionId != newSessionId) {
            Log.i(TAG, "Audio session ID changed from $oldSessionId to $newSessionId. Re-binding AudioDspEngine.")
            bindDspForCurrentState()
        }
    }

    fun onPlaybackStateChanged(isActive: Boolean) {
        _sessionState.update { it.copy(isPlaybackActive = isActive) }
        Log.i(TAG, "Media playback state changed: isActive=$isActive")
    }

    fun onActiveDeviceChanged(device: AudioDeviceMetadata?) {
        val oldDevice = _sessionState.value.activeDevice
        _sessionState.update { it.copy(activeDevice = device) }

        if (oldDevice?.address != device?.address) {
            Log.i(TAG, "Active audio device routing changed to: ${device?.name} (${device?.address}). Re-binding AudioDspEngine.")
            bindDspForCurrentState()
        }
    }

    private fun bindDspForCurrentState() {
        val engine = dspEngine ?: return
        val currentSessionId = _sessionState.value.sessionId

        try {
            engine.initializeDsp(currentSessionId)
            engine.syncActiveSessions(lastActiveSessionIds)
            _sessionState.update {
                it.copy(
                    isDspBound = true,
                    dspError = null
                )
            }
            Log.i(TAG, "Successfully bound AudioDspEngine to session $currentSessionId (active=$lastActiveSessionIds)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to bind AudioDspEngine to session $currentSessionId: ${e.message}", e)
            _sessionState.update {
                it.copy(
                    isDspBound = false,
                    dspError = e.message
                )
            }
        }
    }
}
