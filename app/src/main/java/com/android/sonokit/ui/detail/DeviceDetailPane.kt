package com.android.sonokit.ui.detail

import android.bluetooth.BluetoothAdapter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.driver.LgSoundbarCapabilities
import com.android.sonokit.driver.LgSoundbarTier
import com.android.sonokit.driver.SonyMdrCapabilities
import com.android.sonokit.driver.SonyTier
import com.android.sonokit.driver.SonyFormFactor
import com.android.sonokit.driver.SonyBatteryType
import com.android.sonokit.dsp.SpatialAudioMode
import com.android.sonokit.scanner.AudioDeviceMetadata
import com.android.sonokit.ui.SonoKitUiState
import com.android.sonokit.ui.detail.apple.AppleAirPodsSettingsScreen

@Composable
fun DeviceDetailPane(
    device: AudioDeviceMetadata?,
    uiState: SonoKitUiState,
    isDeviceConfigured: Boolean = false,
    onSaveDevice: (AudioDeviceMetadata) -> Unit = {},
    onForgetDevice: (AudioDeviceMetadata) -> Unit = {},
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
    onPersonalizedVolumeToggle: (Boolean) -> Unit = {},
    onSleepDetectionToggle: (Boolean) -> Unit = {},
    onAdaptiveAudioSliderChange: (Float) -> Unit = {},
    onAutomaticHeadDetectionToggle: (Boolean) -> Unit = {},
    onStemPressHoldActionsChange: (String, String) -> Unit = { _, _ -> },
    onListeningModeCycleChange: (Set<AncMode>) -> Unit = {},
    onOneBudAncToggle: (Boolean) -> Unit = {},
    onMicrophoneSelectionChange: (String) -> Unit = {},
    onPressHoldSpeedChange: (String) -> Unit = {},
    onPressHoldDurationChange: (String) -> Unit = {},
    onToneVolumeChange: (Int) -> Unit = {},
    onCaseChargingSoundsToggle: (Boolean) -> Unit = {},
    onConnectAutomaticallyChange: (Boolean) -> Unit = {},
    onTriggerVoiceAssistant: () -> Unit = {},
    onAccommodationToneChange: (String) -> Unit = {},
    onResetBalance: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onReconnectAirPodsLink: () -> Unit = {},
    onBalanceChange: (Float) -> Unit = {},
    onLimiterToggle: (Boolean) -> Unit = {},
    onLimiterThresholdChange: (Float) -> Unit = {},
    onSonyLdacToggle: (Boolean) -> Unit = {},
    onSonyAncLevelChange: (Float) -> Unit = {},
    onSonySpeakToChatToggle: (Boolean) -> Unit = {},
    onSonySpeakToChatSensitivityChange: (String) -> Unit = {},
    onSonySpeakToChatPauseTimeChange: (String) -> Unit = {},
    onSonyAdaptiveSoundControlToggle: (Boolean) -> Unit = {},
    onSonyAdaptiveSoundControlModeChange: (String) -> Unit = {},
    onSonyWearingDetectionToggle: (Boolean) -> Unit = {},
    onSonyQuickAttentionToggle: (Boolean) -> Unit = {},
    onSonyAutoNCOptimizerToggle: (Boolean) -> Unit = {},
    onSonyDseeToggle: (Boolean) -> Unit = {},
    onSonyDseeModeChange: (String) -> Unit = {},
    onSonySpatialSoundModeChange: (String) -> Unit = {},
    onSonyHeadTrackingToggle: (Boolean) -> Unit = {},
    onSonyEqPresetChange: (String) -> Unit = {},
    onSonyMultipointToggle: (Boolean) -> Unit = {},
    onSonyActiveMultipointDeviceChange: (Int) -> Unit = {},
    onSonyCodecPriorityChange: (String) -> Unit = {},
    onSonyButtonMappingChange: (String, String) -> Unit = { _, _ -> },
    onSonyAutoPowerOffChange: (String) -> Unit = {},
    onSonyVoiceGuidanceToggle: (Boolean) -> Unit = {},
    onSonyVoiceGuidanceLanguageChange: (String) -> Unit = {},
    onSonyNCAlertToggle: (Boolean) -> Unit = {},
    onSonyWindNoiseReductionToggle: (Boolean) -> Unit = {},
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
    onOpenSystemDsp: () -> Unit = {},
    onDisconnectAirPods: () -> Unit = {},
    onRenameAirPodsDevice: (String) -> Unit = {},
    onAirPodsStemCustomActionsChange: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onAirPodsCallControlFlippedChange: (Boolean) -> Unit = {},
    onAirPodsConversationAwarenessDuckConfigChange: (Int, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onAirPodsCustomEqChange: (Boolean, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onAirPodsStartHeadGestureTest: ((Boolean) -> Unit) -> Unit = {},
    onAirPodsStopHeadGestureTest: () -> Unit = {},
    onAirPodsOptimizedChargingToggle: (Boolean) -> Unit = {},
    onAirPodsVolumeSwipeDurationChange: (String) -> Unit = {},
    onAirPodsAllowOffListeningModeToggle: (Boolean) -> Unit = {},
    onOpenSoundSettings: () -> Unit = {},
    onAirPodsRecheckHeadGesturePermissions: () -> Unit = {},
    onAirPodsAnnounceCallsToggle: (Boolean) -> Unit = {},
    onAirPodsToggleCallMicMute: () -> Unit = {},
    onPlayAirPodsFindMySound: () -> Unit = {},
    onRefreshAirPodsFindMyLocation: () -> Unit = {},
    onOpenAirPodsFindMyMap: () -> Unit = {},
    onSelectAirPodsSpatialAudioMode: (SpatialAudioMode) -> Unit = {},
    onRecenterAirPodsSpatialAudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (device != null && device.deviceType == DeviceType.AIRPODS4) {
        AppleAirPodsSettingsScreen(
            device = device,
            uiState = uiState,
            isConfigured = isDeviceConfigured,
            onSaveDevice = { onSaveDevice(device) },
            onForgetDevice = { onForgetDevice(device) },
            onBackClick = onBackClick,
            onReconnectAirPodsLink = onReconnectAirPodsLink,
            onDisconnectAirPods = onDisconnectAirPods,
            onRenameDevice = onRenameAirPodsDevice,
            onAncModeChange = onAncModeChange,
            onStemPressHoldActionsChange = onStemPressHoldActionsChange,
            onListeningModeCycleChange = onListeningModeCycleChange,
            onStemCustomActionsChange = onAirPodsStemCustomActionsChange,
            onCallControlFlippedChange = onAirPodsCallControlFlippedChange,
            onDigitalCrownRotationChange = onDigitalCrownRotationChange,
            onPersonalizedVolumeToggle = onPersonalizedVolumeToggle,
            onConversationAwarenessToggle = onConversationAwarenessToggle,
            onConversationAwarenessDuckConfigChange = onAirPodsConversationAwarenessDuckConfigChange,
            onVoiceIsolationToggle = onVoiceIsolationToggle,
            onAdaptiveAudioSliderChange = onAdaptiveAudioSliderChange,
            onCustomEqChange = onAirPodsCustomEqChange,
            onOpenSystemDsp = onOpenSystemDsp,
            onSpatialAudioToggle = onSpatialAudioToggle,
            onHeadTrackingToggle = onHeadTrackingToggle,
            onBalanceChange = onBalanceChange,
            onResetBalance = onResetBalance,
            onInEarDetectionToggle = onInEarDetectionToggle,
            onAutomaticHeadDetectionToggle = onAutomaticHeadDetectionToggle,
            onConnectAutomaticallyChange = onConnectAutomaticallyChange,
            onMicrophoneSelectionChange = onMicrophoneSelectionChange,
            onSleepDetectionToggle = onSleepDetectionToggle,
            onHeadGesturesToggle = onHeadGesturesToggle,
            onStartHeadGestureTest = onAirPodsStartHeadGestureTest,
            onStopHeadGestureTest = onAirPodsStopHeadGestureTest,
            onOptimizedChargingToggle = onAirPodsOptimizedChargingToggle,
            onPressHoldSpeedChange = onPressHoldSpeedChange,
            onPressHoldDurationChange = onPressHoldDurationChange,
            onOneBudAncToggle = onOneBudAncToggle,
            onToneVolumeChange = onToneVolumeChange,
            onVolumeSwipeToggle = onVolumeSwipeToggle,
            onVolumeSwipeDurationChange = onAirPodsVolumeSwipeDurationChange,
            onCaseChargingSoundsToggle = onCaseChargingSoundsToggle,
            onAllowOffListeningModeToggle = onAirPodsAllowOffListeningModeToggle,
            onAnnounceCallsToggle = onAirPodsAnnounceCallsToggle,
            onToggleCallMicMute = onAirPodsToggleCallMicMute,
            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
            onOpenSoundSettings = onOpenSoundSettings,
            onRecheckHeadGesturePermissions = onAirPodsRecheckHeadGesturePermissions,
            onPlayFindMySound = onPlayAirPodsFindMySound,
            onRefreshFindMyLocation = onRefreshAirPodsFindMyLocation,
            onOpenFindMyMap = onOpenAirPodsFindMyMap,
            onSelectSpatialAudioMode = onSelectAirPodsSpatialAudioMode,
            onRecenterSpatialAudio = onRecenterAirPodsSpatialAudio,
            modifier = modifier
        )
        return
    }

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

                    if (device != null) {
                        FilledTonalButton(
                            onClick = {
                                if (isDeviceConfigured) onForgetDevice(device) else onSaveDevice(device)
                            },
                            colors = if (isDeviceConfigured) {
                                ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            } else {
                                ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color(0xFF1E8E3E),
                                    contentColor = Color.White
                                )
                            },
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isDeviceConfigured) "Forget" else "Save",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (device != null) {
                    val effectiveHeaderBattery = if (device.deviceType == DeviceType.AIRPODS4) {
                        uiState.airPodsBatteryStatus ?: device.batteryState
                    } else {
                        device.batteryState
                    }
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
                            label = { Text(effectiveHeaderBattery.displayString, style = MaterialTheme.typography.labelSmall) }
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
                        onSoundZonesToggle = onSonyAdaptiveSoundControlToggle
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

                    DeviceType.AIRPODS4 -> Unit // Handled edge-to-edge above with AppleAirPodsSettingsScreen

                    DeviceType.SONY_MDR -> {
                        val capabilities = uiState.sonyCapabilities
                        SonyMdrDetailLayout(
                            capabilities = capabilities ?: SonyMdrCapabilities(SonyTier.MID_RANGE_ANC, SonyFormFactor.OVER_EAR, SonyBatteryType.SINGLE),
                            ldacHighRes = uiState.sonyLdacHighRes,
                            ancLevel = uiState.sonyAncLevel.toInt(),
                            currentAncMode = uiState.ancMode,
                            speakToChatEnabled = uiState.sonySpeakToChat,
                            speakToChatSensitivity = uiState.sonySpeakToChatSensitivity,
                            speakToChatPauseTime = uiState.sonySpeakToChatPauseTime,
                            adaptiveSoundControlEnabled = uiState.sonyAdaptiveSoundControl,
                            adaptiveSoundControlMode = uiState.sonyAdaptiveSoundControlMode,
                            wearingDetectionEnabled = uiState.sonyWearingDetection,
                            quickAttentionEnabled = uiState.sonyQuickAttention,
                            autoNCOptimizerEnabled = uiState.sonyAutoNCOptimizer,
                            dseeEnabled = uiState.sonyDseeEnabled,
                            dseeMode = uiState.sonyDseeMode,
                            spatialSoundMode = uiState.sonySpatialSoundMode,
                            headTrackingEnabled = uiState.sonyHeadTracking,
                            eqPreset = uiState.sonyEqPreset,
                            multipointEnabled = uiState.sonyMultipointEnabled,
                            activeMultipointDevice = uiState.sonyActiveMultipointDevice,
                            codecPriority = uiState.sonyCodecPriority,
                            buttonLeftAction = uiState.sonyButtonLeftAction,
                            buttonRightAction = uiState.sonyButtonRightAction,
                            autoPowerOffTime = uiState.sonyAutoPowerOff,
                            voiceGuidanceEnabled = uiState.sonyVoiceGuidance,
                            voiceGuidanceLanguage = uiState.sonyVoiceGuidanceLanguage,
                            ncAlertEnabled = uiState.sonyNCAlert,
                            windNoiseReductionEnabled = uiState.sonyWindNoiseReduction,
                            onLdacToggle = onSonyLdacToggle,
                            onAncLevelChange = { level -> onSonyAncLevelChange(level.toFloat()) },
                            onAncModeChange = onAncModeChange,
                            onSpeakToChatToggle = onSonySpeakToChatToggle,
                            onSpeakToChatSensitivityChange = onSonySpeakToChatSensitivityChange,
                            onSpeakToChatPauseTimeChange = onSonySpeakToChatPauseTimeChange,
                            onAdaptiveSoundControlToggle = onSonyAdaptiveSoundControlToggle,
                            onAdaptiveSoundControlModeChange = onSonyAdaptiveSoundControlModeChange,
                            onWearingDetectionToggle = onSonyWearingDetectionToggle,
                            onQuickAttentionToggle = onSonyQuickAttentionToggle,
                            onAutoNCOptimizerToggle = onSonyAutoNCOptimizerToggle,
                            onDseeToggle = onSonyDseeToggle,
                            onDseeModeChange = onSonyDseeModeChange,
                            onSpatialSoundModeChange = onSonySpatialSoundModeChange,
                            onHeadTrackingToggle = onSonyHeadTrackingToggle,
                            onEqPresetChange = onSonyEqPresetChange,
                            onMultipointToggle = onSonyMultipointToggle,
                            onActiveMultipointDeviceChange = onSonyActiveMultipointDeviceChange,
                            onCodecPriorityChange = onSonyCodecPriorityChange,
                            onButtonMappingChange = onSonyButtonMappingChange,
                            onAutoPowerOffChange = onSonyAutoPowerOffChange,
                            onVoiceGuidanceToggle = onSonyVoiceGuidanceToggle,
                            onVoiceGuidanceLanguageChange = onSonyVoiceGuidanceLanguageChange,
                            onNCAlertToggle = onSonyNCAlertToggle,
                            onWindNoiseReductionToggle = onSonyWindNoiseReductionToggle
                        )
                    }

                    DeviceType.BOSE -> BoseDetailLayout(
                        quietMode = uiState.boseQuietMode,
                        ancLevel = uiState.boseAncLevel,
                        multiPointEnabled = uiState.boseMultiPointEnabled,
                        onQuietModeToggle = onBoseQuietModeToggle,
                        onAncLevelChange = onBoseAncLevelChange,
                        onMultiPointToggle = onBoseMultiPointToggle
                    )

                    DeviceType.BOAT -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        BoatDetailLayout(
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
                        AudioTuningUniversalDspModule(
                            isHardwareEq = false,
                            audioBalance = uiState.audioBalance,
                            masterLimiterEnabled = uiState.masterLimiterEnabled,
                            masterLimiterThreshold = uiState.masterLimiterThreshold,
                            onHardwareEqToggle = { onOpenSystemDsp() },
                            onBalanceChange = onBalanceChange,
                            onLimiterToggle = onLimiterToggle,
                            onLimiterThresholdChange = onLimiterThresholdChange
                        )
                    }

                    DeviceType.NOISE -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        NoiseDetailLayout(
                            hyperSyncConnected = uiState.noiseHyperSync,
                            quadMicEnc = uiState.noiseQuadMicEnc,
                            gamingMode = uiState.noiseGamingMode,
                            batteryState = device.batteryState,
                            onQuadMicEncToggle = onNoiseQuadMicEncToggle,
                            onGamingModeToggle = onNoiseGamingModeToggle
                        )
                        AudioTuningUniversalDspModule(
                            isHardwareEq = false,
                            audioBalance = uiState.audioBalance,
                            masterLimiterEnabled = uiState.masterLimiterEnabled,
                            masterLimiterThreshold = uiState.masterLimiterThreshold,
                            onHardwareEqToggle = { onOpenSystemDsp() },
                            onBalanceChange = onBalanceChange,
                            onLimiterToggle = onLimiterToggle,
                            onLimiterThresholdChange = onLimiterThresholdChange
                        )
                    }

                    DeviceType.BOULT -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        BoultDetailLayout(
                            combatMode = uiState.boultCombatMode,
                            zenEnc = uiState.boultZenEnc,
                            batteryState = device.batteryState,
                            onCombatModeToggle = onBoultCombatModeToggle,
                            onZenEncToggle = onBoultZenEncToggle
                        )
                        AudioTuningUniversalDspModule(
                            isHardwareEq = false,
                            audioBalance = uiState.audioBalance,
                            masterLimiterEnabled = uiState.masterLimiterEnabled,
                            masterLimiterThreshold = uiState.masterLimiterThreshold,
                            onHardwareEqToggle = { onOpenSystemDsp() },
                            onBalanceChange = onBalanceChange,
                            onLimiterToggle = onLimiterToggle,
                            onLimiterThresholdChange = onLimiterThresholdChange
                        )
                    }

                    DeviceType.INDIAN_BRAND -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        IndianBrandDetailLayout(
                            device = device,
                            lowLatency = uiState.indianBrandLowLatency,
                            encEnabled = uiState.indianBrandEnc,
                            batteryState = device.batteryState,
                            onLowLatencyToggle = onIndianBrandLowLatencyToggle,
                            onEncToggle = onIndianBrandEncToggle
                        )
                        AudioTuningUniversalDspModule(
                            isHardwareEq = false,
                            audioBalance = uiState.audioBalance,
                            masterLimiterEnabled = uiState.masterLimiterEnabled,
                            masterLimiterThreshold = uiState.masterLimiterThreshold,
                            onHardwareEqToggle = { onOpenSystemDsp() },
                            onBalanceChange = onBalanceChange,
                            onLimiterToggle = onLimiterToggle,
                            onLimiterThresholdChange = onLimiterThresholdChange
                        )
                    }

                    DeviceType.LG -> {
                        val isBluetoothSoundbar = BluetoothAdapter.checkBluetoothAddress(device.address)
                        if (isBluetoothSoundbar) {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                HeaderTelemetryCard(
                                    batteryState = device.batteryState,
                                    activeCodec = device.activeCodec
                                )
                                Card(
                                    shape = RoundedCornerShape(24.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Bluetooth Audio Mode (${device.connectionState.name})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "LG ThinQ soundbar remote features require a Wi-Fi/LAN IP address. Over Bluetooth Classic, SonoKit applies OS 31-Band PEQ, L/R Balance, and Master Limiter directly to the audio stream.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                AudioTuningUniversalDspModule(
                                    isHardwareEq = false,
                                    audioBalance = uiState.audioBalance,
                                    masterLimiterEnabled = uiState.masterLimiterEnabled,
                                    masterLimiterThreshold = uiState.masterLimiterThreshold,
                                    onHardwareEqToggle = { onOpenSystemDsp() },
                                    onBalanceChange = onBalanceChange,
                                    onLimiterToggle = onLimiterToggle,
                                    onLimiterThresholdChange = onLimiterThresholdChange
                                )
                            }
                        } else {
                            val capabilities = LgSoundbarCapabilities(LgSoundbarTier.ENTRY_2024)
                            LgSoundbarControlLayout(
                                capabilities = capabilities,
                                volume = uiState.sonyAncLevel.toInt(),
                                muted = false,
                                currentInput = "HDMI",
                                currentEqPreset = "Standard",
                                nightMode = false,
                                wooferLevel = 0,
                                avSync = 0,
                                rearLevel = 0,
                                topLevel = 0,
                                centerLevel = 0,
                                avc = false,
                                drc = false,
                                neuralX = false,
                                autoPower = true,
                                autoDisplay = true,
                                btStandby = false,
                                btRestrict = false,
                                sleepTimer = 0,
                                deviceName = device.name,
                                powerOn = true,
                                aiCalibrationRunning = false,
                                firmwareVersion = "Unknown",
                                modelName = device.name,
                                onVolumeChange = {},
                                onMuteToggle = {},
                                onInputChange = {},
                                onEqPresetChange = {},
                                onNightModeToggle = {},
                                onWooferLevelChange = {},
                                onAVSyncChange = {},
                                onRearLevelChange = {},
                                onTopLevelChange = {},
                                onCenterLevelChange = {},
                                onAVCToggle = {},
                                onDRCToggle = {},
                                onNeuralXToggle = {},
                                onAutoPowerToggle = {},
                                onAutoDisplayToggle = {},
                                onBTStandbyToggle = {},
                                onBTRestrictToggle = {},
                                onSleepTimerChange = {},
                                onDeviceNameChange = {},
                                onPowerToggle = {},
                                onAICalibrationTrigger = {}
                            )
                        }
                    }

                    DeviceType.GENERIC_BLUETOOTH, DeviceType.WIRED -> Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        HeaderTelemetryCard(
                            batteryState = device.batteryState,
                            activeCodec = device.activeCodec
                        )
                        AudioTuningUniversalDspModule(
                            isHardwareEq = false,
                            audioBalance = uiState.audioBalance,
                            masterLimiterEnabled = uiState.masterLimiterEnabled,
                            masterLimiterThreshold = uiState.masterLimiterThreshold,
                            onHardwareEqToggle = { onOpenSystemDsp() },
                            onBalanceChange = onBalanceChange,
                            onLimiterToggle = onLimiterToggle,
                            onLimiterThresholdChange = onLimiterThresholdChange
                        )
                    }
                }
            }
        }
    }
}
