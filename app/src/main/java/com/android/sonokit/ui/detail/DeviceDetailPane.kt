package com.android.sonokit.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.scanner.AudioDeviceMetadata
import com.android.sonokit.ui.SonoKitUiState

@Composable
fun DeviceDetailPane(
    device: AudioDeviceMetadata?,
    uiState: SonoKitUiState,
    onBackClick: (() -> Unit)? = null,
    onAncModeChange: (AncMode) -> Unit = {},
    onSpatialAudioToggle: (Boolean) -> Unit = {},
    onHeadTrackingToggle: (Boolean) -> Unit = {},
    onStemSqueezeActionChange: (String) -> Unit = {},
    onConversationAwarenessToggle: (Boolean) -> Unit = {},
    onInEarDetectionToggle: (Boolean) -> Unit = {},
    onVoiceIsolationToggle: (Boolean) -> Unit = {},
    onLoudSoundReductionToggle: (Boolean) -> Unit = {},
    onDigitalCrownRotationChange: (String) -> Unit = {},
    onHeadGesturesToggle: (Boolean) -> Unit = {},
    onVolumeSwipeToggle: (Boolean) -> Unit = {},
    onAmbientSliderChange: (Float) -> Unit = {},
    onSonyLdacToggle: (Boolean) -> Unit = {},
    onSonyAncLevelChange: (Float) -> Unit = {},
    onSonySpeakToChatToggle: (Boolean) -> Unit = {},
    onSonySpeakToChatSensitivityChange: (String) -> Unit = {},
    onSonyAdaptiveSoundToggle: (Boolean) -> Unit = {},
    onBoseQuietModeToggle: (Boolean) -> Unit = {},
    onBoseAncLevelChange: (Float) -> Unit = {},
    onBoseMultiPointToggle: (Boolean) -> Unit = {},
    onJblAmbientAwareToggle: (Boolean) -> Unit = {},
    onJblTalkThruToggle: (Boolean) -> Unit = {},
    onJblGamingModeToggle: (Boolean) -> Unit = {},
    onJblFindMyRingerToggle: () -> Unit = {},
    onGenericVolumeTrimChange: (Float) -> Unit = {},
    onBoatBeastModeToggle: (Boolean) -> Unit = {},
    onBoatEnxModeToggle: (Boolean) -> Unit = {},
    onNoiseQuadMicEncToggle: (Boolean) -> Unit = {},
    onNoiseGamingModeToggle: (Boolean) -> Unit = {},
    onBoultCombatModeToggle: (Boolean) -> Unit = {},
    onBoultZenEncToggle: (Boolean) -> Unit = {},
    onIndianBrandLowLatencyToggle: (Boolean) -> Unit = {},
    onIndianBrandEncToggle: (Boolean) -> Unit = {},
    onEarbudsGestureActionChange: (String) -> Unit = {},
    onEarbudsConversationAwarenessToggle: (Boolean) -> Unit = {},
    onEarbudsInEarDetectionToggle: (Boolean) -> Unit = {},
    onEarbudsGameModeToggle: (Boolean) -> Unit = {},
    onHeadphonesAncLevelChange: (Float) -> Unit = {},
    onHeadbandWearingSensorToggle: (Boolean) -> Unit = {},
    onHighResLdacAptxToggle: (Boolean) -> Unit = {},
    onSpeakToChatToggle: (Boolean) -> Unit = {},
    onSpeakToChatSensitivityChange: (String) -> Unit = {},
    onSpeakerStereoPairToggle: () -> Unit = {},
    onSpeakerBassBoostToggle: (Boolean) -> Unit = {},
    onSpeakerLedModeChange: (String) -> Unit = {},
    onSpeakerGainTrimChange: (Float) -> Unit = {},
    onSpeakerMultiHostToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Device Header Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        onBackClick?.let { onClick ->
                            IconButton(onClick = onClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to List"
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        val nameUpper = device?.name?.uppercase() ?: ""
                        val isSpeaker = nameUpper.contains("SPEAKER") ||
                                nameUpper.contains("SRS-XB") || nameUpper.contains("FIELD") || nameUpper.contains("STONE") ||
                                nameUpper.contains("VIBE") || nameUpper.contains("FLEX") || nameUpper.contains("FLIP") ||
                                nameUpper.contains("CHARGE") || nameUpper.contains("TOWER") || nameUpper.contains("BASSBOX") ||
                                nameUpper.contains("ROAM") || nameUpper.contains("MUSICBOT") || nameUpper.contains("ROAR")

                        Icon(
                            imageVector = when {
                                isSpeaker -> Icons.Rounded.Speaker
                                device?.deviceType == DeviceType.AIRPODS4 || device?.deviceType == DeviceType.BOAT || device?.deviceType == DeviceType.BOULT -> Icons.Rounded.Headset
                                device?.deviceType == DeviceType.SONY_MDR || device?.deviceType == DeviceType.NOISE || device?.deviceType == DeviceType.INDIAN_BRAND -> Icons.Rounded.Headphones
                                device?.deviceType == DeviceType.WIRED -> Icons.Rounded.Cable
                                else -> Icons.Rounded.Headset
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = device?.name ?: "No Device Selected",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = device?.address ?: "Select a device from dashboard",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (device != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = { },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.BatteryFull,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(device.batteryState.displayString, style = MaterialTheme.typography.labelSmall) }
                        )

                        device.rssi?.let { rssiVal ->
                            AssistChip(
                                onClick = { },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.SignalCellularAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("$rssiVal dBm", style = MaterialTheme.typography.labelSmall) }
                            )
                        }

                        AssistChip(
                            onClick = { },
                            label = {
                                Text(
                                    text = device.activeCodec.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Brand & Product-Type Specific Device Controls
        if (device != null) {
            val nameUpper = device.name.uppercase()
            val isSpeaker = nameUpper.contains("SPEAKER") ||
                    nameUpper.contains("SRS-XB") || nameUpper.contains("FIELD") || nameUpper.contains("STONE") ||
                    nameUpper.contains("VIBE") || nameUpper.contains("FLEX") || nameUpper.contains("FLIP") ||
                    nameUpper.contains("CHARGE") || nameUpper.contains("TOWER") || nameUpper.contains("BASSBOX") ||
                    nameUpper.contains("ROAM") || nameUpper.contains("MUSICBOT") || nameUpper.contains("ROAR")

            val isHeadphonesOverEar = nameUpper.contains("HEADPHONES") || nameUpper.contains("OVER-EAR") ||
                    nameUpper.contains("MAX") || nameUpper.contains("ROCKERZ 450") || nameUpper.contains("TWO WIRELESS") ||
                    nameUpper.contains("QUIETCOMFORT ULTRA") || nameUpper.contains("LIVE 660") || nameUpper.contains("FX CHARGE") ||
                    nameUpper.contains("COLLAR") || nameUpper.contains("TANGENT") || nameUpper.contains("BLAST 1400") ||
                    nameUpper.contains("ZEB-DUKE") || nameUpper.contains("FANDANGOS")

            if (isSpeaker) {
                SpeakerControlLayout(
                    isStereoPairLinked = uiState.speakerStereoPairLinked,
                    outdoorBassBoost = uiState.speakerBassBoost,
                    ledMode = uiState.speakerLedMode,
                    gainTrimDb = uiState.speakerGainTrim,
                    multiHostEnabled = uiState.speakerMultiHostEnabled,
                    onStereoPairToggle = onSpeakerStereoPairToggle,
                    onOutdoorBassBoostToggle = onSpeakerBassBoostToggle,
                    onLedModeChange = onSpeakerLedModeChange,
                    onGainTrimChange = onSpeakerGainTrimChange,
                    onMultiHostToggle = onSpeakerMultiHostToggle
                )
            } else if (isHeadphonesOverEar && device.deviceType == DeviceType.GENERIC_BLUETOOTH) {
                HeadphonesControlLayout(
                    ancLevel = uiState.headphonesAncLevel,
                    headbandWearingSensor = uiState.headbandWearingSensor,
                    spatialAudioEnabled = uiState.spatialAudioEnabled,
                    headTrackingEnabled = uiState.airPodsHeadTracking,
                    highResLdacAptx = uiState.highResLdacAptx,
                    speakToChat = uiState.speakToChatEnabled,
                    speakToChatSensitivity = uiState.speakToChatSensitivity,
                    onAncLevelChange = onHeadphonesAncLevelChange,
                    onHeadbandWearingSensorToggle = onHeadbandWearingSensorToggle,
                    onSpatialAudioToggle = onSpatialAudioToggle,
                    onHeadTrackingToggle = onHeadTrackingToggle,
                    onHighResLdacAptxToggle = onHighResLdacAptxToggle,
                    onSpeakToChatToggle = onSpeakToChatToggle,
                    onSpeakToChatSensitivityChange = onSpeakToChatSensitivityChange
                )
            } else {
                when (device.deviceType) {
                    DeviceType.SAMSUNG -> SamsungDetailLayout(
                        currentAncMode = uiState.ancMode,
                        ambientLevel = uiState.sonyAncLevel,
                        voiceDetect = uiState.airPodsConversationAwareness,
                        gamingMode = uiState.earbudsGameMode,
                        inEarDetection = uiState.airPodsInEarDetection,
                        headGestures = uiState.airPodsHeadTracking,
                        batteryState = device.batteryState,
                        onAncModeChange = onAncModeChange,
                        onAmbientLevelChange = onSonyAncLevelChange,
                        onVoiceDetectToggle = onConversationAwarenessToggle,
                        onGamingModeToggle = onEarbudsGameModeToggle,
                        onInEarDetectionToggle = onInEarDetectionToggle,
                        onHeadGesturesToggle = onHeadTrackingToggle
                    )

                    DeviceType.SENNHEISER -> SennheiserDetailLayout(
                        currentAncMode = uiState.ancMode,
                        ambientLevel = uiState.sonyAncLevel,
                        highResAudio = uiState.sonyLdacHighRes,
                        smartPause = uiState.airPodsInEarDetection,
                        soundZones = uiState.sonyAdaptiveSoundControl,
                        batteryState = device.batteryState,
                        onAncModeChange = onAncModeChange,
                        onAmbientLevelChange = onSonyAncLevelChange,
                        onHighResAudioToggle = onSonyLdacToggle,
                        onSmartPauseToggle = onInEarDetectionToggle,
                        onSoundZonesToggle = onSonyAdaptiveSoundToggle
                    )

                    DeviceType.JBL_HARMAN, DeviceType.JBL_GALAXY -> JBLHarmanDetailLayout(
                        currentAncMode = uiState.ancMode,
                        ambientLevel = uiState.sonyAncLevel,
                        ambientAware = uiState.jblAmbientAware,
                        talkThru = uiState.jblTalkThru,
                        gamingMode = uiState.jblGamingMode,
                        findMyRingerActive = uiState.jblFindMyRingerActive,
                        batteryState = device.batteryState,
                        onAncModeChange = onAncModeChange,
                        onAmbientLevelChange = onSonyAncLevelChange,
                        onAmbientAwareToggle = onJblAmbientAwareToggle,
                        onTalkThruToggle = onJblTalkThruToggle,
                        onGamingModeToggle = onJblGamingModeToggle,
                        onFindMyRingerToggle = onJblFindMyRingerToggle
                    )

                    DeviceType.SOUNDCORE -> SoundcoreDetailLayout(
                        currentAncMode = uiState.ancMode,
                        ambientLevel = uiState.sonyAncLevel,
                        hearId = uiState.sonyLdacHighRes,
                        windNoiseReduction = uiState.airPodsConversationAwareness,
                        gamingMode = uiState.earbudsGameMode,
                        inEarDetection = uiState.airPodsInEarDetection,
                        batteryState = device.batteryState,
                        onAncModeChange = onAncModeChange,
                        onAmbientLevelChange = onSonyAncLevelChange,
                        onHearIdToggle = onSonyLdacToggle,
                        onWindNoiseToggle = onConversationAwarenessToggle,
                        onGamingModeToggle = onEarbudsGameModeToggle,
                        onInEarDetectionToggle = onInEarDetectionToggle
                    )

                    DeviceType.NOTHING_CMF -> NothingCMFDetailLayout(
                        currentAncMode = uiState.ancMode,
                        ambientLevel = uiState.sonyAncLevel,
                        lowLagMode = uiState.earbudsGameMode,
                        bassEnhanceLevel = 3.0f,
                        dualConnection = uiState.boseMultiPointEnabled,
                        inEarDetection = uiState.airPodsInEarDetection,
                        batteryState = device.batteryState,
                        onAncModeChange = onAncModeChange,
                        onAmbientLevelChange = onSonyAncLevelChange,
                        onLowLagModeToggle = onEarbudsGameModeToggle,
                        onDualConnectionToggle = onBoseMultiPointToggle,
                        onInEarDetectionToggle = onInEarDetectionToggle
                    )

                    DeviceType.ONEPLUS_OPPO -> OnePlusOppoDetailLayout(
                        currentAncMode = uiState.ancMode,
                        ambientLevel = uiState.sonyAncLevel,
                        goldenSound = uiState.sonyLdacHighRes,
                        gameMode = uiState.earbudsGameMode,
                        lhdcHighRes = uiState.highResLdacAptx,
                        dualConnection = uiState.boseMultiPointEnabled,
                        inEarDetection = uiState.airPodsInEarDetection,
                        batteryState = device.batteryState,
                        onAncModeChange = onAncModeChange,
                        onAmbientLevelChange = onSonyAncLevelChange,
                        onGoldenSoundToggle = onSonyLdacToggle,
                        onGameModeToggle = onEarbudsGameModeToggle,
                        onLhdcHighResToggle = onHighResLdacAptxToggle,
                        onDualConnectionToggle = onBoseMultiPointToggle,
                        onInEarDetectionToggle = onInEarDetectionToggle
                    )

                    DeviceType.REALME -> RealmeDetailLayout(
                        currentAncMode = uiState.ancMode,
                        ambientLevel = uiState.sonyAncLevel,
                        gameMode = uiState.earbudsGameMode,
                        dynamicBassBoost = uiState.speakerBassBoost,
                        batteryState = device.batteryState,
                        onAncModeChange = onAncModeChange,
                        onAmbientLevelChange = onSonyAncLevelChange,
                        onGameModeToggle = onEarbudsGameModeToggle,
                        onDynamicBassBoostToggle = onSpeakerBassBoostToggle
                    )

                    DeviceType.AUDIO_TECHNICA_MARSHALL_SKULLCANDY -> AudioTechnicaMarshallSkullcandyDetailLayout(
                        currentAncMode = uiState.ancMode,
                        ambientLevel = uiState.sonyAncLevel,
                        crusherHapticBass = 50.0f,
                        lowLatency = uiState.earbudsGameMode,
                        batteryState = device.batteryState,
                        onAncModeChange = onAncModeChange,
                        onAmbientLevelChange = onSonyAncLevelChange,
                        onCrusherHapticBassChange = {},
                        onLowLatencyToggle = onEarbudsGameModeToggle
                    )

                    DeviceType.AIRPODS4 -> {
                        val modelNameUpper = device?.name?.uppercase() ?: ""
                        val isBaseModel = modelNameUpper.contains("BASE") || modelNameUpper.contains("AIRPODS 3") || modelNameUpper.contains("AIRPODS 2") || modelNameUpper.contains("1ST GEN")
                        val isMax = modelNameUpper.contains("MAX")
                        val isAirPods5 = modelNameUpper.contains("AIRPODS 5")
                        val isPro3 = modelNameUpper.contains("PRO 3")
                        val isPro2 = modelNameUpper.contains("PRO 2")

                        val showNoiseCtrl = !isBaseModel
                        val showConvAwareness = !isBaseModel
                        val showVoiceIso = isAirPods5 || isPro3
                        val showLoudSoundRed = isPro2 || isPro3
                        val showDigiCrown = isMax
                        val showVolSwipe = !isMax && !modelNameUpper.contains("AIRPODS 3") && !modelNameUpper.contains("AIRPODS 2") && !modelNameUpper.contains("1ST GEN")
                        val showAmbSlider = isPro3

                        AirPods4DetailLayout(
                            currentAncMode = uiState.ancMode,
                            isSpatialAudioEnabled = uiState.spatialAudioEnabled,
                            isHeadTrackingEnabled = uiState.airPodsHeadTracking,
                            stemSqueezeAction = uiState.airPodsStemSqueezeAction,
                            conversationAwareness = uiState.airPodsConversationAwareness,
                            inEarDetection = uiState.airPodsInEarDetection,
                            leftBattery = device?.batteryState?.leftEarbud,
                            rightBattery = device?.batteryState?.rightEarbud,
                            caseBattery = device?.batteryState?.case,
                            singleBattery = device?.batteryState?.singleBattery,
                            hardwareModelName = device?.name ?: "AirPods",
                            voiceIsolationEnabled = uiState.airPodsVoiceIsolation,
                            loudSoundReductionEnabled = uiState.airPodsLoudSoundReduction,
                            digitalCrownRotation = uiState.airPodsDigitalCrownRotation,
                            headGesturesEnabled = uiState.airPodsHeadGestures,
                            volumeSwipeEnabled = uiState.airPodsVolumeSwipe,
                            ambientSliderLevel = uiState.airPodsAmbientSlider,
                            showNoiseControl = showNoiseCtrl,
                            showConversationAwareness = showConvAwareness,
                            showVoiceIsolation = showVoiceIso,
                            showLoudSoundReduction = showLoudSoundRed,
                            showDigitalCrown = showDigiCrown,
                            showVolumeSwipe = showVolSwipe,
                            showAmbientSlider = showAmbSlider,
                            onAncModeChange = onAncModeChange,
                            onSpatialAudioToggle = onSpatialAudioToggle,
                            onHeadTrackingToggle = onHeadTrackingToggle,
                            onStemSqueezeActionChange = onStemSqueezeActionChange,
                            onConversationAwarenessToggle = onConversationAwarenessToggle,
                            onInEarDetectionToggle = onInEarDetectionToggle,
                            onVoiceIsolationToggle = onVoiceIsolationToggle,
                            onLoudSoundReductionToggle = onLoudSoundReductionToggle,
                            onDigitalCrownRotationChange = onDigitalCrownRotationChange,
                            onHeadGesturesToggle = onHeadGesturesToggle,
                            onVolumeSwipeToggle = onVolumeSwipeToggle,
                            onAmbientSliderChange = onAmbientSliderChange
                        )
                    }

                    DeviceType.SONY_MDR -> SonyMdrDetailLayout(
                        ldacHighRes = uiState.sonyLdacHighRes,
                        ancLevel = uiState.sonyAncLevel,
                        speakToChat = uiState.sonySpeakToChat,
                        speakToChatSensitivity = uiState.sonySpeakToChatSensitivity,
                        adaptiveSoundControl = uiState.sonyAdaptiveSoundControl,
                        currentAncMode = uiState.ancMode,
                        onLdacToggle = onSonyLdacToggle,
                        onAncLevelChange = onSonyAncLevelChange,
                        onSpeakToChatToggle = onSonySpeakToChatToggle,
                        onSpeakToChatSensitivityChange = onSonySpeakToChatSensitivityChange,
                        onAdaptiveSoundToggle = onSonyAdaptiveSoundToggle,
                        onAncModeChange = onAncModeChange
                    )

                    DeviceType.BOSE -> BoseDetailLayout(
                        quietMode = uiState.boseQuietMode,
                        ancLevel = uiState.boseAncLevel,
                        multiPointEnabled = uiState.boseMultiPointEnabled,
                        onQuietModeToggle = onBoseQuietModeToggle,
                        onAncLevelChange = onBoseAncLevelChange,
                        onMultiPointToggle = onBoseMultiPointToggle
                    )

                    DeviceType.BOAT -> BoatDetailLayout(
                        beastMode = uiState.boatBeastMode,
                        enxMode = uiState.boatEnxMode,
                        currentAncMode = uiState.ancMode,
                        leftBattery = device.batteryState.leftEarbud,
                        rightBattery = device.batteryState.rightEarbud,
                        caseBattery = device.batteryState.case,
                        singleBattery = device.batteryState.singleBattery,
                        onBeastModeToggle = onBoatBeastModeToggle,
                        onEnxModeToggle = onBoatEnxModeToggle,
                        onAncModeChange = onAncModeChange
                    )

                    DeviceType.NOISE -> NoiseDetailLayout(
                        hyperSyncConnected = uiState.noiseHyperSync,
                        quadMicEnc = uiState.noiseQuadMicEnc,
                        gamingMode = uiState.noiseGamingMode,
                        batteryState = device.batteryState,
                        onQuadMicEncToggle = onNoiseQuadMicEncToggle,
                        onGamingModeToggle = onNoiseGamingModeToggle
                    )

                    DeviceType.BOULT -> BoultDetailLayout(
                        combatMode = uiState.boultCombatMode,
                        zenEnc = uiState.boultZenEnc,
                        batteryState = device.batteryState,
                        onCombatModeToggle = onBoultCombatModeToggle,
                        onZenEncToggle = onBoultZenEncToggle
                    )

                    DeviceType.INDIAN_BRAND -> IndianBrandDetailLayout(
                        device = device,
                        lowLatency = uiState.indianBrandLowLatency,
                        encEnabled = uiState.indianBrandEnc,
                        batteryState = device.batteryState,
                        onLowLatencyToggle = onIndianBrandLowLatencyToggle,
                        onEncToggle = onIndianBrandEncToggle
                    )

                    DeviceType.GENERIC_BLUETOOTH, DeviceType.WIRED -> Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        HeaderTelemetryCard(
                            batteryState = device.batteryState,
                            activeCodec = device.activeCodec
                        )
                        NoiseControlModule(
                            currentAncMode = uiState.ancMode,
                            ambientLevel = uiState.sonyAncLevel,
                            onAncModeChange = onAncModeChange,
                            onAmbientLevelChange = onSonyAncLevelChange
                        )
                        SmartHardwareToggles(
                            inEarDetection = uiState.airPodsInEarDetection,
                            conversationAwareness = uiState.airPodsConversationAwareness,
                            headGestures = uiState.airPodsHeadTracking,
                            lowLatency = uiState.earbudsGameMode,
                            multiPoint = uiState.boseMultiPointEnabled,
                            ledIndicator = true,
                            onInEarDetectionToggle = onInEarDetectionToggle,
                            onConversationAwarenessToggle = onConversationAwarenessToggle,
                            onHeadGesturesToggle = onHeadTrackingToggle,
                            onLowLatencyToggle = onEarbudsGameModeToggle,
                            onMultiPointToggle = onBoseMultiPointToggle,
                            onLedIndicatorToggle = {}
                        )
                        AudioTuningUniversalDspModule(
                            isHardwareEq = false,
                            audioBalance = uiState.audioBalance,
                            masterLimiterEnabled = uiState.masterLimiterEnabled,
                            masterLimiterThreshold = uiState.masterLimiterThreshold,
                            onHardwareEqToggle = {},
                            onBalanceChange = {},
                            onLimiterToggle = {},
                            onLimiterThresholdChange = {}
                        )
                    }
                }
            }
        }
    }
}
