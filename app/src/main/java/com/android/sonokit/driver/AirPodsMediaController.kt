package com.android.sonokit.driver

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Handles real-time Android media playback integration for AirPods:
 * 1. Smooth STREAM_MUSIC volume ducking (and optional pause/resume via transient AudioFocus + media keys) during Conversation Awareness.
 * 2. Smart In-Ear Detection pause/resume without fighting manual user play/pause actions.
 * 3. Stem press media key dispatch (Play/Pause, Next, Previous).
 */
class AirPodsMediaController(
    private val context: Context
) {
    companion object {
        private const val TAG = "AirPodsMediaController"
        private const val SELF_ACTION_IGNORE_MS = 800L
        private const val PLAYBACK_DEBOUNCE_MS = 300L
        private const val VOLUME_STEP_DELAY_MS = 45L
    }

    private val audioManager: AudioManager? = try {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    } catch (_: Throwable) {
        null
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var volumeTransitionJob: Job? = null
    private var conversationFocusRequest: Any? = null

    @Volatile
    private var initialVolume: Int? = null
    @Volatile
    private var pausedByConversationAwareness: Boolean = false

    @Volatile
    var iPausedTheMedia: Boolean = false
        private set

    @Volatile
    var userPlayedTheMedia: Boolean = false
        private set

    @Volatile
    var duckTargetPercent: Int = 44

    @Volatile
    var relativeDuckVolume: Boolean = true

    @Volatile
    var pauseMusicDuringConversation: Boolean = false

    private var lastSelfActionAt: Long = 0L
    private var lastPlaybackCallbackAt: Long = 0L
    private var playbackCallbackRegistered: Boolean = false

    private val playbackCallback: AudioManager.AudioPlaybackCallback? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                    val am = audioManager ?: return
                    val now = try {
                        SystemClock.uptimeMillis()
                    } catch (_: Throwable) {
                        System.currentTimeMillis()
                    }
                    if (now - lastPlaybackCallbackAt < PLAYBACK_DEBOUNCE_MS) {
                        lastPlaybackCallbackAt = now
                        return
                    }
                    lastPlaybackCallbackAt = now

                    if (now - lastSelfActionAt < SELF_ACTION_IGNORE_MS) {
                        return
                    }

                    val hasMediaConfig = configs?.any { cfg ->
                        val type = cfg.audioAttributes?.contentType
                        type == AudioAttributes.CONTENT_TYPE_MUSIC ||
                            type == AudioAttributes.CONTENT_TYPE_MOVIE ||
                            type == AudioAttributes.CONTENT_TYPE_SPEECH
                    } ?: false

                    if (hasMediaConfig && !iPausedTheMedia) {
                        userPlayedTheMedia = try {
                            am.isMusicActive
                        } catch (_: Throwable) {
                            false
                        }
                    }
                }
            }
        } else {
            null
        }

    fun initialize() {
        val am = audioManager ?: return
        if (playbackCallbackRegistered || playbackCallback == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val handler = try {
                    Looper.getMainLooper()?.let { Handler(it) }
                } catch (_: Throwable) {
                    null
                }
                am.registerAudioPlaybackCallback(playbackCallback, handler)
                playbackCallbackRegistered = true
            } catch (e: Throwable) {
                Log.d(TAG, "AudioPlaybackCallback registration skipped: ${e.message}")
            }
        }
    }

    @Synchronized
    fun onConversationStartSpeaking() {
        val am = audioManager ?: return
        try {
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val currentVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val baseVol = initialVolume ?: currentVol.also { initialVolume = it }
            val pct = duckTargetPercent.coerceIn(10, 85)
            val targetVol = if (relativeDuckVolume) {
                (baseVol * pct / 100).coerceIn(1.coerceAtMost(baseVol), maxVol)
            } else {
                val absVol = (maxVol * pct / 100).coerceIn(1, maxVol)
                if (baseVol > absVol) absVol else baseVol
            }
            if (currentVol != targetVol) {
                smoothVolumeTransition(currentVol, targetVol)
            }
            if (pauseMusicDuringConversation && !pausedByConversationAwareness && isMusicActive()) {
                pauseForConversationAwareness()
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed Conversation Awareness ducking: ${e.message}")
        }
    }

    @Synchronized
    fun updatePauseMediaSetting(pauseMedia: Boolean) {
        pauseMusicDuringConversation = pauseMedia
        if (pauseMedia && initialVolume != null && !pausedByConversationAwareness && isMusicActive()) {
            pauseForConversationAwareness()
        }
    }

    private fun pauseForConversationAwareness() {
        pausedByConversationAwareness = true
        requestTransientPauseAudioFocus()
        sendPause(force = true)
    }

    private fun requestTransientPauseAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener { }
                    .build()
                am.requestAudioFocus(req)
                conversationFocusRequest = req
            } catch (e: Throwable) {
                Log.d(TAG, "Transient AudioFocus request failed: ${e.message}")
            }
        }
    }

    private fun abandonTransientPauseAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                (conversationFocusRequest as? AudioFocusRequest)?.let { req ->
                    am.abandonAudioFocusRequest(req)
                }
            } catch (e: Throwable) {
                Log.d(TAG, "Abandon AudioFocus failed: ${e.message}")
            } finally {
                conversationFocusRequest = null
            }
        }
    }

    @Synchronized
    fun onConversationStopSpeaking() {
        val am = audioManager ?: return
        val saved = initialVolume
        initialVolume = null
        try {
            if (saved != null) {
                val currentVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                smoothVolumeTransition(currentVol, saved)
            }
            if (pausedByConversationAwareness) {
                pausedByConversationAwareness = false
                abandonTransientPauseAudioFocus()
                sendPlay(force = true)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed Conversation Awareness volume restore: ${e.message}")
        }
    }

    private fun smoothVolumeTransition(fromVolume: Int, toVolume: Int) {
        val am = audioManager ?: return
        volumeTransitionJob?.cancel()
        if (fromVolume == toVolume) {
            try {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, toVolume, 0)
            } catch (_: Throwable) {
            }
            return
        }
        volumeTransitionJob = scope.launch {
            val step = if (fromVolume < toVolume) 1 else -1
            var current = fromVolume
            while (current != toVolume) {
                current += step
                try {
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, current, 0)
                } catch (_: Throwable) {
                    break
                }
                delay(VOLUME_STEP_DELAY_MS)
            }
            try {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, toVolume, 0)
            } catch (_: Throwable) {
            }
        }
    }

    fun processEarDetectionTransition(
        wasPrimaryInEar: Boolean,
        wasSecondaryInEar: Boolean,
        primaryInEar: Boolean,
        secondaryInEar: Boolean,
        earDetectionEnabled: Boolean
    ) {
        if (!earDetectionEnabled) return
        val wasAnyInEar = wasPrimaryInEar || wasSecondaryInEar
        val nowAnyInEar = primaryInEar || secondaryInEar
        val wasBoth = wasPrimaryInEar && wasSecondaryInEar
        val nowBoth = primaryInEar && secondaryInEar
        val nowSingle = primaryInEar xor secondaryInEar

        if (!wasBoth && nowBoth) {
            userPlayedTheMedia = false
        } else if (wasBoth && nowSingle) {
            userPlayedTheMedia = false
        }

        if (!wasAnyInEar && nowAnyInEar) {
            if (isMusicActive()) {
                userPlayedTheMedia = true
            } else if (iPausedTheMedia) {
                sendPlay()
            }
            return
        }

        if (wasAnyInEar && !nowAnyInEar) {
            sendPause(force = true)
            return
        }

        if (!wasBoth && nowBoth) {
            if (iPausedTheMedia) {
                sendPlay()
            }
        } else if (wasBoth && !nowBoth) {
            sendPause()
        }
    }

    @Synchronized
    fun isMusicActive(): Boolean {
        return try {
            audioManager?.isMusicActive == true
        } catch (_: Throwable) {
            false
        }
    }

    @Synchronized
    fun sendPlayPause() {
        if (isMusicActive()) {
            sendPause(force = true)
        } else {
            sendPlay(force = true)
        }
    }

    @Synchronized
    fun sendNextTrack() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    @Synchronized
    fun sendPreviousTrack() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    @Synchronized
    fun sendPause(force: Boolean = false) {
        val active = isMusicActive()
        if (active && (!userPlayedTheMedia || force)) {
            iPausedTheMedia = true
            userPlayedTheMedia = false
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
        }
    }

    @Synchronized
    fun sendPlay(force: Boolean = false) {
        if (iPausedTheMedia || force) {
            userPlayedTheMedia = false
            iPausedTheMedia = false
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY)
        }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val am = audioManager ?: return
        try {
            val now = try {
                SystemClock.uptimeMillis()
            } catch (_: Throwable) {
                System.currentTimeMillis()
            }
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            lastSelfActionAt = now
        } catch (e: Throwable) {
            Log.w(TAG, "Failed dispatching media key $keyCode: ${e.message}")
        }
    }

    fun reset() {
        onConversationStopSpeaking()
        pausedByConversationAwareness = false
        iPausedTheMedia = false
        userPlayedTheMedia = false
    }

    fun release() {
        reset()
        volumeTransitionJob?.cancel()
        if (playbackCallbackRegistered && playbackCallback != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                audioManager?.unregisterAudioPlaybackCallback(playbackCallback)
            } catch (_: Throwable) {
            }
            playbackCallbackRegistered = false
        }
        scope.cancel()
    }
}
