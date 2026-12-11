package com.android.sonokit.ui.detail.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.AppleModelSpec
import com.android.sonokit.driver.FormFactor
import com.android.sonokit.dsp.SpatialAudioMode
import com.android.sonokit.scanner.AudioDeviceMetadata
import com.android.sonokit.ui.SonoKitUiState
import kotlin.math.roundToInt

/**
 * Original Apple iOS AirPods Settings experience.
 * Displays only authentic Apple features supported by the connected hardware model
 * (root-only ATT features such as Loud Sound Reduction & Transparency Customization are intentionally omitted).
 */
@Composable
fun AppleAirPodsSettingsScreen(
    device: AudioDeviceMetadata,
    uiState: SonoKitUiState,
    isConfigured: Boolean = false,
    onSaveDevice: () -> Unit = {},
    onForgetDevice: () -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    onReconnectAirPodsLink: () -> Unit = {},
    onDisconnectAirPods: () -> Unit = {},
    onRenameDevice: (String) -> Unit = {},
    onAncModeChange: (AncMode) -> Unit = {},
    onStemPressHoldActionsChange: (String, String) -> Unit = { _, _ -> },
    onListeningModeCycleChange: (Set<AncMode>) -> Unit = {},
    onStemCustomActionsChange: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onCallControlFlippedChange: (Boolean) -> Unit = {},
    onDigitalCrownRotationChange: (String) -> Unit = {},
    onPersonalizedVolumeToggle: (Boolean) -> Unit = {},
    onConversationAwarenessToggle: (Boolean) -> Unit = {},
    onConversationAwarenessDuckConfigChange: (Int, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onVoiceIsolationToggle: (Boolean) -> Unit = {},
    onAdaptiveAudioSliderChange: (Float) -> Unit = {},
    onCustomEqChange: (Boolean, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onOpenSystemDsp: () -> Unit = {},
    onSpatialAudioToggle: (Boolean) -> Unit = {},
    onHeadTrackingToggle: (Boolean) -> Unit = {},
    onBalanceChange: (Float) -> Unit = {},
    onResetBalance: () -> Unit = {},
    onInEarDetectionToggle: (Boolean) -> Unit = {},
    onAutomaticHeadDetectionToggle: (Boolean) -> Unit = {},
    onConnectAutomaticallyChange: (Boolean) -> Unit = {},
    onMicrophoneSelectionChange: (String) -> Unit = {},
    onSleepDetectionToggle: (Boolean) -> Unit = {},
    onHeadGesturesToggle: (Boolean) -> Unit = {},
    onStartHeadGestureTest: ((Boolean) -> Unit) -> Unit = {},
    onStopHeadGestureTest: () -> Unit = {},
    onOptimizedChargingToggle: (Boolean) -> Unit = {},
    onPressHoldSpeedChange: (String) -> Unit = {},
    onPressHoldDurationChange: (String) -> Unit = {},
    onOneBudAncToggle: (Boolean) -> Unit = {},
    onToneVolumeChange: (Int) -> Unit = {},
    onVolumeSwipeToggle: (Boolean) -> Unit = {},
    onVolumeSwipeDurationChange: (String) -> Unit = {},
    onCaseChargingSoundsToggle: (Boolean) -> Unit = {},
    onAllowOffListeningModeToggle: (Boolean) -> Unit = {},
    onAnnounceCallsToggle: (Boolean) -> Unit = {},
    onToggleCallMicMute: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onOpenSoundSettings: () -> Unit = {},
    onRecheckHeadGesturePermissions: () -> Unit = {},
    onPlayFindMySound: () -> Unit = {},
    onRefreshFindMyLocation: () -> Unit = {},
    onOpenFindMyMap: () -> Unit = {},
    onSelectSpatialAudioMode: (SpatialAudioMode) -> Unit = {},
    onRecenterSpatialAudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    ProvideAppleAirPodsTheme {
        val colors = LocalAppleColors.current
        val modelSpec = uiState.airPodsModelSpec ?: AppleModelSpec.defaultSpec()
        val displayName = uiState.airPodsDisplayName?.takeIf { it.isNotBlank() } ?: device.name
        val liveBattery = uiState.airPodsBatteryStatus ?: device.batteryState
        val isOverEar = modelSpec.formFactor == FormFactor.HEADPHONES || modelSpec.supportsSingleBattery

        var activeSheet by remember { mutableStateOf<AppleSubSheet?>(null) }
        var showIndividualSerials by remember { mutableStateOf(false) }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            // Material 3 Settings Navigation Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBackClick != null) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !uiState.airPodsHardwareLinkActive) {
                                onReconnectAirPodsLink()
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.airPodsHardwareLinkActive) colors.accentGreen
                                    else MaterialTheme.colorScheme.tertiary
                                )
                        )
                        Text(
                            text = if (uiState.airPodsHardwareLinkActive) {
                                "${modelSpec.name} · AAP Active"
                            } else {
                                "${uiState.airPodsLinkStatus} · Tap to Sync"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onReconnectAirPodsLink) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh AAP Link",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (isConfigured) {
                        FilledTonalButton(
                            onClick = onForgetDevice,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Forget",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onSaveDevice,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFF1E8E3E),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Hero Battery Card (Earbuds + Case or AirPods Max)
                item(key = "battery_hero") {
                    AppleBatteryHeroCard(
                        isOverEar = isOverEar,
                        battery = liveBattery,
                        earDetectionStatus = uiState.airPodsEarDetectionStatus,
                        supportsInEar = modelSpec.supportsInEarDetection && !isOverEar,
                        caseLidOpen = uiState.airPodsCaseLidOpen,
                        budPlacementStatus = uiState.airPodsBudPlacementStatus
                    )
                }

                // 2. Device Name
                item(key = "name") {
                    AppleGroupedSection {
                        AppleNavigationRow(
                            title = "Name",
                            value = displayName,
                            onClick = { activeSheet = AppleSubSheet.RENAME }
                        )
                    }
                }

                // 3. Noise Control (Segmented Capsule)
                if (modelSpec.supportsAnc) {
                    item(key = "noise_control") {
                        AppleNoiseControlCapsule(
                            showOffMode = true,
                            supportsAdaptive = modelSpec.supportsAdaptive,
                            selectedMode = uiState.ancMode,
                            onModeSelected = onAncModeChange
                        )
                    }
                }

                // 4. Press & Hold AirPods (or Digital Crown on Max)
                if (modelSpec.supportsStemControls) {
                    item(key = "press_and_hold") {
                        AppleGroupedSection(title = "Press & Hold AirPods") {
                            AppleNavigationRow(
                                title = "Left",
                                value = if (uiState.airPodsLeftStemAction == "Voice Assistant") "Voice Assistant" else "Noise Control",
                                onClick = { activeSheet = AppleSubSheet.PRESS_HOLD_LEFT }
                            )
                            AppleRowDivider()
                            AppleNavigationRow(
                                title = "Right",
                                value = if (uiState.airPodsRightStemAction == "Voice Assistant") "Voice Assistant" else "Noise Control",
                                onClick = { activeSheet = AppleSubSheet.PRESS_HOLD_RIGHT }
                            )
                            AppleRowDivider()
                            val hasCustomStem = listOf(
                                uiState.airPodsStemSingleLeft,
                                uiState.airPodsStemSingleRight,
                                uiState.airPodsStemDoubleLeft,
                                uiState.airPodsStemDoubleRight,
                                uiState.airPodsStemTripleLeft,
                                uiState.airPodsStemTripleRight
                            ).any { it != "Default" }
                            AppleNavigationRow(
                                title = "Stem Press Actions",
                                value = if (hasCustomStem) "Custom" else "Default",
                                leadingBadgeColor = Color(0xFF5856D6),
                                leadingIcon = Icons.Rounded.TouchApp,
                                onClick = { activeSheet = AppleSubSheet.STEM_CUSTOM_ACTIONS }
                            )
                        }
                    }
                } else if (modelSpec.supportsDigitalCrown) {
                    item(key = "digital_crown") {
                        AppleGroupedSection(title = "Digital Crown") {
                            AppleNavigationRow(
                                title = "Digital Crown Rotation",
                                value = uiState.airPodsDigitalCrownRotation,
                                onClick = { activeSheet = AppleSubSheet.DIGITAL_CROWN }
                            )
                        }
                    }
                }

                // 5. Call Controls
                item(key = "call_controls") {
                    val flipped = uiState.airPodsCallControlFlipped
                    AppleGroupedSection(title = "Call Controls") {
                        AppleNavigationRow(
                            title = "Answer Call",
                            value = "Press Once",
                            enabled = false,
                            showChevron = false
                        )
                        AppleRowDivider()
                        AppleNavigationRow(
                            title = "Mute & Unmute",
                            value = if (flipped) "Press Twice" else "Press Once",
                            onClick = { activeSheet = AppleSubSheet.CALL_CONTROLS }
                        )
                        AppleRowDivider()
                        AppleNavigationRow(
                            title = "End Call",
                            value = if (flipped) "Press Once" else "Press Twice",
                            onClick = { activeSheet = AppleSubSheet.CALL_CONTROLS }
                        )
                        AppleRowDivider()
                        AppleToggleRow(
                            title = "Announce Calls",
                            subtitle = "Speaks the caller's name through your AirPods while ringing.",
                            checked = uiState.airPodsAnnounceCalls,
                            onCheckedChange = onAnnounceCallsToggle
                        )
                    }
                }

                // 6. Audio Section (Original Apple Audio Features Only)
                item(key = "audio") {
                    AppleGroupedSection(
                        title = "Audio",
                        footer = if (uiState.airPodsConversationDucking) {
                            "Conversation Awareness is actively lowering media volume while you speak."
                        } else null
                    ) {
                        var addedAny = false
                        @Composable
                        fun addDividerIfNeeded() {
                            if (addedAny) AppleRowDivider()
                            addedAny = true
                        }

                        if (modelSpec.supportsPersonalizedVolume) {
                            addDividerIfNeeded()
                            AppleToggleRow(
                                title = "Personalized Volume",
                                subtitle = "Adjusts media volume based on your environment and listening preferences.",
                                checked = uiState.airPodsPersonalizedVolume,
                                onCheckedChange = onPersonalizedVolumeToggle
                            )
                        }

                        if (modelSpec.supportsConversationAwareness) {
                            addDividerIfNeeded()
                            AppleNavigationRow(
                                title = "Conversation Awareness",
                                value = when {
                                    uiState.airPodsConversationDucking -> "Ducking Now"
                                    uiState.airPodsConversationAwareness -> "On (${uiState.airPodsCaDuckTargetPercent}%)"
                                    else -> "Off"
                                },
                                onClick = { activeSheet = AppleSubSheet.CONVERSATION_AWARENESS }
                            )
                        }

                        if (modelSpec.supportsVoiceIsolation) {
                            addDividerIfNeeded()
                            AppleToggleRow(
                                title = "Voice Isolation",
                                subtitle = "Reduces background noise via AirPods mics & HFP NREC during calls (loud nearby speakers may still bleed without iOS Voice Isolation DSP).",
                                checked = uiState.airPodsVoiceIsolation,
                                onCheckedChange = onVoiceIsolationToggle
                            )
                        }

                        if (modelSpec.supportsAdaptive) {
                            addDividerIfNeeded()
                            AppleNavigationRow(
                                title = "Adaptive Audio",
                                value = "${uiState.airPodsAdaptiveAudioSlider.roundToInt()}%",
                                onClick = { activeSheet = AppleSubSheet.ADAPTIVE_STRENGTH }
                            )
                        }

                        addDividerIfNeeded()
                        AppleNavigationRow(
                            title = "Equalizer",
                            value = if (modelSpec.supportsCustomEq && uiState.airPodsCustomEq.enabled) "Custom" else "Off",
                            leadingBadgeColor = colors.accentBlue,
                            leadingIcon = Icons.Rounded.Equalizer,
                            onClick = { activeSheet = AppleSubSheet.EQUALIZER }
                        )

                        if (modelSpec.supportsSpatialAudio) {
                            addDividerIfNeeded()
                            AppleNavigationRow(
                                title = "Spatial Audio",
                                value = if (uiState.spatialAudioEnabled) {
                                    if (modelSpec.supportsHeadTracking && uiState.airPodsHeadTracking) "Head Tracked" else "Fixed"
                                } else "Off",
                                leadingBadgeColor = Color(0xFF007AFF),
                                leadingIcon = Icons.Rounded.SurroundSound,
                                onClick = { activeSheet = AppleSubSheet.SPATIAL_AUDIO }
                            )
                        }
                    }
                }

                // 7. Detection & Connection
                item(key = "detection_connection") {
                    AppleGroupedSection {
                        if (modelSpec.supportsAutomaticHeadDetection) {
                            AppleToggleRow(
                                title = "Automatic Head Detection",
                                subtitle = "Automatically transfer audio from connected devices to your AirPods Max.",
                                checked = uiState.airPodsAutomaticHeadDetection,
                                onCheckedChange = onAutomaticHeadDetectionToggle
                            )
                            AppleRowDivider()
                        } else if (modelSpec.supportsInEarDetection) {
                            AppleToggleRow(
                                title = "Automatic Ear Detection",
                                subtitle = "Automatically pause and resume audio when AirPods are placed in or removed from your ears.",
                                checked = uiState.airPodsInEarDetection,
                                onCheckedChange = onInEarDetectionToggle
                            )
                            AppleRowDivider()
                        }

                        AppleNavigationRow(
                            title = "Connect to This Device",
                            value = if (uiState.airPodsConnectAutomatically) "Automatically" else "When Last Connected",
                            onClick = { activeSheet = AppleSubSheet.CONNECT_TO_DEVICE }
                        )
                    }
                }

                // 8. Microphone
                if (modelSpec.supportsMicSelection) {
                    item(key = "microphone") {
                        AppleGroupedSection {
                            AppleNavigationRow(
                                title = "Microphone",
                                value = uiState.airPodsMicrophoneSelection,
                                leadingBadgeColor = Color(0xFFFF9500),
                                leadingIcon = Icons.Rounded.Mic,
                                onClick = { activeSheet = AppleSubSheet.MICROPHONE }
                            )
                        }
                    }
                }

                // 9. Sleep Detection
                if (modelSpec.supportsSleepDetection) {
                    item(key = "sleep_detection") {
                        AppleGroupedSection(
                            footer = "Pauses media and fades out audio if you fall asleep wearing your AirPods."
                        ) {
                            AppleToggleRow(
                                title = "Sleep Detection",
                                checked = uiState.airPodsSleepDetection,
                                onCheckedChange = onSleepDetectionToggle
                            )
                        }
                    }
                }

                // 10. Head Gestures
                if (modelSpec.supportsHeadGestures) {
                    item(key = "head_gestures") {
                        AppleGroupedSection {
                            AppleNavigationRow(
                                title = "Head Gestures",
                                value = if (uiState.airPodsHeadGestures) "On" else "Off",
                                leadingBadgeColor = Color(0xFF34C759),
                                leadingIcon = Icons.Rounded.Sensors,
                                onClick = { activeSheet = AppleSubSheet.HEAD_GESTURES }
                            )
                        }
                    }
                }

                // 11. Optimized Battery Charging
                item(key = "optimized_charging") {
                    AppleGroupedSection(
                        footer = "To reduce battery aging, AirPods learn from your daily charging routine so they can wait to finish charging past 80% until you need to use them."
                    ) {
                        AppleToggleRow(
                            title = "Optimized Battery Charging",
                            checked = uiState.airPodsOptimizedCharging,
                            onCheckedChange = onOptimizedChargingToggle
                        )
                    }
                }

                // 12. Accessibility
                item(key = "accessibility") {
                    AppleGroupedSection {
                        AppleNavigationRow(
                            title = "Accessibility",
                            leadingBadgeColor = colors.accentBlue,
                            leadingIcon = Icons.Rounded.AccessibilityNew,
                            onClick = { activeSheet = AppleSubSheet.ACCESSIBILITY }
                        )
                    }
                }

                // 13. Off Listening Mode toggle (when ANC is supported)
                if (modelSpec.supportsAnc) {
                    item(key = "off_listening_mode") {
                        AppleGroupedSection(
                            footer = "Allow turning off Noise Cancellation and Transparency in Noise Control."
                        ) {
                            AppleToggleRow(
                                title = "Off Listening Mode",
                                checked = uiState.airPodsAllowOffListeningMode,
                                onCheckedChange = onAllowOffListeningModeToggle
                            )
                        }
                    }
                }

                // 13b. Find My & Case Status
                item(key = "find_my") {
                    val caseSummary = when {
                        liveBattery.case != null -> "Case ${liveBattery.case}%${if (liveBattery.isCaseCharging) " · Charging" else ""}"
                        uiState.airPodsCaseLidOpen == true -> "Case Lid Open"
                        uiState.airPodsBleRssi != null -> "Nearby (${uiState.airPodsBleRssi} dBm)"
                        else -> uiState.airPodsLastLocationLabel ?: "View Telemetry"
                    }
                    AppleGroupedSection(
                        footer = "View BLE case battery & lid state, proximity signal, and last known location."
                    ) {
                        AppleNavigationRow(
                            title = "Find My",
                            value = caseSummary,
                            leadingBadgeColor = Color(0xFF34C759),
                            leadingIcon = Icons.Rounded.LocationOn,
                            onClick = { activeSheet = AppleSubSheet.FIND_MY }
                        )
                    }
                }

                // 14. About Card
                item(key = "about") {
                    val info = uiState.airPodsHardwareInfo
                    val modelNum = info.modelNumber.ifBlank { uiState.airPodsHardwareModelNumber.orEmpty() }.ifBlank { "—" }
                    val serial = info.serialNumber.ifBlank { uiState.airPodsHardwareSerial.orEmpty() }.ifBlank { "—" }
                    val version = info.version3.ifBlank { info.version1 }.ifBlank { uiState.airPodsHardwareFirmware.orEmpty() }.ifBlank { "—" }

                    AppleGroupedSection(title = "About") {
                        AppleNavigationRow(
                            title = "Model Name",
                            value = modelSpec.name,
                            enabled = false,
                            showChevron = false
                        )
                        AppleRowDivider()
                        AppleNavigationRow(
                            title = "Model Number",
                            value = modelNum,
                            enabled = false,
                            showChevron = false
                        )
                        AppleRowDivider()
                        val displayedSerial = when {
                            !showIndividualSerials -> serial
                            info.leftSerialNumber.isNotBlank() || info.rightSerialNumber.isNotBlank() ->
                                "L: ${info.leftSerialNumber.ifBlank { "—" }} · R: ${info.rightSerialNumber.ifBlank { "—" }}"
                            else -> serial
                        }
                        AppleNavigationRow(
                            title = if (showIndividualSerials) "Bud Serials" else "Serial Number",
                            value = displayedSerial,
                            showChevron = false,
                            onClick = { showIndividualSerials = !showIndividualSerials }
                        )
                        AppleRowDivider()
                        AppleNavigationRow(
                            title = "Version",
                            value = version,
                            onClick = { activeSheet = AppleSubSheet.VERSION_INFO }
                        )
                    }
                }

                // 15. Disconnect Action
                item(key = "disconnect") {
                    FilledTonalButton(
                        onClick = onDisconnectAirPods,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Disconnect",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        activeSheet?.let { sheet ->
            AppleAirPodsSubSheetHost(
                sheet = sheet,
                deviceName = displayName,
                modelSpec = modelSpec,
                uiState = uiState,
                onDismiss = { activeSheet = null },
                onRenameDevice = onRenameDevice,
                onAncModeChange = onAncModeChange,
                onStemPressHoldActionsChange = onStemPressHoldActionsChange,
                onListeningModeCycleChange = onListeningModeCycleChange,
                onStemCustomActionsChange = onStemCustomActionsChange,
                onCallControlFlippedChange = onCallControlFlippedChange,
                onDigitalCrownRotationChange = onDigitalCrownRotationChange,
                onConversationAwarenessToggle = onConversationAwarenessToggle,
                onConversationAwarenessDuckConfigChange = onConversationAwarenessDuckConfigChange,
                onAdaptiveAudioSliderChange = onAdaptiveAudioSliderChange,
                onCustomEqChange = onCustomEqChange,
                onOpenSystemDsp = onOpenSystemDsp,
                onSpatialAudioToggle = onSpatialAudioToggle,
                onHeadTrackingToggle = onHeadTrackingToggle,
                onBalanceChange = onBalanceChange,
                onResetBalance = onResetBalance,
                onConnectAutomaticallyChange = onConnectAutomaticallyChange,
                onMicrophoneSelectionChange = onMicrophoneSelectionChange,
                onHeadGesturesToggle = onHeadGesturesToggle,
                onStartHeadGestureTest = onStartHeadGestureTest,
                onStopHeadGestureTest = onStopHeadGestureTest,
                onPressHoldSpeedChange = onPressHoldSpeedChange,
                onPressHoldDurationChange = onPressHoldDurationChange,
                onOneBudAncToggle = onOneBudAncToggle,
                onToneVolumeChange = onToneVolumeChange,
                onVolumeSwipeToggle = onVolumeSwipeToggle,
                onVolumeSwipeDurationChange = onVolumeSwipeDurationChange,
                onCaseChargingSoundsToggle = onCaseChargingSoundsToggle,
                onAnnounceCallsToggle = onAnnounceCallsToggle,
                onToggleCallMicMute = onToggleCallMicMute,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onOpenSoundSettings = onOpenSoundSettings,
                onRecheckHeadGesturePermissions = onRecheckHeadGesturePermissions,
                onPlayFindMySound = onPlayFindMySound,
                onRefreshFindMyLocation = onRefreshFindMyLocation,
                onOpenFindMyMap = onOpenFindMyMap,
                onSelectSpatialAudioMode = onSelectSpatialAudioMode,
                onRecenterSpatialAudio = onRecenterSpatialAudio
            )
        }
    }
}
