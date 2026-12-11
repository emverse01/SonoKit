package com.android.sonokit.driver

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.ContactsContract
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Processes real AirPods 0x17 head-tracking IMU packets (`>= 70` bytes) and detects
 * Nod ("Yes") and Shake ("No") gestures with smoothing, peak/trough rhythm scoring,
 * axis isolation, optional audio confirmation tones, repeated TTS caller-name
 * announcement, and cross-Android Telecom / AudioManager call integration.
 */
class AirPodsHeadGestureEngine(
    private val context: Context,
    private val onStartHeadTrackingRequest: suspend () -> Unit,
    private val onStopHeadTrackingRequest: suspend () -> Unit,
    private val onGestureEvent: (String) -> Unit,
    private val isAudioConnectedForCalls: () -> Boolean = { true },
    private val onActiveCallStateChanged: (Boolean) -> Unit = {},
    private val supportsHeadGestures: () -> Boolean = { true }
) {
    companion object {
        private const val TAG = "AirPodsHeadGesture"
        private const val CALIBRATION_SAMPLE_COUNT = 10
        private const val ORIENTATION_OFFSET = 5500

        private const val DIRECTION_CHANGE_SENSITIVITY = 100
        private const val FAST_MOVEMENT_THRESHOLD = 300.0
        private const val MIN_REQUIRED_EXTREMES = 2
        private const val MAX_REQUIRED_EXTREMES = 3
        private const val MAX_VALID_ORIENTATION_VALUE = 6000
        private const val PEAK_THRESHOLD = 240
        private const val RHYTHM_CONSISTENCY_THRESHOLD = 0.5
        private const val MIN_CONFIDENCE_THRESHOLD = 0.50
        private const val GESTURE_WINDOW_MS = 2500L
    }

    data class HeadOrientationSample(
        val pitchDegrees: Float = 0f,
        val yawDegrees: Float = 0f,
        val horizontalAccel: Float = 0f,
        val verticalAccel: Float = 0f
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _orientationSample = MutableStateFlow(HeadOrientationSample())
    val orientationSample: StateFlow<HeadOrientationSample> = _orientationSample.asStateFlow()

    private val _isTestingGestures = MutableStateFlow(false)
    val isTestingGestures: StateFlow<Boolean> = _isTestingGestures.asStateFlow()

    private val calibrationSamples = mutableListOf<Triple<Int, Int, Int>>()
    private var isCalibrated = false
    private var o1Neutral = 19000
    private var o2Neutral = 0
    private var o3Neutral = 0
    private var lastRawO1 = 0
    private var lastRawO2 = 0
    private var lastRawO3 = 0
    private var hasRawOrientation = false

    private val horizontalBuffer = Collections.synchronizedList(ArrayList<Double>())
    private val verticalBuffer = Collections.synchronizedList(ArrayList<Double>())
    private val horizontalAvgBuffer = Collections.synchronizedList(ArrayList<Double>())
    private val verticalAvgBuffer = Collections.synchronizedList(ArrayList<Double>())

    private val horizontalPeaks = CopyOnWriteArrayList<Triple<Int, Double, Long>>()
    private val horizontalTroughs = CopyOnWriteArrayList<Triple<Int, Double, Long>>()
    private val verticalPeaks = CopyOnWriteArrayList<Triple<Int, Double, Long>>()
    private val verticalTroughs = CopyOnWriteArrayList<Triple<Int, Double, Long>>()

    private val peakIntervals = Collections.synchronizedList(ArrayList<Double>())
    private val movementSpeedIntervals = Collections.synchronizedList(ArrayList<Long>())

    private var horizontalIncreasing: Boolean? = null
    private var verticalIncreasing: Boolean? = null
    private var lastPeakTime = 0L

    @Volatile
    var headGesturesEnabled: Boolean = true
    @Volatile
    var announceCallerEnabled: Boolean = true
    @Volatile
    private var isRunningDetection = false
    @Volatile
    private var isInCall = false
    @Volatile
    private var isRinging = false
    @Volatile
    private var lastIncomingPhoneNumber: String? = null
    @Volatile
    private var resolvedCallerAnnouncement: String = "Incoming call"

    private var detectionJob: Job? = null
    private var callerAnnounceJob: Job? = null
    private var gestureCallback: ((Boolean) -> Unit)? = null

    private var telephonyRegistered = false
    private var telephonyCallback: Any? = null
    @Suppress("DEPRECATION")
    private var legacyPhoneStateListener: PhoneStateListener? = null
    private var audioModeListener: Any? = null
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false
    private var ttsFocusRequest: Any? = null
    private val utteranceDeferreds = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    @Volatile
    private var didMuteRingtoneForCall = false
    @Volatile
    private var savedRingerMode: Int? = null
    @Volatile
    private var savedRingWasMuted: Boolean = false

    init {
        repeat(3) {
            horizontalAvgBuffer.add(0.0)
            verticalAvgBuffer.add(0.0)
        }
    }

    fun isInCallState(): Boolean {
        if (isInCall) return true
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            am.mode == AudioManager.MODE_IN_CALL || am.mode == AudioManager.MODE_IN_COMMUNICATION
        } catch (_: Throwable) {
            false
        }
    }

    fun isRingingState(): Boolean = isRinging

    fun recheckTelephonyPermission() {
        registerTelephonyIfPermitted()
    }

    fun registerTelephonyIfPermitted() {
        registerAudioModeListener()
        if (telephonyRegistered) return
        val hasPhoneState = try {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
                PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        if (!hasPhoneState) return

        val tm = try {
            context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        } catch (_: Throwable) {
            null
        } ?: return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && telephonyCallback == null) {
                val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) {
                        handleCallStateChange(state, null)
                    }
                }
                tm.registerTelephonyCallback(context.mainExecutor, cb)
                telephonyCallback = cb
            }

            // PhoneStateListener() creates an internal Handler bound to Looper.myLooper(),
            // so instantiate and attach it on the Main Looper when called from Dispatchers.IO.
            val mainLooper = try { Looper.getMainLooper() } catch (_: Throwable) { null }
            val registerLegacyListener = {
                if (legacyPhoneStateListener == null) {
                    try {
                        @Suppress("DEPRECATION")
                        val listener = object : PhoneStateListener() {
                            @Deprecated("Deprecated in Java")
                            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                                handleCallStateChange(state, phoneNumber)
                            }
                        }
                        @Suppress("DEPRECATION")
                        tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
                        legacyPhoneStateListener = listener
                    } catch (e: Throwable) {
                        Log.d(TAG, "PhoneStateListener registration skipped: ${e.message}")
                    }
                }
            }
            if (mainLooper != null && Looper.myLooper() != mainLooper) {
                Handler(mainLooper).post(registerLegacyListener)
            } else {
                registerLegacyListener()
            }
            telephonyRegistered = true
        } catch (e: Throwable) {
            Log.d(TAG, "Telephony callback registration skipped: ${e.message}")
        }
    }

    private fun registerAudioModeListener() {
        if (audioModeListener != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val listener = AudioManager.OnModeChangedListener { mode ->
                val active = mode == AudioManager.MODE_IN_CALL ||
                    mode == AudioManager.MODE_IN_COMMUNICATION ||
                    isInCall
                onActiveCallStateChanged(active)
            }
            am.addOnModeChangedListener(context.mainExecutor, listener)
            audioModeListener = listener
        } catch (_: Throwable) {
        }
    }

    private fun handleCallStateChange(state: Int, phoneNumber: String?) {
        if (!phoneNumber.isNullOrBlank()) {
            lastIncomingPhoneNumber = phoneNumber
            resolvedCallerAnnouncement = buildCallerAnnouncement(phoneNumber)
        }
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> {
                val firstRinging = !isRinging
                isRinging = true
                if (!isInCall && headGesturesEnabled && !isRunningDetection) {
                    startDetection(stopImuAfter = true) { accepted ->
                        if (accepted) {
                            onGestureEvent("Nod Detected (Answer Call)")
                            answerRingingCall()
                        } else {
                            onGestureEvent("Shake Detected (Decline Call)")
                            rejectRingingCall()
                        }
                    }
                }
                if (firstRinging && announceCallerEnabled && isAudioConnectedForCalls()) {
                    startCallerAnnouncementLoop()
                }
            }
            TelephonyManager.CALL_STATE_OFFHOOK -> {
                val wasActive = isInCall
                isRinging = false
                isInCall = true
                stopCallerAnnouncementLoop()
                stopDetection(stopImu = true)
                if (!wasActive) {
                    onActiveCallStateChanged(true)
                }
            }
            TelephonyManager.CALL_STATE_IDLE -> {
                val wasActive = isInCall
                isRinging = false
                isInCall = false
                lastIncomingPhoneNumber = null
                resolvedCallerAnnouncement = "Incoming call"
                stopCallerAnnouncementLoop()
                if (!_isTestingGestures.value) {
                    stopDetection(stopImu = true)
                }
                if (wasActive) {
                    onActiveCallStateChanged(isInCallState())
                }
            }
        }
    }

    private fun startCallerAnnouncementLoop() {
        if (callerAnnounceJob?.isActive == true) return
        callerAnnounceJob = scope.launch {
            // Brief wait so PhoneStateListener delivers incoming phoneNumber alongside TelephonyCallback
            delay(250L)
            if (!isRinging || !announceCallerEnabled || !isAudioConnectedForCalls()) return@launch
            suppressRingtoneForAnnouncement()
            ensureTtsInitialized()
            var waited = 0
            while (!ttsReady && waited < 2000 && isActive && isRinging) {
                delay(100L)
                waited += 100
            }
            while (isActive && isRinging && announceCallerEnabled && isAudioConnectedForCalls()) {
                val num = lastIncomingPhoneNumber
                val phrase = buildCallerAnnouncement(num)
                speakAnnouncementAndWait(phrase)
                if (!isActive || !isRinging) break
                delay(1500L)
            }
        }
    }

    private fun stopCallerAnnouncementLoop() {
        callerAnnounceJob?.cancel()
        callerAnnounceJob = null
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        utteranceDeferreds.values.forEach { it.complete(Unit) }
        utteranceDeferreds.clear()
        abandonTtsAudioFocus()
        restoreRingtoneAfterCall()
    }

    private fun suppressRingtoneForAnnouncement() {
        if (didMuteRingtoneForCall) return
        if (!announceCallerEnabled || !isAudioConnectedForCalls()) return
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val hasPolicyAccess = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                nm?.isNotificationPolicyAccessGranted == true
            if (!hasPolicyAccess) {
                Log.d(TAG, "Notification Policy access not granted; skipping temporary ringtone mute")
                return
            }
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val currentRinger = am.ringerMode
            if (currentRinger != AudioManager.RINGER_MODE_NORMAL) {
                return
            }
            val alreadyMuted = am.isStreamMute(AudioManager.STREAM_RING)
            savedRingerMode = currentRinger
            savedRingWasMuted = alreadyMuted
            if (!alreadyMuted) {
                try {
                    am.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
                } catch (_: Throwable) {
                }
                if (!am.isStreamMute(AudioManager.STREAM_RING)) {
                    am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                }
            }
            didMuteRingtoneForCall = true
            Log.d(TAG, "Suppressed STREAM_RING during caller TTS announcement")
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to suppress ringtone for caller announcement: ${e.message}")
        }
    }

    private fun restoreRingtoneAfterCall() {
        if (!didMuteRingtoneForCall) return
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (am != null) {
                if (!savedRingWasMuted && am.isStreamMute(AudioManager.STREAM_RING)) {
                    try {
                        am.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0)
                    } catch (_: Throwable) {
                    }
                }
                val prevMode = savedRingerMode
                if (prevMode != null && am.ringerMode != prevMode) {
                    try {
                        am.ringerMode = prevMode
                    } catch (_: Throwable) {
                    }
                }
            }
            Log.d(TAG, "Restored STREAM_RING state after caller announcement")
        } catch (e: Throwable) {
            Log.w(TAG, "Failed restoring ringtone state: ${e.message}")
        } finally {
            didMuteRingtoneForCall = false
            savedRingerMode = null
            savedRingWasMuted = false
        }
    }

    private suspend fun ensureTtsInitialized() {
        if (tts != null) return
        withContext(Dispatchers.Main) {
            if (tts != null) return@withContext
            try {
                lateinit var engine: TextToSpeech
                engine = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        try {
                            engine.setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                            val langRes = engine.setLanguage(Locale.getDefault())
                            if (langRes == TextToSpeech.LANG_MISSING_DATA ||
                                langRes == TextToSpeech.LANG_NOT_SUPPORTED
                            ) {
                                engine.setLanguage(Locale.US)
                            }
                            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) = Unit
                                override fun onDone(utteranceId: String?) {
                                    utteranceId?.let { utteranceDeferreds.remove(it)?.complete(Unit) }
                                }
                                @Deprecated("Deprecated in Java")
                                override fun onError(utteranceId: String?) {
                                    utteranceId?.let { utteranceDeferreds.remove(it)?.complete(Unit) }
                                }
                                override fun onError(utteranceId: String?, errorCode: Int) {
                                    utteranceId?.let { utteranceDeferreds.remove(it)?.complete(Unit) }
                                }
                            })
                            ttsReady = true
                        } catch (e: Throwable) {
                            Log.w(TAG, "TTS configuration failed: ${e.message}")
                        }
                    } else {
                        Log.w(TAG, "TTS init returned status $status")
                    }
                }
                tts = engine
            } catch (e: Throwable) {
                Log.w(TAG, "Unable to initialize TextToSpeech: ${e.message}")
            }
        }
    }

    private suspend fun speakAnnouncementAndWait(text: String) {
        val engine = tts
        if (engine == null || !ttsReady) return
        val uttId = "sonokit_call_${SystemClock.uptimeMillis()}"
        val done = CompletableDeferred<Unit>()
        utteranceDeferreds[uttId] = done
        try {
            requestTtsAudioFocus()
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            val res = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, uttId)
            if (res == TextToSpeech.SUCCESS) {
                withTimeoutOrNull(12_000L) {
                    done.await()
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed speaking caller announcement: ${e.message}")
        } finally {
            utteranceDeferreds.remove(uttId)
        }
    }

    private fun requestTtsAudioFocus() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener { }
                .build()
            am.requestAudioFocus(req)
            ttsFocusRequest = req
        } catch (_: Throwable) {
        }
    }

    private fun abandonTtsAudioFocus() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            (ttsFocusRequest as? AudioFocusRequest)?.let { am.abandonAudioFocusRequest(it) }
        } catch (_: Throwable) {
        } finally {
            ttsFocusRequest = null
        }
    }

    internal fun buildCallerAnnouncement(
        phoneNumber: String?,
        includeHeadGestureHint: Boolean = headGesturesEnabled && supportsHeadGestures()
    ): String {
        val base = if (phoneNumber.isNullOrBlank()) {
            "Incoming call"
        } else {
            val contactName = lookupContactDisplayName(phoneNumber)
            if (!contactName.isNullOrBlank()) {
                "Call from $contactName"
            } else {
                val cleaned = phoneNumber.trim()
                val spacedDigits = cleaned.map { ch ->
                    if (ch.isDigit()) "$ch " else if (ch == '+') "plus " else ""
                }.joinToString("").trim()
                if (spacedDigits.isNotBlank()) "Call from $spacedDigits" else "Incoming call"
            }
        }
        return if (includeHeadGestureHint) {
            "$base. Nod your head to accept, or shake to decline."
        } else {
            base
        }
    }

    @SuppressLint("Range")
    private fun lookupContactDisplayName(phoneNumber: String): String? {
        val hasContacts = try {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        if (!hasContacts) return null
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.takeIf { it.isNotBlank() }
                } else null
            }
        } catch (e: Throwable) {
            Log.d(TAG, "Contact lookup skipped: ${e.message}")
            null
        }
    }

    fun startInteractiveGestureTest(onResult: (Boolean) -> Unit) {
        _isTestingGestures.value = true
        startDetection(stopImuAfter = false) { accepted ->
            _isTestingGestures.value = false
            onGestureEvent(if (accepted) "Nod Detected (Yes)" else "Shake Detected (No)")
            onResult(accepted)
        }
    }

    fun stopInteractiveGestureTest() {
        _isTestingGestures.value = false
        stopDetection(stopImu = false)
    }

    fun startDetection(stopImuAfter: Boolean = false, onGestureDetected: (Boolean) -> Unit) {
        if (isRunningDetection) return
        isRunningDetection = true
        gestureCallback = onGestureDetected
        clearGestureBuffers()

        detectionJob = scope.launch {
            try {
                onStartHeadTrackingRequest()
            } catch (_: Throwable) {
            }
            while (isActive && isRunningDetection) {
                delay(50L)
                val gesture = detectGesture()
                if (gesture != null) {
                    playConfirmationTone(gesture)
                    val cb = gestureCallback
                    stopDetection(stopImu = stopImuAfter)
                    cb?.invoke(gesture)
                    break
                }
            }
        }
    }

    fun stopDetection(stopImu: Boolean = false) {
        if (!isRunningDetection) return
        isRunningDetection = false
        detectionJob?.cancel()
        detectionJob = null
        gestureCallback = null
        if (stopImu) {
            scope.launch {
                try {
                    onStopHeadTrackingRequest()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun processHeadTrackingPacket(packet: ByteArray) {
        if (packet.size < 70) return

        val o1 = bytesToUnsignedInt(packet[43], packet[44])
        val o2 = bytesToUnsignedInt(packet[45], packet[46])
        val o3 = bytesToUnsignedInt(packet[47], packet[48])
        lastRawO1 = o1
        lastRawO2 = o2
        lastRawO3 = o3
        hasRawOrientation = true

        val horizontal = ByteBuffer.wrap(packet, 51, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt()
        val vertical = ByteBuffer.wrap(packet, 53, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt()

        if (!isCalibrated) {
            calibrationSamples.add(Triple(o1, o2, o3))
            if (calibrationSamples.size >= CALIBRATION_SAMPLE_COUNT) {
                calibrate()
            }
        } else {
            val (pitch, yaw) = calculateOrientation(o1, o2, o3)
            _orientationSample.value = HeadOrientationSample(
                pitchDegrees = pitch,
                yawDegrees = yaw,
                horizontalAccel = horizontal.toFloat(),
                verticalAccel = vertical.toFloat()
            )
        }

        if (headGesturesEnabled && isRunningDetection) {
            processAccelerometerSample(horizontal, vertical)
        }
    }

    private fun processAccelerometerSample(horizontal: Int, vertical: Int) {
        if (abs(horizontal) > MAX_VALID_ORIENTATION_VALUE || abs(vertical) > MAX_VALID_ORIENTATION_VALUE) {
            return
        }

        val smoothH = applySmoothing(horizontal.toDouble(), horizontalAvgBuffer)
        val smoothV = applySmoothing(vertical.toDouble(), verticalAvgBuffer)

        synchronized(horizontalBuffer) {
            horizontalBuffer.add(smoothH)
            if (horizontalBuffer.size > 100) horizontalBuffer.removeAt(0)
        }
        synchronized(verticalBuffer) {
            verticalBuffer.add(smoothV)
            if (verticalBuffer.size > 100) verticalBuffer.removeAt(0)
        }

        if (horizontalBuffer.size >= 4 && verticalBuffer.size >= 4) {
            val hVar = calculateVariance(horizontalBuffer.takeLast(4))
            val vVar = calculateVariance(verticalBuffer.takeLast(4))

            processDirectionChanges(
                buffer = horizontalBuffer,
                isIncreasing = horizontalIncreasing,
                variance = hVar,
                peaks = horizontalPeaks,
                troughs = horizontalTroughs
            )?.let { horizontalIncreasing = it }

            processDirectionChanges(
                buffer = verticalBuffer,
                isIncreasing = verticalIncreasing,
                variance = vVar,
                peaks = verticalPeaks,
                troughs = verticalTroughs
            )?.let { verticalIncreasing = it }
        }
    }

    private fun applySmoothing(value: Double, buffer: MutableList<Double>): Double {
        synchronized(buffer) {
            buffer.add(value)
            if (buffer.size > 3) buffer.removeAt(0)
            return buffer.average()
        }
    }

    private fun processDirectionChanges(
        buffer: List<Double>,
        isIncreasing: Boolean?,
        variance: Double,
        peaks: MutableList<Triple<Int, Double, Long>>,
        troughs: MutableList<Triple<Int, Double, Long>>
    ): Boolean? {
        if (buffer.size < 2) return isIncreasing
        val current = buffer.last()
        val prev = buffer[buffer.size - 2]
        var increasing = isIncreasing ?: (current > prev)
        val dynamicThreshold = max(50.0, min(DIRECTION_CHANGE_SENSITIVITY.toDouble(), variance / 3.0))
        val now = System.currentTimeMillis()
        val cutoff = now - GESTURE_WINDOW_MS
        peaks.removeAll { it.third < cutoff }
        troughs.removeAll { it.third < cutoff }

        if (increasing && current < prev - dynamicThreshold) {
            if (abs(prev) > PEAK_THRESHOLD) {
                peaks.add(Triple(buffer.size - 1, prev, now))
                recordPeakTiming(now)
            }
            increasing = false
        } else if (!increasing && current > prev + dynamicThreshold) {
            if (abs(prev) > PEAK_THRESHOLD) {
                troughs.add(Triple(buffer.size - 1, prev, now))
                recordPeakTiming(now)
            }
            increasing = true
        }
        return increasing
    }

    private fun recordPeakTiming(now: Long) {
        if (lastPeakTime > 0 && now - lastPeakTime <= GESTURE_WINDOW_MS) {
            val intervalSec = (now - lastPeakTime) / 1000.0
            val diffMs = now - lastPeakTime
            synchronized(peakIntervals) {
                peakIntervals.add(intervalSec)
                if (peakIntervals.size > 5) peakIntervals.removeAt(0)
            }
            synchronized(movementSpeedIntervals) {
                movementSpeedIntervals.add(diffMs)
                if (movementSpeedIntervals.size > 5) movementSpeedIntervals.removeAt(0)
            }
        } else if (now - lastPeakTime > GESTURE_WINDOW_MS) {
            synchronized(peakIntervals) { peakIntervals.clear() }
            synchronized(movementSpeedIntervals) { movementSpeedIntervals.clear() }
        }
        lastPeakTime = now
    }

    private fun calculateVariance(values: List<Double>): Double {
        if (values.size <= 1) return 0.0
        val mean = values.average()
        return values.map { (it - mean) * (it - mean) }.average()
    }

    private fun calculateRhythmConsistency(): Double {
        if (peakIntervals.size < 2) return 0.75
        val mean = peakIntervals.average()
        if (mean == 0.0) return 0.0
        val variances = peakIntervals.map { (it / mean - 1.0).pow(2.0) }
        return max(0.0, 1.0 - min(1.0, variances.average() / RHYTHM_CONSISTENCY_THRESHOLD))
    }

    private fun getRequiredExtremes(): Int {
        if (movementSpeedIntervals.isEmpty()) return MIN_REQUIRED_EXTREMES
        return if (movementSpeedIntervals.average() < FAST_MOVEMENT_THRESHOLD) {
            MAX_REQUIRED_EXTREMES
        } else {
            MIN_REQUIRED_EXTREMES
        }
    }

    private fun calculateConfidenceScore(
        extremes: List<Triple<Int, Double, Long>>,
        isVertical: Boolean
    ): Double {
        val req = getRequiredExtremes()
        if (extremes.size < req) return 0.0
        val recent = extremes.sortedBy { it.third }.takeLast(req)
        val avgAmp = recent.map { abs(it.second) }.average()
        val amplitudeFactor = min(1.0, avgAmp / 420.0)
        val rhythmFactor = calculateRhythmConsistency()
        val signs = recent.map { if (it.second > 0) 1 else -1 }
        val alternating = (1 until signs.size).all { signs[it] != signs[it - 1] }
        val alternationFactor = if (alternating) 1.0 else 0.5

        val isolationFactor = if (isVertical) {
            val horizVals = horizontalBuffer.takeLast(recent.size * 2)
            val horizAmp = if (horizVals.isEmpty()) 0.0 else horizVals.map { abs(it) }.average()
            min(1.0, avgAmp / (horizAmp + 0.1) * 1.2)
        } else {
            val vertVals = verticalBuffer.takeLast(recent.size * 2)
            val vertAmp = if (vertVals.isEmpty()) 0.0 else vertVals.map { abs(it) }.average()
            min(1.0, avgAmp / (vertAmp + 0.1) * 1.2)
        }

        return amplitudeFactor * 0.4 + rhythmFactor * 0.2 + alternationFactor * 0.2 + isolationFactor * 0.2
    }

    private fun detectGesture(): Boolean? {
        val cutoff = System.currentTimeMillis() - GESTURE_WINDOW_MS
        verticalPeaks.removeAll { it.third < cutoff }
        verticalTroughs.removeAll { it.third < cutoff }
        horizontalPeaks.removeAll { it.third < cutoff }
        horizontalTroughs.removeAll { it.third < cutoff }

        val req = getRequiredExtremes()
        if (verticalPeaks.size + verticalTroughs.size >= req) {
            val extremes = (verticalPeaks + verticalTroughs).sortedBy { it.third }
            if (calculateConfidenceScore(extremes, isVertical = true) >= MIN_CONFIDENCE_THRESHOLD) {
                clearGestureBuffers()
                return true
            }
        }
        if (horizontalPeaks.size + horizontalTroughs.size >= req) {
            val extremes = (horizontalPeaks + horizontalTroughs).sortedBy { it.third }
            if (calculateConfidenceScore(extremes, isVertical = false) >= MIN_CONFIDENCE_THRESHOLD) {
                clearGestureBuffers()
                return false
            }
        }
        return null
    }

    private fun calibrate() {
        if (calibrationSamples.size < 3) return
        val base1 = calibrationSamples[0].first
        val base2 = calibrationSamples[0].second
        val base3 = calibrationSamples[0].third
        o1Neutral = (base1 + calibrationSamples.map { signedDelta16(it.first, base1) }.average().roundToInt()) and 0xFFFF
        o2Neutral = (base2 + calibrationSamples.map { signedDelta16(it.second, base2) }.average().roundToInt()) and 0xFFFF
        o3Neutral = (base3 + calibrationSamples.map { signedDelta16(it.third, base3) }.average().roundToInt()) and 0xFFFF
        isCalibrated = true
    }

    fun recenterOrientation() {
        if (hasRawOrientation) {
            o1Neutral = lastRawO1
            o2Neutral = lastRawO2
            o3Neutral = lastRawO3
            isCalibrated = true
        } else {
            calibrationSamples.clear()
            isCalibrated = false
        }
        _orientationSample.value = HeadOrientationSample()
    }

    internal fun signedDelta16(value: Int, neutral: Int): Int {
        val diff = (value - neutral) and 0xFFFF
        return if (diff >= 32768) diff - 65536 else diff
    }

    internal fun calculateOrientation(o1: Int, o2: Int, o3: Int): Pair<Float, Float> {
        val o2Norm = signedDelta16(o2, o2Neutral)
        val o3Norm = signedDelta16(o3, o3Neutral)
        val pitch = (o2Norm + o3Norm) / 2f / 32000f * 180f
        val yaw = (o2Norm - o3Norm) / 2f / 32000f * 180f
        return pitch to yaw
    }

    internal fun bytesToUnsignedInt(b1: Byte, b2: Byte): Int {
        return ((b2.toInt() and 0xFF) shl 8) or (b1.toInt() and 0xFF)
    }

    private fun playConfirmationTone(isYes: Boolean) {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            toneGen.startTone(
                if (isYes) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK,
                160
            )
            scope.launch {
                delay(220L)
                try {
                    toneGen.release()
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    @SuppressLint("MissingPermission")
    fun answerRingingCall() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) ==
                PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                @Suppress("DEPRECATION")
                tm?.acceptRingingCall()
            } else {
                dispatchCallMediaKey(KeyEvent.KEYCODE_HEADSETHOOK)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed answering call via head gesture: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun rejectRingingCall() {
        endActiveCall()
    }

    @SuppressLint("MissingPermission")
    fun endActiveCall(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) ==
                    PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                    @Suppress("DEPRECATION")
                    if (tm?.endCall() == true) {
                        return true
                    }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "TelecomManager.endCall failed: ${e.message}")
            }
        }
        return dispatchCallMediaKey(KeyEvent.KEYCODE_ENDCALL) ||
            dispatchCallMediaKey(KeyEvent.KEYCODE_HEADSETHOOK)
    }

    private fun dispatchCallMediaKey(keyCode: Int): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun clearGestureBuffers() {
        horizontalBuffer.clear()
        verticalBuffer.clear()
        horizontalPeaks.clear()
        horizontalTroughs.clear()
        verticalPeaks.clear()
        verticalTroughs.clear()
        peakIntervals.clear()
        movementSpeedIntervals.clear()
        horizontalIncreasing = null
        verticalIncreasing = null
        lastPeakTime = 0L
    }

    fun resetCalibration() {
        calibrationSamples.clear()
        isCalibrated = false
        hasRawOrientation = false
        _orientationSample.value = HeadOrientationSample()
        clearGestureBuffers()
    }

    fun release() {
        stopCallerAnnouncementLoop()
        restoreRingtoneAfterCall()
        stopDetection(stopImu = false)
        try {
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
        ttsReady = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                (audioModeListener as? AudioManager.OnModeChangedListener)?.let {
                    am?.removeOnModeChangedListener(it)
                }
            } catch (_: Throwable) {
            }
            audioModeListener = null
        }
        if (telephonyRegistered) {
            try {
                val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (telephonyCallback as? TelephonyCallback)?.let { tm?.unregisterTelephonyCallback(it) }
                }
                @Suppress("DEPRECATION")
                legacyPhoneStateListener?.let { tm?.listen(it, PhoneStateListener.LISTEN_NONE) }
            } catch (_: Throwable) {
            }
            telephonyRegistered = false
        }
        scope.cancel()
    }
}
