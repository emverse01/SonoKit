package com.android.sonokit.ui.detail

import com.android.sonokit.driver.AppleAirPodsDriver
import com.android.sonokit.driver.AppleModelSpec
import com.android.sonokit.driver.DeviceCapability
import com.android.sonokit.driver.FormFactor
import com.android.sonokit.driver.SonyFormFactor
import com.android.sonokit.network.ConnectionState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.sonokit.driver.AncMode
import com.android.sonokit.driver.LgSoundbarCapabilities
import com.android.sonokit.driver.LgSoundbarTier
import com.android.sonokit.driver.SonyMdrCapabilities
import com.android.sonokit.driver.SonyMdrDriver
import com.android.sonokit.scanner.AudioDeviceMetadata

// REUSABLE MATERIAL 3 EXPRESSIVE AUDIO COMPONENTS

@Composable
fun <T> SonoKitSegmentedPillBar(
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    iconProvider: ((T) -> ImageVector?)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    animationSpec = tween(durationMillis = 180),
                    label = "segmentContainer"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 180),
                    label = "segmentContent"
                )
                val icon = iconProvider?.invoke(option)

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOptionSelected(option)
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = containerColor,
                    tonalElevation = if (isSelected) 2.dp else 0.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = labelProvider(option),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SonoKitToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val badgeColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = tween(durationMillis = 180),
        label = "toggleBadge"
    )
    val iconTint by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180),
        label = "toggleIcon"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            },
            thumbContent = if (checked) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            } else null
        )
    }
}

@Composable
fun SonoKitPillSliderCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Slider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                steps = steps,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}

@Composable
fun SonoKitBatteryRingItem(
    title: String,
    percent: Int?,
    icon: ImageVector,
    isCharging: Boolean = false,
    modifier: Modifier = Modifier
) {
    val clamped = (percent ?: 0).coerceIn(0, 100)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = when {
        percent == null -> MaterialTheme.colorScheme.outlineVariant
        isCharging -> MaterialTheme.colorScheme.tertiary
        clamped <= 20 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.size(58.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(58.dp)) {
                val stroke = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                if (percent != null) {
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = 360f * (clamped / 100f),
                        useCenter = false,
                        style = stroke
                    )
                }
            }
            Icon(
                imageVector = if (isCharging) Icons.Rounded.Bolt else icon,
                contentDescription = null,
                tint = when {
                    isCharging -> MaterialTheme.colorScheme.tertiary
                    percent != null -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = percent?.let { if (isCharging) "$it% ⚡" else "$it%" } ?: "--",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

// TIER-AWARE AIRPODS DETAIL LAYOUT
// Derives feature visibility strictly from AppleModelSpec + DeviceCapability
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AirPodsDetailLayout(
    modelSpec: AppleModelSpec,
    capabilities: Set<DeviceCapability>,
    // State values from driver (observed via StateFlow)
    currentAncMode: AncMode = AncMode.TRANSPARENCY,
    isSpatialAudioEnabled: Boolean = true,
    isHeadTrackingEnabled: Boolean = true,
    stemSqueezeAction: String = "ANC Toggle",
    conversationAwareness: Boolean = true,
    inEarDetection: Boolean = true,
    leftBattery: Int? = 95,
    rightBattery: Int? = 92,
    caseBattery: Int? = 80,
    singleBattery: Int? = null,
    isLeftCharging: Boolean = false,
    isRightCharging: Boolean = false,
    isCaseCharging: Boolean = false,
    voiceIsolationEnabled: Boolean = false,
    loudSoundReductionEnabled: Boolean = false,
    digitalCrownRotation: String = "Clockwise Up",
    headGesturesEnabled: Boolean = true,
    volumeSwipeEnabled: Boolean = true,
    ambientSliderLevel: Float = 1.0f,
    personalizedVolumeEnabled: Boolean = true,
    sleepDetectionEnabled: Boolean = true,
    adaptiveAudioSlider: Float = 50.0f,
    automaticHeadDetectionEnabled: Boolean = false,
    isHardwareLinkActive: Boolean = false,
    linkStatus: String = "Disconnected",
    conversationAwarenessDucking: Boolean = false,
    headTrackingLiveStatus: String = "Idle",
    lastHeadGesture: String? = null,
    spatializerStatus: String = "Unavailable",
    leftStemAction: String = "Listening Modes",
    rightStemAction: String = "Listening Modes",
    listeningModeCycle: Set<AncMode> = setOf(AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE),
    oneBudAncEnabled: Boolean = false,
    microphoneSelection: String = "Automatic",
    pressHoldSpeed: String = "Default",
    pressHoldDuration: String = "Default",
    toneVolume: Int = 80,
    caseChargingSoundsEnabled: Boolean = true,
    connectAutomatically: Boolean = true,
    earDetectionStatus: Pair<Boolean, Boolean> = false to false,
    hardwareSerial: String? = null,
    hardwareFirmware: String? = null,
    hardwareModelNumber: String? = null,
    accommodationTone: String = "Balanced",
    audioBalance: Float = 0.0f,
    // Callbacks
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
    onAudioBalanceChange: (Float) -> Unit = {},
    onResetAudioBalance: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onReconnectAap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Derive every feature strictly from capabilities & modelSpec
    val showNoiseControl = capabilities.contains(DeviceCapability.NoiseControl)
    val showVoiceIsolation = capabilities.contains(DeviceCapability.VoiceIsolation)
    val showLoudSoundReduction = capabilities.contains(DeviceCapability.LoudSoundReduction)
    val showDigitalCrown = capabilities.contains(DeviceCapability.DigitalCrownRotation)
    val showVolumeSwipe = capabilities.contains(DeviceCapability.StemSqueezeVolumeSwipe)
    val showAmbientSlider = capabilities.contains(DeviceCapability.AmbientSlider)
    val showAdaptiveSlider = modelSpec.supportsAdaptive
    val showSpatialAudio = capabilities.contains(DeviceCapability.SpatialAudio)
    val showHeadTracking = capabilities.contains(DeviceCapability.HeadTracking)
    val showHeadGestures = capabilities.contains(DeviceCapability.HeadGestures)
    val showStemControls = capabilities.contains(DeviceCapability.StemTouchControls)
    val showConversationAwareness = capabilities.contains(DeviceCapability.ConversationAwareness)
    val showEarDetection = capabilities.contains(DeviceCapability.EarDetection)
    val showPersonalizedVolume = capabilities.contains(DeviceCapability.PersonalizedVolume)
    val showSleepDetection = capabilities.contains(DeviceCapability.SleepDetection)
    val showAutomaticHeadDetection = capabilities.contains(DeviceCapability.AutomaticHeadDetection)
    val isSingleBattery = capabilities.any { it is DeviceCapability.SingleBattery }
    val isHeadphones = modelSpec.formFactor == FormFactor.HEADPHONES

    val tierName = when {
        modelSpec.supportsAdaptive && modelSpec.supportsVoiceIsolation && modelSpec.supportsLoudSoundReduction -> "Flagship"
        modelSpec.supportsAnc && modelSpec.supportsAdaptive -> "Premium"
        modelSpec.supportsAnc -> "Mid-Range"
        else -> "Base"
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Tier Badge, Hardware Identity & Live Link Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isHeadphones) Icons.Rounded.Headphones else Icons.Rounded.Headset,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = modelSpec.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "$tierName • ${modelSpec.chipset} • ${if (isHeadphones) "Over-Ear" else "TWS"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isHardwareLinkActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                            }
                        ) {
                            Text(
                                text = linkStatus,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isHardwareLinkActive) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            onClick = onReconnectAap,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Re-sync AAP Link",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Re-sync",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (hardwareModelNumber != null || hardwareSerial != null || hardwareFirmware != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = listOfNotNull(
                            hardwareModelNumber?.let { "Model $it" },
                            hardwareSerial?.let { "SN $it" },
                            hardwareFirmware?.let { "FW $it" }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }

                if (modelSpec.chipset == "H2") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Adaptive EQ • Dual Beamforming Mics (AAC-ELD) • BT 5.3",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                }
            }
        }

        // Battery Matrix & Live Optical In-Ear Telemetry Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${modelSpec.name} Battery",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isHardwareLinkActive && showEarDetection) {
                        val anyInEar = earDetectionStatus.first || earDetectionStatus.second
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (anyInEar) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = when {
                                    earDetectionStatus.first && earDetectionStatus.second -> "Both In Ear"
                                    anyInEar -> "Single In Ear"
                                    else -> "Out of Ear"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (anyInEar) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (isSingleBattery) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        SonoKitBatteryRingItem(
                            title = "Headphones",
                            percent = singleBattery ?: leftBattery ?: 95,
                            icon = Icons.Rounded.BatteryChargingFull,
                            isCharging = isLeftCharging || isRightCharging
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SonoKitBatteryRingItem(
                            title = "Left",
                            percent = leftBattery,
                            icon = Icons.Rounded.BatteryChargingFull,
                            isCharging = isLeftCharging
                        )
                        SonoKitBatteryRingItem(
                            title = "Right",
                            percent = rightBattery,
                            icon = Icons.Rounded.BatteryChargingFull,
                            isCharging = isRightCharging
                        )
                        SonoKitBatteryRingItem(
                            title = if (caseBattery == null && isHardwareLinkActive) "Case (Closed)" else "Case",
                            percent = caseBattery,
                            icon = Icons.Rounded.BatteryFull,
                            isCharging = isCaseCharging
                        )
                    }
                }
            }
        }

        // Noise Control & Button Cycle List Card
        if (showNoiseControl) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Hearing,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Noise Control",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val modes = if (modelSpec.supportsAdaptive) {
                        listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE)
                    } else {
                        listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY)
                    }
                    SonoKitSegmentedPillBar(
                        options = modes,
                        selectedOption = currentAncMode,
                        onOptionSelected = onAncModeChange,
                        labelProvider = { mode ->
                            when (mode) {
                                AncMode.OFF -> "Off"
                                AncMode.ANC -> "ANC"
                                AncMode.TRANSPARENCY -> "Transparency"
                                AncMode.ADAPTIVE -> "Adaptive"
                            }
                        },
                        iconProvider = { mode ->
                            when (mode) {
                                AncMode.OFF -> Icons.Rounded.Headphones
                                AncMode.ANC -> Icons.Rounded.Headset
                                AncMode.TRANSPARENCY -> Icons.Rounded.Hearing
                                AncMode.ADAPTIVE -> Icons.Rounded.AutoFixHigh
                            }
                        }
                    )

                    if (showStemControls) {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Button Cycles Between",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Choose 2 or more modes for stem press-and-hold cycling",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            modes.forEach { mode ->
                                val selected = listeningModeCycle.contains(mode)
                                val modeLabel = when (mode) {
                                    AncMode.OFF -> "Off"
                                    AncMode.ANC -> "ANC"
                                    AncMode.TRANSPARENCY -> "Transparency"
                                    AncMode.ADAPTIVE -> "Adaptive"
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) {
                                            if (listeningModeCycle.size > 2) listeningModeCycle - mode else listeningModeCycle
                                        } else {
                                            listeningModeCycle + mode
                                        }
                                        if (next != listeningModeCycle) {
                                            onListeningModeCycleChange(next)
                                        }
                                    },
                                    label = { Text(modeLabel, style = MaterialTheme.typography.labelMedium) },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }

                    if (modelSpec.supportsOneBudAnc) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        SonoKitToggleRow(
                            icon = Icons.Rounded.Headset,
                            title = "Noise Cancellation with One AirPod",
                            subtitle = "Enable ANC while wearing only a single earbud",
                            checked = oneBudAncEnabled,
                            onCheckedChange = onOneBudAncToggle
                        )
                    }
                }
            }
        }

        // Adaptive Audio Balance Slider (H2 Adaptive models)
        if (showAdaptiveSlider) {
            var localAdaptive by remember(adaptiveAudioSlider) { mutableFloatStateOf(adaptiveAudioSlider) }
            SonoKitPillSliderCard(
                icon = Icons.Rounded.AutoFixHigh,
                title = "Adaptive Audio Customization",
                subtitle = "Adjust how much ambient noise Adaptive lets in",
                valueText = "${localAdaptive.toInt()}%",
                value = localAdaptive,
                onValueChange = { localAdaptive = it },
                onValueChangeFinished = { onAdaptiveAudioSliderChange(localAdaptive) },
                valueRange = 0f..100f
            )
        }

        // Ambient Transparency Slider Card (AirPods Pro 3)
        if (showAmbientSlider) {
            var localAmbient by remember(ambientSliderLevel) { mutableFloatStateOf(ambientSliderLevel) }
            SonoKitPillSliderCard(
                icon = Icons.Rounded.Hearing,
                title = "Ambient Transparency",
                subtitle = "External passthrough amplification",
                valueText = "${(localAmbient * 100).toInt()}%",
                value = localAmbient,
                onValueChange = { localAmbient = it },
                onValueChangeFinished = { onAmbientSliderChange(localAmbient) },
                valueRange = 0.0f..1.0f
            )
        }

        // Stem Press-and-Hold (Left / Right) & Physical Controls Card
        if (showStemControls || showVolumeSwipe || showHeadGestures) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Physical Stem & Head Controls",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (showStemControls) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Force Sensor Taps (AVRCP/HFP): 1x Play/Pause/Answer • 2x Next/End • 3x Previous",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        val perBudOptions = if (modelSpec.supportsAnc) {
                            listOf("Listening Modes", "Voice Assistant")
                        } else {
                            listOf("Voice Assistant")
                        }

                        Text(
                            text = "Left Stem Press & Hold",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SonoKitSegmentedPillBar(
                            options = perBudOptions,
                            selectedOption = if (perBudOptions.contains(leftStemAction)) leftStemAction else perBudOptions.first(),
                            onOptionSelected = { newLeft ->
                                onStemPressHoldActionsChange(newLeft, rightStemAction)
                            },
                            labelProvider = { it },
                            iconProvider = { action ->
                                if (action == "Voice Assistant") Icons.Rounded.Mic else Icons.Rounded.Hearing
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Right Stem Press & Hold",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SonoKitSegmentedPillBar(
                            options = perBudOptions,
                            selectedOption = if (perBudOptions.contains(rightStemAction)) rightStemAction else perBudOptions.first(),
                            onOptionSelected = { newRight ->
                                onStemPressHoldActionsChange(leftStemAction, newRight)
                            },
                            labelProvider = { it },
                            iconProvider = { action ->
                                if (action == "Voice Assistant") Icons.Rounded.Mic else Icons.Rounded.Hearing
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onTriggerVoiceAssistant,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Trigger Voice Assistant (HFP AT+BVRA)")
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Press Speed",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SonoKitSegmentedPillBar(
                            options = listOf("Default", "Slower", "Slowest"),
                            selectedOption = pressHoldSpeed,
                            onOptionSelected = onPressHoldSpeedChange,
                            labelProvider = { it }
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Press & Hold Duration",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SonoKitSegmentedPillBar(
                            options = listOf("Default", "Shorter", "Shortest"),
                            selectedOption = pressHoldDuration,
                            onOptionSelected = onPressHoldDurationChange,
                            labelProvider = { it }
                        )
                    }

                    if (showVolumeSwipe) {
                        Spacer(modifier = Modifier.height(10.dp))
                        SonoKitToggleRow(
                            icon = Icons.Rounded.TouchApp,
                            title = "Stem Volume Swipe",
                            subtitle = "Swipe up/down on stem for volume",
                            checked = volumeSwipeEnabled,
                            onCheckedChange = onVolumeSwipeToggle
                        )
                    }

                    if (showHeadGestures) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        if (headGesturesEnabled && (headTrackingLiveStatus != "Idle" || lastHeadGesture != null)) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = headTrackingLiveStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                lastHeadGesture?.let { gesture ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = gesture,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        SonoKitToggleRow(
                            icon = Icons.Rounded.Sensors,
                            title = "Head Gestures (Nod / Shake)",
                            subtitle = "Nod to accept calls, shake side-to-side to decline",
                            checked = headGesturesEnabled,
                            onCheckedChange = onHeadGesturesToggle
                        )
                    }
                }
            }
        }

        // Microphone, Routing & Case Sound Effects Card
        if (modelSpec.supportsMicSelection || modelSpec.supportsCaseChargingSounds || modelSpec.supportsToneVolume) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Microphone, Case & Connection",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (modelSpec.supportsMicSelection) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Microphone Selection",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SonoKitSegmentedPillBar(
                            options = listOf("Automatic", "Always Left", "Always Right"),
                            selectedOption = microphoneSelection,
                            onOptionSelected = onMicrophoneSelectionChange,
                            labelProvider = {
                                when (it) {
                                    "Always Left" -> "Left"
                                    "Always Right" -> "Right"
                                    else -> "Auto"
                                }
                            },
                            iconProvider = { Icons.Rounded.Mic }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Connect to This Device",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SonoKitSegmentedPillBar(
                        options = listOf(true, false),
                        selectedOption = connectAutomatically,
                        onOptionSelected = onConnectAutomaticallyChange,
                        labelProvider = { if (it) "Automatically" else "When Last Connected" }
                    )

                    if (modelSpec.supportsCaseChargingSounds) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        SonoKitToggleRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Case Charging Sounds",
                            subtitle = "Enable chimes when charging or low battery",
                            checked = caseChargingSoundsEnabled,
                            onCheckedChange = onCaseChargingSoundsToggle
                        )
                    }

                    if (modelSpec.supportsToneVolume) {
                        var localToneVol by remember(toneVolume) { mutableFloatStateOf(toneVolume.toFloat()) }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Tone & Sound Effects Volume",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Chimes, mode-switch & low-battery alerts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${localToneVol.toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Slider(
                            value = localToneVol,
                            onValueChange = { localToneVol = it },
                            onValueChangeFinished = { onToneVolumeChange(localToneVol.toInt()) },
                            valueRange = 15f..100f
                        )
                    }
                }
            }
        }

        // Acoustic & Call Processing Card
        if (showVoiceIsolation || showLoudSoundReduction) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Acoustic Protection & Calls",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (showVoiceIsolation) {
                        SonoKitToggleRow(
                            icon = Icons.Rounded.RecordVoiceOver,
                            title = "Voice Isolation (AAC-ELD)",
                            subtitle = "Dual beamforming mics isolate speech in wind & crowds",
                            checked = voiceIsolationEnabled,
                            onCheckedChange = onVoiceIsolationToggle
                        )
                    }
                    if (showVoiceIsolation && showLoudSoundReduction) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    if (showLoudSoundReduction) {
                        SonoKitToggleRow(
                            icon = Icons.Rounded.Hearing,
                            title = "Loud Sound Reduction",
                            subtitle = "Attenuates high-decibel environmental bursts",
                            checked = loudSoundReductionEnabled,
                            onCheckedChange = onLoudSoundReductionToggle
                        )
                    }
                }
            }
        }

        // Digital Crown Rotation Picker Card (AirPods Max)
        if (showDigitalCrown) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Digital Crown Rotation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Volume Increase Direction", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    SonoKitSegmentedPillBar(
                        options = listOf("Clockwise Up", "Counter-Clockwise Up"),
                        selectedOption = digitalCrownRotation,
                        onOptionSelected = onDigitalCrownRotationChange,
                        labelProvider = { dir ->
                            if (dir == "Clockwise Up") "Clockwise" else "Counter-Clockwise"
                        }
                    )
                }
            }
        }

        // Spatial Audio & Head Tracking Card (strictly gated)
        if (showSpatialAudio || showHeadTracking) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Spatial Audio & Head Tracking",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = "OS: $spatializerStatus",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val spatialChoice = when {
                        !isSpatialAudioEnabled -> "Off"
                        isHeadTrackingEnabled && showHeadTracking -> "Head Tracked"
                        else -> "Fixed"
                    }
                    val spatialOptions = if (showHeadTracking) {
                        listOf("Off", "Fixed", "Head Tracked")
                    } else {
                        listOf("Off", "Fixed")
                    }
                    SonoKitSegmentedPillBar(
                        options = spatialOptions,
                        selectedOption = spatialChoice,
                        onOptionSelected = { mode ->
                            when (mode) {
                                "Off" -> {
                                    onSpatialAudioToggle(false)
                                    if (showHeadTracking) onHeadTrackingToggle(false)
                                }
                                "Fixed" -> {
                                    onSpatialAudioToggle(true)
                                    if (showHeadTracking) onHeadTrackingToggle(false)
                                }
                                else -> {
                                    onSpatialAudioToggle(true)
                                    onHeadTrackingToggle(true)
                                }
                            }
                        },
                        labelProvider = { it },
                        iconProvider = { mode ->
                            when (mode) {
                                "Head Tracked" -> Icons.Rounded.Sensors
                                "Fixed" -> Icons.Rounded.SurroundSound
                                else -> Icons.Rounded.Headphones
                            }
                        }
                    )
                }
            }
        }

        // Smart Automation Switches Card (every row strictly gated)
        if (showConversationAwareness || showEarDetection || showPersonalizedVolume || showSleepDetection || showAutomaticHeadDetection) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Audio & Smart Automation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val smartRows = buildList<@Composable () -> Unit> {
                        if (showConversationAwareness) {
                            add {
                                Column {
                                    if (conversationAwarenessDucking) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        ) {
                                            Text(
                                                text = "Speaking (Ducked)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    SonoKitToggleRow(
                                        icon = Icons.Rounded.RecordVoiceOver,
                                        title = "Conversation Awareness",
                                        subtitle = "Lowers media volume and boosts speech when talking",
                                        checked = conversationAwareness,
                                        onCheckedChange = onConversationAwarenessToggle
                                    )
                                }
                            }
                        }
                        if (showPersonalizedVolume) {
                            add {
                                SonoKitToggleRow(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    title = "Personalized Volume",
                                    subtitle = "Adapts media volume to your environment",
                                    checked = personalizedVolumeEnabled,
                                    onCheckedChange = onPersonalizedVolumeToggle
                                )
                            }
                        }
                        if (showEarDetection) {
                            add {
                                SonoKitToggleRow(
                                    icon = Icons.Rounded.Headset,
                                    title = "Automatic Ear Detection",
                                    subtitle = "Auto pauses/resumes Android media when removed/inserted",
                                    checked = inEarDetection,
                                    onCheckedChange = onInEarDetectionToggle
                                )
                            }
                        }
                        if (showAutomaticHeadDetection) {
                            add {
                                SonoKitToggleRow(
                                    icon = Icons.Rounded.Headphones,
                                    title = "Automatic Head Detection",
                                    subtitle = "Transfers audio when placed on head",
                                    checked = automaticHeadDetectionEnabled,
                                    onCheckedChange = onAutomaticHeadDetectionToggle
                                )
                            }
                        }
                        if (showSleepDetection) {
                            add {
                                SonoKitToggleRow(
                                    icon = Icons.Rounded.Bedtime,
                                    title = "Pause Media When Falling Asleep",
                                    subtitle = "Detects sleep state and pauses playback",
                                    checked = sleepDetectionEnabled,
                                    onCheckedChange = onSleepDetectionToggle
                                )
                            }
                        }
                    }

                    smartRows.forEachIndexed { index, renderRow ->
                        renderRow()
                        if (index < smartRows.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Headphone Accommodations, Balance & Mono Audio (OS DSP Pipeline)
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Headphone Accommodations & Accessibility",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Applied in real time via SonoKit 31-Band Android DSP",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Tone & Vocal Clarity Tuning",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                SonoKitSegmentedPillBar(
                    options = listOf("Balanced", "Vocal Clarity", "Brightness", "Warm"),
                    selectedOption = accommodationTone,
                    onOptionSelected = onAccommodationToneChange,
                    labelProvider = { it }
                )

                var localBalance by remember(audioBalance) { mutableFloatStateOf(audioBalance) }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Left / Right Balance",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val balText = when {
                            localBalance < -0.05f -> "L ${(kotlin.math.abs(localBalance) * 100).toInt()}%"
                            localBalance > 0.05f -> "R ${(localBalance * 100).toInt()}%"
                            else -> "Center"
                        }
                        Text(
                            text = balText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (kotlin.math.abs(localBalance) > 0.02f) {
                            TextButton(onClick = {
                                localBalance = 0.0f
                                onResetAudioBalance()
                            }) {
                                Text("Reset", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Slider(
                    value = localBalance,
                    onValueChange = { localBalance = it },
                    onValueChangeFinished = { onAudioBalanceChange(localBalance) },
                    valueRange = -1.0f..1.0f
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenAccessibilitySettings,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mono Audio (Android Accessibility Settings)")
                }
            }
        }

        // Honest Ecosystem / Hardware Notes Card
        if (modelSpec.supportsCaseSpeaker) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Case Find My Speaker & Live Translation use Apple iCloud-encrypted proximity keys / iOS host APIs and are gated to Apple devices. All AAP listening modes, cycle list, stem mapping, mic selection, tone volume, battery telemetry, and in-ear detection run directly over L2CAP 0x1001.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// BACKWARD COMPATIBILITY: Keep old AirPods4DetailLayout signature but delegate to new tier-aware layout
@Composable
fun AirPods4DetailLayout(
    currentAncMode: AncMode,
    isSpatialAudioEnabled: Boolean,
    isHeadTrackingEnabled: Boolean,
    stemSqueezeAction: String,
    conversationAwareness: Boolean,
    inEarDetection: Boolean,
    leftBattery: Int? = 95,
    rightBattery: Int? = 92,
    caseBattery: Int? = 80,
    singleBattery: Int? = null,
    hardwareModelName: String = "AirPods",
    voiceIsolationEnabled: Boolean = true,
    loudSoundReductionEnabled: Boolean = true,
    digitalCrownRotation: String = "Clockwise Up",
    headGesturesEnabled: Boolean = true,
    volumeSwipeEnabled: Boolean = true,
    ambientSliderLevel: Float = 1.0f,
    showNoiseControl: Boolean = true,
    showConversationAwareness: Boolean = true,
    showVoiceIsolation: Boolean = false,
    showLoudSoundReduction: Boolean = false,
    showDigitalCrown: Boolean = false,
    showVolumeSwipe: Boolean = true,
    showAmbientSlider: Boolean = false,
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
    modifier: Modifier = Modifier
) {
    // Build a temporary AppleModelSpec from the show* flags for backward compatibility
    val tempSpec = remember {
        // Infer from show* flags - crude but works for legacy calls
        // New code should use AirPodsDetailLayout directly with real spec
        AppleModelSpec(
            modelId = 0,
            name = hardwareModelName,
            chipset = "H2",
            formFactor = if (showDigitalCrown) FormFactor.HEADPHONES else FormFactor.EARBUDS,
            supportsAnc = showNoiseControl,
            supportsAdaptive = showNoiseControl && showAmbientSlider,
            supportsVoiceIsolation = showVoiceIsolation,
            supportsLoudSoundReduction = showLoudSoundReduction,
            supportsDigitalCrown = showDigitalCrown,
            supportsVolumeSwipe = showVolumeSwipe,
            supportsAmbientSlider = showAmbientSlider,
            supportsConversationAwareness = showConversationAwareness,
            supportsSingleBattery = singleBattery != null,
            supportsPersonalizedVolume = true,
            supportsSleepDetection = true,
            supportsAutomaticHeadDetection = showDigitalCrown
        )
    }
    val tempCapabilities = remember {
        val caps = mutableSetOf<DeviceCapability>()
        if (showNoiseControl) caps.add(DeviceCapability.NoiseControl)
        if (showConversationAwareness) caps.add(DeviceCapability.ConversationAwareness)
        if (showVoiceIsolation) caps.add(DeviceCapability.VoiceIsolation)
        if (showLoudSoundReduction) caps.add(DeviceCapability.LoudSoundReduction)
        if (showDigitalCrown) caps.add(DeviceCapability.DigitalCrownRotation)
        if (showVolumeSwipe) caps.add(DeviceCapability.StemSqueezeVolumeSwipe)
        if (showAmbientSlider) caps.add(DeviceCapability.AmbientSlider)
        caps.add(DeviceCapability.EarDetection)
        caps.add(DeviceCapability.HeadGestures)
        caps.add(DeviceCapability.StemTouchControls)
        if (singleBattery != null) caps.add(DeviceCapability.SingleBattery(95, false)) else caps.add(DeviceCapability.BatteryMatrix(95, 92, 80))
        caps
    }

    AirPodsDetailLayout(
        modelSpec = tempSpec,
        capabilities = tempCapabilities,
        currentAncMode = currentAncMode,
        isSpatialAudioEnabled = isSpatialAudioEnabled,
        isHeadTrackingEnabled = isHeadTrackingEnabled,
        stemSqueezeAction = stemSqueezeAction,
        conversationAwareness = conversationAwareness,
        inEarDetection = inEarDetection,
        leftBattery = leftBattery,
        rightBattery = rightBattery,
        caseBattery = caseBattery,
        singleBattery = singleBattery,
        voiceIsolationEnabled = voiceIsolationEnabled,
        loudSoundReductionEnabled = loudSoundReductionEnabled,
        digitalCrownRotation = digitalCrownRotation,
        headGesturesEnabled = headGesturesEnabled,
        volumeSwipeEnabled = volumeSwipeEnabled,
        ambientSliderLevel = ambientSliderLevel,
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
        onAmbientSliderChange = onAmbientSliderChange,
        modifier = modifier
    )
}

@Composable
fun SonyMdrDetailLayout(
    capabilities: SonyMdrCapabilities,
    // State values from driver (observed via StateFlow)
    ldacHighRes: Boolean = true,
    ancLevel: Int = 15,
    currentAncMode: AncMode = AncMode.ANC,
    speakToChatEnabled: Boolean = false,
    speakToChatSensitivity: String = "Auto",
    speakToChatPauseTime: String = "10s",
    adaptiveSoundControlEnabled: Boolean = false,
    adaptiveSoundControlMode: String = "Adaptive",
    wearingDetectionEnabled: Boolean = true,
    quickAttentionEnabled: Boolean = false,
    autoNCOptimizerEnabled: Boolean = true,
    dseeEnabled: Boolean = true,
    dseeMode: String = "Auto",
    spatialSoundMode: String = "Off",
    headTrackingEnabled: Boolean = false,
    eqPreset: String = "Clear Bass",
    multipointEnabled: Boolean = true,
    activeMultipointDevice: Int = 0,
    codecPriority: String = "Auto",
    buttonLeftAction: String = "NC/Ambient",
    buttonRightAction: String = "Voice Assistant",
    autoPowerOffTime: String = "30m",
    voiceGuidanceEnabled: Boolean = true,
    voiceGuidanceLanguage: String = "English",
    ncAlertEnabled: Boolean = false,
    windNoiseReductionEnabled: Boolean = true,
    // Callbacks
    onLdacToggle: (Boolean) -> Unit = {},
    onAncLevelChange: (Int) -> Unit = {},
    onAncModeChange: (AncMode) -> Unit = {},
    onSpeakToChatToggle: (Boolean) -> Unit = {},
    onSpeakToChatSensitivityChange: (String) -> Unit = {},
    onSpeakToChatPauseTimeChange: (String) -> Unit = {},
    onAdaptiveSoundControlToggle: (Boolean) -> Unit = {},
    onAdaptiveSoundControlModeChange: (String) -> Unit = {},
    onWearingDetectionToggle: (Boolean) -> Unit = {},
    onQuickAttentionToggle: (Boolean) -> Unit = {},
    onAutoNCOptimizerToggle: (Boolean) -> Unit = {},
    onDseeToggle: (Boolean) -> Unit = {},
    onDseeModeChange: (String) -> Unit = {},
    onSpatialSoundModeChange: (String) -> Unit = {},
    onHeadTrackingToggle: (Boolean) -> Unit = {},
    onEqPresetChange: (String) -> Unit = {},
    onMultipointToggle: (Boolean) -> Unit = {},
    onActiveMultipointDeviceChange: (Int) -> Unit = {},
    onCodecPriorityChange: (String) -> Unit = {},
    onButtonMappingChange: (String, String) -> Unit = { _, _ -> },
    onAutoPowerOffChange: (String) -> Unit = {},
    onVoiceGuidanceToggle: (Boolean) -> Unit = {},
    onVoiceGuidanceLanguageChange: (String) -> Unit = {},
    onNCAlertToggle: (Boolean) -> Unit = {},
    onWindNoiseReductionToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tier = capabilities.tier
    val formFactor = capabilities.formFactor
    val isTWS = formFactor == SonyFormFactor.TWS
    val isOverEar = formFactor == SonyFormFactor.OVER_EAR

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Tier Badge Header Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Sony Headphones Connect", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Tier: ${tier.name} • ${if (isTWS) "TWS" else "Over-Ear"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                        }
                    }
                    // Battery indicator
                    if (capabilities.supportsCaseBattery) {
                        BatteryItem(title = "Case", percent = 85, icon = Icons.Rounded.BatteryFull)
                    } else {
                        BatteryItem(title = "Battery", percent = 88, icon = Icons.Rounded.BatteryChargingFull)
                    }
                }
            }
        }

        // ===== CORE AUDIO (All ANC models) =====

        // LDAC High-Res Card (All models with LDAC support)
        if (capabilities.supportsLDAC) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.HighQuality, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("High-Res LDAC Audio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(if (ldacHighRes) "990 kbps (Sound Quality Priority)" else "330 kbps (Connection Priority)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = ldacHighRes, onCheckedChange = onLdacToggle)
                    }
                }
            }
        }

        // ANC Level Control (Granular 0-20 for models with ncLevels >= 20)
        if (capabilities.supportsAncLevel) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Hearing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Noise Cancelling Level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Level: $ancLevel / 20", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Slider(
                        value = ancLevel.toFloat(),
                        onValueChange = { onAncLevelChange(it.toInt()) },
                        valueRange = 0f..20f,
                        steps = 19
                    )
                }
            }
        }

        // ANC Mode Selector (OFF/ANC/Transparency/Adaptive)
        if (capabilities.supportsAncMode) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Headset, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Noise Control Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE).forEach { mode ->
                            val isSelected = currentAncMode == mode
                            FilterChip(
                                selected = isSelected,
                                onClick = { onAncModeChange(mode) },
                                label = {
                                    Text(
                                        text = when (mode) {
                                            AncMode.OFF -> "Off"
                                            AncMode.ANC -> "Noise Cancellation"
                                            AncMode.TRANSPARENCY -> "Transparency"
                                            AncMode.ADAPTIVE -> "Adaptive"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }

        // ===== SMART FEATURES (Tier-dependent) =====

        // Speak-to-Chat
        if (capabilities.supportsSpeakToChat) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Speak-to-Chat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Switch(checked = speakToChatEnabled, onCheckedChange = onSpeakToChatToggle)
                    }

                    if (speakToChatEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Sensitivity:", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Auto", "High", "Low").forEach { sens ->
                                FilterChip(
                                    selected = speakToChatSensitivity == sens,
                                    onClick = { onSpeakToChatSensitivityChange(sens) },
                                    label = { Text(sens, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Pause Time:", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("5s", "10s", "15s", "30s").forEach { time ->
                                FilterChip(
                                    selected = speakToChatPauseTime == time,
                                    onClick = { onSpeakToChatPauseTimeChange(time) },
                                    label = { Text(time, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Adaptive Sound Control
        if (capabilities.supportsAdaptiveSoundControl) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Adaptive Sound Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Detects actions & location profiles", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = adaptiveSoundControlEnabled, onCheckedChange = onAdaptiveSoundControlToggle)
                    }

                    if (adaptiveSoundControlEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Mode:", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Adaptive", "NC Max", "NC", "Ambient", "Off").forEach { mode ->
                                FilterChip(
                                    selected = adaptiveSoundControlMode == mode,
                                    onClick = { onAdaptiveSoundControlModeChange(mode) },
                                    label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Wearing Detection
        if (capabilities.supportsWearingDetection) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.Sensors, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Wearing Detection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Auto pause when removed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = wearingDetectionEnabled, onCheckedChange = onWearingDetectionToggle)
                    }
                }
            }
        }

        // Quick Attention (Over-ear only - cover right cup)
        if (capabilities.supportsQuickAttention && isOverEar) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Quick Attention", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Cover right cup for ambient sound", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = quickAttentionEnabled, onCheckedChange = onQuickAttentionToggle)
                    }
                }
            }
        }

        // Auto NC Optimizer
        if (capabilities.supportsAutoNCOptimizer) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Auto NC Optimizer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Optimizes ANC for atmospheric pressure", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = autoNCOptimizerEnabled, onCheckedChange = onAutoNCOptimizerToggle)
                    }
                }
            }
        }

        // ===== AUDIO QUALITY (Tier-dependent) =====

        // DSEE
        if (capabilities.supportsDSEE) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.HighQuality, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("DSEE ${capabilities.dseeType}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Upscales compressed audio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = dseeEnabled, onCheckedChange = onDseeToggle)
                    }

                    if (dseeEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Mode:", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Auto", "On", "Off").forEach { mode ->
                                FilterChip(
                                    selected = dseeMode == mode,
                                    onClick = { onDseeModeChange(mode) },
                                    label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 360 Reality Audio
        if (capabilities.supports360RA) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.SurroundSound, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("360 Reality Audio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Immersive spatial audio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = spatialSoundMode != "Off", onCheckedChange = { enabled ->
                            onSpatialSoundModeChange(if (enabled) "Fixed" else "Off")
                        })
                    }
                }
            }
        }

        // Spatial Sound & Head Tracking
        if (capabilities.supportsSpatialSound) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.SurroundSound, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Spatial Sound", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("3D soundstage with head tracking", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Mode:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Off", "Fixed", "Head Tracking").forEach { mode ->
                            FilterChip(
                                selected = spatialSoundMode == mode,
                                onClick = { onSpatialSoundModeChange(mode) },
                                label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (capabilities.supportsHeadTracking) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Rounded.Sensors, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Head Tracking", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Dynamic motion sensor tracking", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(checked = headTrackingEnabled, onCheckedChange = onHeadTrackingToggle)
                        }
                    }
                }
            }
        }

        // EQ Presets
        if (capabilities.supportsEQPresets) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Equalizer Presets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Clear Bass", "Bright", "Excited", "Mellow", "Relaxed", "Vocal", "Custom").forEach { preset ->
                            val isSelected = eqPreset == preset
                            FilterChip(
                                selected = isSelected,
                                onClick = { onEqPresetChange(preset) },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }

        // ===== CONNECTIVITY (Tier-dependent) =====

        // Multipoint
        if (capabilities.supportsMultipoint) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.BluetoothConnected, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Multipoint Connection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Connect to 2 devices simultaneously", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = multipointEnabled, onCheckedChange = onMultipointToggle)
                    }

                    if (multipointEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Active Device:", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Primary", "Secondary").forEachIndexed { index, device ->
                                val isSelected = activeMultipointDevice == index
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onActiveMultipointDeviceChange(index) },
                                    label = { Text(device, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Codec Selection
        if (capabilities.supportsCodecSelection) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.HighQuality, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Codec Priority", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Auto", "LDAC", "AAC", "SBC", "LC3").forEach { codec ->
                            val isSelected = codecPriority == codec
                            FilterChip(
                                selected = isSelected,
                                onClick = { onCodecPriorityChange(codec) },
                                label = { Text(codec, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // Button Customization
        if (capabilities.supportsButtonCustomization) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Button Customization", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Left Button:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("NC/Ambient", "Voice Assistant", "Quick Attention", "Off").forEach { action ->
                            val isSelected = buttonLeftAction == action
                            FilterChip(
                                selected = isSelected,
                                onClick = { onButtonMappingChange(action, buttonRightAction) },
                                label = { Text(action, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Right Button:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Voice Assistant", "NC/Ambient", "Quick Attention", "Off").forEach { action ->
                            val isSelected = buttonRightAction == action
                            FilterChip(
                                selected = isSelected,
                                onClick = { onButtonMappingChange(buttonLeftAction, action) },
                                label = { Text(action, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // ===== CONVENIENCE (Tier-dependent) =====

        // Auto Power Off
        if (capabilities.supportsAutoPowerOff) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.AvTimer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Auto Power Off", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Off", "5m", "30m", "60m").forEach { time ->
                            val isSelected = autoPowerOffTime == time
                            FilterChip(
                                selected = isSelected,
                                onClick = { onAutoPowerOffChange(time) },
                                label = { Text(time, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // Voice Guidance
        if (capabilities.supportsVoiceGuidance) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Voice Guidance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Spoken notifications", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = voiceGuidanceEnabled, onCheckedChange = onVoiceGuidanceToggle)
                    }

                    if (voiceGuidanceEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Language:", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("English", "Japanese", "Chinese", "Korean").forEach { lang ->
                                val isSelected = voiceGuidanceLanguage == lang
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onVoiceGuidanceLanguageChange(lang) },
                                    label = { Text(lang, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // NC Alert
        if (capabilities.supportsNCAlert) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("NC Alert", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Notifies when ANC is affected by fit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = ncAlertEnabled, onCheckedChange = onNCAlertToggle)
                    }
                }
            }
        }

        // Wind Noise Reduction
        if (capabilities.supportsWindNoiseReduction) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.Air, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Wind Noise Reduction", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Reduces wind noise during calls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = windNoiseReductionEnabled, onCheckedChange = onWindNoiseReductionToggle)
                    }
                }
            }
        }

        // Ambient Sound Control (separate from ANC modes)
        if (capabilities.supportsAmbientSoundControl) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Hearing, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ambient Sound Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Off", "Voice", "Normal", "Wind Noise Reduction").forEach { mode ->
                            FilterChip(
                                selected = false, // Would need separate state
                                onClick = { },
                                label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BoseDetailLayout(
    quietMode: Boolean,
    ancLevel: Float,
    multiPointEnabled: Boolean,
    onQuietModeToggle: (Boolean) -> Unit,
    onAncLevelChange: (Float) -> Unit,
    onMultiPointToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Quiet / Aware Mode Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Bose Quiet / Aware Mode Switcher", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilterChip(
                        selected = quietMode,
                        onClick = { onQuietModeToggle(true) },
                        label = { Text("Quiet Mode (Max ANC)", style = MaterialTheme.typography.labelMedium) }
                    )
                    FilterChip(
                        selected = !quietMode,
                        onClick = { onQuietModeToggle(false) },
                        label = { Text("Aware Mode (Pass-Through)", style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }

        // Adjustable ANC Level Slider Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Adjustable ANC Level (0 to 10)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Current ANC Intensity: ${ancLevel.toInt()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = ancLevel,
                    onValueChange = onAncLevelChange,
                    valueRange = 0f..10f,
                    steps = 9
                )
            }
        }

        // Multi-Point Connection Manager Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.BluetoothConnected, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Multi-Point Bluetooth Connection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Simultaneous connection to 2 devices", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = multiPointEnabled, onCheckedChange = onMultiPointToggle)
                }
            }
        }
    }
}

@Composable
fun JBLGalaxyDetailLayout(
    ambientAware: Boolean,
    talkThru: Boolean,
    gamingMode: Boolean,
    findMyRingerActive: Boolean,
    onAmbientAwareToggle: (Boolean) -> Unit,
    onTalkThruToggle: (Boolean) -> Unit,
    onGamingModeToggle: (Boolean) -> Unit,
    onFindMyRingerToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Ambient Aware & TalkThru Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Ambient Aware", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Blends environmental audio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = ambientAware, onCheckedChange = onAmbientAwareToggle)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TalkThru", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Lowers music & amplifies speech", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = talkThru, onCheckedChange = onTalkThruToggle)
                }
            }
        }

        // Low Latency Gaming Mode Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Low Latency Gaming Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Ultra-low audio latency (~40ms)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = gamingMode, onCheckedChange = onGamingModeToggle)
                }
            }
        }

        // Find My Earbuds Ringer Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Find My Earbuds Ringer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Emits high-pitch acoustic chirp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = onFindMyRingerToggle,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (findMyRingerActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(if (findMyRingerActive) "Stop Chirp" else "Play Beep")
                    }
                }
            }
        }
    }
}

@Composable
fun GenericAudioDetailLayout(
    device: AudioDeviceMetadata,
    volumeTrimDb: Float,
    onVolumeTrimChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Codec & Inspection Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (device.isWired) Icons.Rounded.Cable else Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (device.isWired) "Wired Audio Interface" else "Generic Bluetooth Audio Profile",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Route Status: ${if (device.connectionState == ConnectionState.CONNECTED) "Active Output" else "Disconnected"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { },
                        label = { Text("Active Codec: ${device.activeCodec.name}", fontWeight = FontWeight.Bold) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    )

                    device.rssi?.let { rssiVal ->
                        AssistChip(
                            onClick = { },
                            label = { Text("Signal: $rssiVal dBm") }
                        )
                    }
                }
            }
        }

        // Gain Trim Slider Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Device Gain Trim (-12 dB to +12 dB)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Current Gain: ${"%.1f".format(volumeTrimDb)} dB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = volumeTrimDb,
                    onValueChange = onVolumeTrimChange,
                    valueRange = -12f..12f
                )
            }
        }
    }
}

@Composable
fun BoatDetailLayout(
    beastMode: Boolean,
    enxMode: Boolean,
    currentAncMode: AncMode,
    leftBattery: Int? = 90,
    rightBattery: Int? = 88,
    caseBattery: Int? = 75,
    singleBattery: Int? = null,
    onBeastModeToggle: (Boolean) -> Unit,
    onEnxModeToggle: (Boolean) -> Unit,
    onAncModeChange: (AncMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // boAt Battery Telemetry Matrix (GATT 0x180F / 0x2A19)
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.BatteryFull, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("boAt Battery Telemetry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("BLE GATT Service 0x180F / Char 0x2A19", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (singleBattery != null) {
                    BatteryItem(title = "Single Battery", percent = singleBattery, icon = Icons.Rounded.BatteryChargingFull)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BatteryItem(title = "Left Airdope", percent = leftBattery ?: 90, icon = Icons.Rounded.BatteryChargingFull)
                        BatteryItem(title = "Right Airdope", percent = rightBattery ?: 88, icon = Icons.Rounded.BatteryChargingFull)
                        BatteryItem(title = "Case", percent = caseBattery ?: 75, icon = Icons.Rounded.BatteryFull)
                    }
                }
            }
        }

        // Beast Mode Low Latency (~40ms) Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("boAt Beast™ Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Ultra-Low Latency (~40ms gaming mode)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = beastMode, onCheckedChange = onBeastModeToggle)
                }
            }
        }

        // ENx™ Noise Cancellation & Transparency Mode Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("ENx™ Environmental Noise Cancellation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Quad-mic voice isolation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = enxMode, onCheckedChange = onEnxModeToggle)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY).forEach { mode ->
                        val isSelected = currentAncMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { onAncModeChange(mode) },
                            label = {
                                Text(
                                    text = when (mode) {
                                        AncMode.OFF -> "Off"
                                        AncMode.ANC -> "ENx ANC"
                                        AncMode.TRANSPARENCY -> "Pass-Through"
                                        else -> mode.name
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        }

        // Vendor SPP RFCOMM Channel Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.BluetoothConnected, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Vendor SPP RFCOMM Link", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("UUID: 00001101-0000-1000-8000-00805F9B34FB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun NoiseDetailLayout(
    hyperSyncConnected: Boolean,
    quadMicEnc: Boolean,
    gamingMode: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onQuadMicEncToggle: (Boolean) -> Unit,
    onGamingModeToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // HyperSync Connection Status Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.BluetoothConnected, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Noise HyperSync™ Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Instant pairing & seamless audio link", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    AssistChip(
                        onClick = { },
                        label = { Text(if (hyperSyncConnected) "Active" else "Inactive", fontWeight = FontWeight.Bold) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    )
                }
            }
        }

        // Quad Mic ENC Toggle Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Quad Mic ENC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Environmental noise reduction during calls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = quadMicEnc, onCheckedChange = onQuadMicEncToggle)
                }
            }
        }

        // Low Latency Gaming Mode Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Low Latency Gaming Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Super low audio lag for gaming (~45ms)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = gamingMode, onCheckedChange = onGamingModeToggle)
                }
            }
        }
    }
}

@Composable
fun BoultDetailLayout(
    combatMode: Boolean,
    zenEnc: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onCombatModeToggle: (Boolean) -> Unit,
    onZenEncToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Combat Low Latency Mode (~45ms) Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Boult Combat™ Gaming Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Ultra-Low Latency (~45ms)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = combatMode, onCheckedChange = onCombatModeToggle)
                }
            }
        }

        // Zen ENC Noise Reduction Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Zen™ ENC Noise Reduction", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Environmental Noise Cancellation for calls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = zenEnc, onCheckedChange = onZenEncToggle)
                }
            }
        }
    }
}

@Composable
fun IndianBrandDetailLayout(
    device: AudioDeviceMetadata,
    lowLatency: Boolean,
    encEnabled: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onLowLatencyToggle: (Boolean) -> Unit,
    onEncToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Low Latency Mode Switch Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Low Latency Gaming Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Low delay audio pipeline (~50ms)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = lowLatency, onCheckedChange = onLowLatencyToggle)
                }
            }
        }

        // Environmental Noise Cancellation (ENC) Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Environmental Noise Cancellation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Mic noise filter during calls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = encEnabled, onCheckedChange = onEncToggle)
                }
            }
        }

        // Battery Telemetry Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.BatteryFull, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Battery Telemetry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("A2DP / HFP / BLE GATT 0x180F Service", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Level: ${batteryState.displayString}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EarbudsControlLayout(
    leftBattery: Int? = 95,
    rightBattery: Int? = 92,
    caseBattery: Int? = 80,
    currentAncMode: AncMode = AncMode.ANC,
    gestureAction: String = "ANC Toggle",
    conversationAwareness: Boolean = true,
    inEarDetection: Boolean = true,
    gameMode: Boolean = false,
    onAncModeChange: (AncMode) -> Unit = {},
    onGestureActionChange: (String) -> Unit = {},
    onConversationAwarenessToggle: (Boolean) -> Unit = {},
    onInEarDetectionToggle: (Boolean) -> Unit = {},
    onGameModeToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Battery Matrix Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Earbuds Battery Matrix",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BatteryItem(title = "Left Earbud", percent = leftBattery ?: 95, icon = Icons.Rounded.BatteryChargingFull)
                    BatteryItem(title = "Right Earbud", percent = rightBattery ?: 92, icon = Icons.Rounded.BatteryChargingFull)
                    BatteryItem(title = "Case", percent = caseBattery ?: 80, icon = Icons.Rounded.BatteryFull)
                }
            }
        }

        // Noise Control Selector Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Headset,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Noise Control Mode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE).forEach { mode ->
                        val isSelected = currentAncMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { onAncModeChange(mode) },
                            label = {
                                Text(
                                    text = when (mode) {
                                        AncMode.OFF -> "Off"
                                        AncMode.ANC -> "ANC"
                                        AncMode.TRANSPARENCY -> "Transparency"
                                        AncMode.ADAPTIVE -> "Adaptive"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        }

        // Stem/Touch Gesture Controls Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Stem / Touch Gesture Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Long Press Gesture Action:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ANC Toggle", "Voice Assistant", "Play/Pause", "Off").forEach { action ->
                        val isSelected = gestureAction == action
                        FilterChip(
                            selected = isSelected,
                            onClick = { onGestureActionChange(action) },
                            label = { Text(action, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Smart Earbud Features Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Conversation Awareness", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Lowers volume when speaking", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = conversationAwareness, onCheckedChange = onConversationAwarenessToggle)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Automatic In-Ear Detection", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Auto pauses music when removed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = inEarDetection, onCheckedChange = onInEarDetectionToggle)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Low-Latency Game Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Ultra-low audio latency (~40ms)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = gameMode, onCheckedChange = onGameModeToggle)
                }
            }
        }
    }
}

@Composable
fun HeadphonesControlLayout(
    ancLevel: Float = 15.0f,
    headbandWearingSensor: Boolean = true,
    spatialAudioEnabled: Boolean = true,
    headTrackingEnabled: Boolean = true,
    highResLdacAptx: Boolean = true,
    speakToChat: Boolean = false,
    speakToChatSensitivity: String = "Auto",
    onAncLevelChange: (Float) -> Unit = {},
    onHeadbandWearingSensorToggle: (Boolean) -> Unit = {},
    onSpatialAudioToggle: (Boolean) -> Unit = {},
    onHeadTrackingToggle: (Boolean) -> Unit = {},
    onHighResLdacAptxToggle: (Boolean) -> Unit = {},
    onSpeakToChatToggle: (Boolean) -> Unit = {},
    onSpeakToChatSensitivityChange: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Over-ear ANC Level Slider Card (0 to 20)
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.Hearing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Over-Ear ANC Level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Intensity: ${ancLevel.toInt()} / 20", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = ancLevel,
                    onValueChange = onAncLevelChange,
                    valueRange = 0f..20f,
                    steps = 19
                )
            }
        }

        // Headband Wearing Sensor Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Headband Wearing Sensor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Auto pause music when headband removed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = headbandWearingSensor, onCheckedChange = onHeadbandWearingSensorToggle)
                }
            }
        }

        // Spatial Audio & Head Tracking Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.SurroundSound, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("3D Spatial Audio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Immersive spatial soundfield", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = spatialAudioEnabled, onCheckedChange = onSpatialAudioToggle)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Sensors, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Head Tracking", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Dynamic motion sensor tracking", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = headTrackingEnabled, onCheckedChange = onHeadTrackingToggle)
                }
            }
        }

        // High-Res LDAC / aptX HD Switch Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.HighQuality, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("High-Res LDAC / aptX HD Switch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(if (highResLdacAptx) "990 kbps (Quality Priority)" else "330 kbps (Connection Priority)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = highResLdacAptx, onCheckedChange = onHighResLdacAptxToggle)
                }
            }
        }

        // Speak-to-Chat Sensitivity Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Speak-to-Chat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Switch(checked = speakToChat, onCheckedChange = onSpeakToChatToggle)
                }

                if (speakToChat) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Sensitivity:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Auto", "High", "Low").forEach { sens ->
                            FilterChip(
                                selected = speakToChatSensitivity == sens,
                                onClick = { onSpeakToChatSensitivityChange(sens) },
                                label = { Text(sens, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpeakerControlLayout(
    isStereoPairLinked: Boolean = false,
    outdoorBassBoost: Boolean = false,
    ledMode: String = "Spectrum",
    gainTrimDb: Float = 0.0f,
    multiHostEnabled: Boolean = false,
    onStereoPairToggle: () -> Unit = {},
    onOutdoorBassBoostToggle: (Boolean) -> Unit = {},
    onLedModeChange: (String) -> Unit = {},
    onGainTrimChange: (Float) -> Unit = {},
    onMultiHostToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // TWS Stereo Pair / PartyBoost Link Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Speaker, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("TWS Stereo Pair / PartyBoost Link", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(if (isStereoPairLinked) "Linked as Left + Right Channel Pair" else "Single Speaker Output", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = onStereoPairToggle,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isStereoPairLinked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(if (isStereoPairLinked) "Unlink Pair" else "Link Speaker")
                    }
                }
            }
        }

        // Outdoor Boost / Bass Boost Toggle Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Outdoor Boost / Bass Boost", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Enhances outdoor loudness & low-end punch", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = outdoorBassBoost, onCheckedChange = onOutdoorBassBoostToggle)
                }
            }
        }

        // Party LED Light Mode Selector Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Party LED Light Mode Selector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Off", "Pulse", "Spectrum", "Rhythm").forEach { mode ->
                        val isSelected = ledMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { onLedModeChange(mode) },
                            label = { Text(mode, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }

        // Master Output Gain Trim Slider Card (-12 dB to +12 dB)
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Master Output Gain Trim (-12 dB to +12 dB)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Current Trim: ${"%.1f".format(gainTrimDb)} dB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = gainTrimDb,
                    onValueChange = onGainTrimChange,
                    valueRange = -12f..12f
                )
            }
        }

        // Multi-Host Bluetooth Switcher Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.BluetoothConnected, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Multi-Host Bluetooth Switcher", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Simultaneous connection to 2 host phones", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = multiHostEnabled, onCheckedChange = onMultiHostToggle)
                }
            }
        }
    }
}

@Composable
private fun BatteryItem(
    title: String,
    percent: Int,
    icon: ImageVector
) {
    SonoKitBatteryRingItem(
        title = title,
        percent = percent,
        icon = icon
    )
}

@Composable
fun HeaderTelemetryCard(
    batteryState: com.android.sonokit.driver.BatteryState,
    activeCodec: com.android.sonokit.driver.CodecType,
    sampleRateHz: Int = 96000,
    bitDepth: Int = 24,
    silentSyncEnabled: Boolean = true,
    onSilentSyncToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Header Telemetry Matrix",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (batteryState.singleBattery != null) {
                BatteryItem(title = "Single Battery", percent = batteryState.singleBattery, icon = Icons.Rounded.BatteryChargingFull)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BatteryItem(title = "Left Earbud", percent = batteryState.leftEarbud ?: 95, icon = Icons.Rounded.BatteryChargingFull)
                    BatteryItem(title = "Right Earbud", percent = batteryState.rightEarbud ?: 92, icon = Icons.Rounded.BatteryChargingFull)
                    BatteryItem(title = "Charging Case", percent = batteryState.case ?: 85, icon = Icons.Rounded.BatteryFull)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Codec Inspector", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${activeCodec.name} • ${sampleRateHz / 1000} kHz • $bitDepth-bit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                AssistChip(
                    onClick = { },
                    label = { Text("Hi-Res Stream", style = MaterialTheme.typography.labelSmall) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Silent Background Sync", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Telemetry background companion service", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = silentSyncEnabled, onCheckedChange = onSilentSyncToggle)
            }
        }
    }
}

@Composable
fun NoiseControlModule(
    currentAncMode: AncMode,
    ambientLevel: Float,
    onAncModeChange: (AncMode) -> Unit,
    onAmbientLevelChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Noise Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            SonoKitSegmentedPillBar(
                options = listOf(AncMode.OFF, AncMode.TRANSPARENCY, AncMode.ADAPTIVE, AncMode.ANC),
                selectedOption = currentAncMode,
                onOptionSelected = onAncModeChange,
                labelProvider = { mode ->
                    when (mode) {
                        AncMode.OFF -> "Off"
                        AncMode.TRANSPARENCY -> "Transparency"
                        AncMode.ADAPTIVE -> "Adaptive"
                        AncMode.ANC -> "ANC"
                    }
                },
                iconProvider = { mode ->
                    when (mode) {
                        AncMode.OFF -> Icons.Rounded.Headphones
                        AncMode.TRANSPARENCY -> Icons.Rounded.Hearing
                        AncMode.ADAPTIVE -> Icons.Rounded.AutoFixHigh
                        AncMode.ANC -> Icons.Rounded.Headset
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ambient Level", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${ambientLevel.toInt()} / 20",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Slider(
                value = ambientLevel,
                onValueChange = onAmbientLevelChange,
                valueRange = 0f..20f,
                steps = 19
            )
        }
    }
}

@Composable
fun SmartHardwareToggles(
    inEarDetection: Boolean,
    conversationAwareness: Boolean,
    headGestures: Boolean,
    lowLatency: Boolean,
    multiPoint: Boolean,
    ledIndicator: Boolean,
    onInEarDetectionToggle: (Boolean) -> Unit,
    onConversationAwarenessToggle: (Boolean) -> Unit,
    onHeadGesturesToggle: (Boolean) -> Unit,
    onLowLatencyToggle: (Boolean) -> Unit,
    onMultiPointToggle: (Boolean) -> Unit,
    onLedIndicatorToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Smart Hardware Toggles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))

            SonoKitToggleRow(
                icon = Icons.Rounded.Headset,
                title = "In-Ear Detection",
                subtitle = "Auto pause/resume on removal",
                checked = inEarDetection,
                onCheckedChange = onInEarDetectionToggle
            )
            SonoKitToggleRow(
                icon = Icons.Rounded.RecordVoiceOver,
                title = "Conversation Awareness",
                subtitle = "Lowers volume when user speaks",
                checked = conversationAwareness,
                onCheckedChange = onConversationAwarenessToggle
            )
            SonoKitToggleRow(
                icon = Icons.Rounded.Sensors,
                title = "Head Gestures (Nod/Shake)",
                subtitle = "Nod to accept, shake to reject calls",
                checked = headGestures,
                onCheckedChange = onHeadGesturesToggle
            )
            SonoKitToggleRow(
                icon = Icons.Rounded.SportsEsports,
                title = "Low Latency / Gaming Mode",
                subtitle = "Low delay audio pipeline (~40ms)",
                checked = lowLatency,
                onCheckedChange = onLowLatencyToggle
            )
            SonoKitToggleRow(
                icon = Icons.Rounded.BluetoothConnected,
                title = "Multi-Point Connection",
                subtitle = "Connect to 2 devices simultaneously",
                checked = multiPoint,
                onCheckedChange = onMultiPointToggle
            )
            SonoKitToggleRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "LED Indicator",
                subtitle = "Earbud/Case status LED light",
                checked = ledIndicator,
                onCheckedChange = onLedIndicatorToggle
            )
        }
    }
}

@Composable
fun AudioTuningUniversalDspModule(
    isHardwareEq: Boolean,
    audioBalance: Float,
    masterLimiterEnabled: Boolean,
    masterLimiterThreshold: Float,
    onHardwareEqToggle: (Boolean) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onLimiterToggle: (Boolean) -> Unit,
    onLimiterThresholdChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Universal OS DSP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(
                    onClick = { onHardwareEqToggle(!isHardwareEq) },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (isHardwareEq) "Hardware EQ" else "Active OS Pipeline",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("L/R Balance Trim", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "%.2f".format(audioBalance),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Slider(
                value = audioBalance,
                onValueChange = onBalanceChange,
                valueRange = -1.0f..1.0f
            )

            SonoKitToggleRow(
                icon = Icons.Rounded.Tune,
                title = "Master Dynamic Limiter",
                subtitle = "Threshold: ${"%.1f".format(masterLimiterThreshold)} dB",
                checked = masterLimiterEnabled,
                onCheckedChange = onLimiterToggle
            )

            if (masterLimiterEnabled) {
                Slider(
                    value = masterLimiterThreshold,
                    onValueChange = onLimiterThresholdChange,
                    valueRange = -12f..0f
                )
            }
        }
    }
}

@Composable
fun SamsungDetailLayout(
    currentAncMode: AncMode,
    ambientLevel: Float,
    voiceDetect: Boolean,
    gamingMode: Boolean,
    inEarDetection: Boolean,
    headGestures: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onAncModeChange: (AncMode) -> Unit,
    onAmbientLevelChange: (Float) -> Unit,
    onVoiceDetectToggle: (Boolean) -> Unit,
    onGamingModeToggle: (Boolean) -> Unit,
    onInEarDetectionToggle: (Boolean) -> Unit,
    onHeadGesturesToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.fillMaxWidth()) {
        HeaderTelemetryCard(batteryState = batteryState, activeCodec = com.android.sonokit.driver.CodecType.AAC)
        NoiseControlModule(currentAncMode = currentAncMode, ambientLevel = ambientLevel, onAncModeChange = onAncModeChange, onAmbientLevelChange = onAmbientLevelChange)
        SmartHardwareToggles(
            inEarDetection = inEarDetection,
            conversationAwareness = voiceDetect,
            headGestures = headGestures,
            lowLatency = gamingMode,
            multiPoint = true,
            ledIndicator = true,
            onInEarDetectionToggle = onInEarDetectionToggle,
            onConversationAwarenessToggle = onVoiceDetectToggle,
            onHeadGesturesToggle = onHeadGesturesToggle,
            onLowLatencyToggle = onGamingModeToggle,
            onMultiPointToggle = {},
            onLedIndicatorToggle = {}
        )
    }
}

@Composable
fun SennheiserDetailLayout(
    currentAncMode: AncMode,
    ambientLevel: Float,
    highResAudio: Boolean,
    smartPause: Boolean,
    soundZones: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onAncModeChange: (AncMode) -> Unit,
    onAmbientLevelChange: (Float) -> Unit,
    onHighResAudioToggle: (Boolean) -> Unit,
    onSmartPauseToggle: (Boolean) -> Unit,
    onSoundZonesToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.fillMaxWidth()) {
        HeaderTelemetryCard(batteryState = batteryState, activeCodec = if (highResAudio) com.android.sonokit.driver.CodecType.APTX_HD else com.android.sonokit.driver.CodecType.AAC)
        NoiseControlModule(currentAncMode = currentAncMode, ambientLevel = ambientLevel, onAncModeChange = onAncModeChange, onAmbientLevelChange = onAmbientLevelChange)
        SmartHardwareToggles(
            inEarDetection = smartPause,
            conversationAwareness = soundZones,
            headGestures = false,
            lowLatency = highResAudio,
            multiPoint = true,
            ledIndicator = true,
            onInEarDetectionToggle = onSmartPauseToggle,
            onConversationAwarenessToggle = onSoundZonesToggle,
            onHeadGesturesToggle = {},
            onLowLatencyToggle = onHighResAudioToggle,
            onMultiPointToggle = {},
            onLedIndicatorToggle = {}
        )
    }
}

@Composable
fun JBLHarmanDetailLayout(
    currentAncMode: AncMode,
    ambientLevel: Float,
    ambientAware: Boolean,
    talkThru: Boolean,
    gamingMode: Boolean,
    findMyRingerActive: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onAncModeChange: (AncMode) -> Unit,
    onAmbientLevelChange: (Float) -> Unit,
    onAmbientAwareToggle: (Boolean) -> Unit,
    onTalkThruToggle: (Boolean) -> Unit,
    onGamingModeToggle: (Boolean) -> Unit,
    onFindMyRingerToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.fillMaxWidth()) {
        HeaderTelemetryCard(batteryState = batteryState, activeCodec = com.android.sonokit.driver.CodecType.AAC)
        NoiseControlModule(currentAncMode = currentAncMode, ambientLevel = ambientLevel, onAncModeChange = onAncModeChange, onAmbientLevelChange = onAmbientLevelChange)
        SmartHardwareToggles(
            inEarDetection = true,
            conversationAwareness = talkThru,
            headGestures = ambientAware,
            lowLatency = gamingMode,
            multiPoint = true,
            ledIndicator = true,
            onInEarDetectionToggle = {},
            onConversationAwarenessToggle = onTalkThruToggle,
            onHeadGesturesToggle = onAmbientAwareToggle,
            onLowLatencyToggle = onGamingModeToggle,
            onMultiPointToggle = {},
            onLedIndicatorToggle = {}
        )
    }
}

@Composable
fun SoundcoreDetailLayout(
    currentAncMode: AncMode,
    ambientLevel: Float,
    hearId: Boolean,
    windNoiseReduction: Boolean,
    gamingMode: Boolean,
    inEarDetection: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onAncModeChange: (AncMode) -> Unit,
    onAmbientLevelChange: (Float) -> Unit,
    onHearIdToggle: (Boolean) -> Unit,
    onWindNoiseToggle: (Boolean) -> Unit,
    onGamingModeToggle: (Boolean) -> Unit,
    onInEarDetectionToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.fillMaxWidth()) {
        HeaderTelemetryCard(batteryState = batteryState, activeCodec = com.android.sonokit.driver.CodecType.LDAC)
        NoiseControlModule(currentAncMode = currentAncMode, ambientLevel = ambientLevel, onAncModeChange = onAncModeChange, onAmbientLevelChange = onAmbientLevelChange)
        SmartHardwareToggles(
            inEarDetection = inEarDetection,
            conversationAwareness = windNoiseReduction,
            headGestures = hearId,
            lowLatency = gamingMode,
            multiPoint = true,
            ledIndicator = true,
            onInEarDetectionToggle = onInEarDetectionToggle,
            onConversationAwarenessToggle = onWindNoiseToggle,
            onHeadGesturesToggle = onHearIdToggle,
            onLowLatencyToggle = onGamingModeToggle,
            onMultiPointToggle = {},
            onLedIndicatorToggle = {}
        )
    }
}

@Composable
fun NothingCMFDetailLayout(
    currentAncMode: AncMode,
    ambientLevel: Float,
    lowLagMode: Boolean,
    bassEnhanceLevel: Float,
    dualConnection: Boolean,
    inEarDetection: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onAncModeChange: (AncMode) -> Unit,
    onAmbientLevelChange: (Float) -> Unit,
    onLowLagModeToggle: (Boolean) -> Unit,
    onDualConnectionToggle: (Boolean) -> Unit,
    onInEarDetectionToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.fillMaxWidth()) {
        HeaderTelemetryCard(batteryState = batteryState, activeCodec = com.android.sonokit.driver.CodecType.LDAC)
        NoiseControlModule(currentAncMode = currentAncMode, ambientLevel = ambientLevel, onAncModeChange = onAncModeChange, onAmbientLevelChange = onAmbientLevelChange)
        SmartHardwareToggles(
            inEarDetection = inEarDetection,
            conversationAwareness = true,
            headGestures = false,
            lowLatency = lowLagMode,
            multiPoint = dualConnection,
            ledIndicator = true,
            onInEarDetectionToggle = onInEarDetectionToggle,
            onConversationAwarenessToggle = {},
            onHeadGesturesToggle = {},
            onLowLatencyToggle = onLowLagModeToggle,
            onMultiPointToggle = onDualConnectionToggle,
            onLedIndicatorToggle = {}
        )
    }
}

@Composable
fun OnePlusOppoDetailLayout(
    currentAncMode: AncMode,
    ambientLevel: Float,
    goldenSound: Boolean,
    gameMode: Boolean,
    lhdcHighRes: Boolean,
    dualConnection: Boolean,
    inEarDetection: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onAncModeChange: (AncMode) -> Unit,
    onAmbientLevelChange: (Float) -> Unit,
    onGoldenSoundToggle: (Boolean) -> Unit,
    onGameModeToggle: (Boolean) -> Unit,
    onLhdcHighResToggle: (Boolean) -> Unit,
    onDualConnectionToggle: (Boolean) -> Unit,
    onInEarDetectionToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.fillMaxWidth()) {
        HeaderTelemetryCard(batteryState = batteryState, activeCodec = if (lhdcHighRes) com.android.sonokit.driver.CodecType.LDAC else com.android.sonokit.driver.CodecType.AAC)
        NoiseControlModule(currentAncMode = currentAncMode, ambientLevel = ambientLevel, onAncModeChange = onAncModeChange, onAmbientLevelChange = onAmbientLevelChange)
        SmartHardwareToggles(
            inEarDetection = inEarDetection,
            conversationAwareness = goldenSound,
            headGestures = false,
            lowLatency = gameMode,
            multiPoint = dualConnection,
            ledIndicator = true,
            onInEarDetectionToggle = onInEarDetectionToggle,
            onConversationAwarenessToggle = onGoldenSoundToggle,
            onHeadGesturesToggle = {},
            onLowLatencyToggle = onGameModeToggle,
            onMultiPointToggle = onDualConnectionToggle,
            onLedIndicatorToggle = {}
        )
    }
}

@Composable
fun RealmeDetailLayout(
    currentAncMode: AncMode,
    ambientLevel: Float,
    gameMode: Boolean,
    dynamicBassBoost: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onAncModeChange: (AncMode) -> Unit,
    onAmbientLevelChange: (Float) -> Unit,
    onGameModeToggle: (Boolean) -> Unit,
    onDynamicBassBoostToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.fillMaxWidth()) {
        HeaderTelemetryCard(batteryState = batteryState, activeCodec = com.android.sonokit.driver.CodecType.LDAC)
        NoiseControlModule(currentAncMode = currentAncMode, ambientLevel = ambientLevel, onAncModeChange = onAncModeChange, onAmbientLevelChange = onAmbientLevelChange)
        SmartHardwareToggles(
            inEarDetection = true,
            conversationAwareness = dynamicBassBoost,
            headGestures = false,
            lowLatency = gameMode,
            multiPoint = true,
            ledIndicator = true,
            onInEarDetectionToggle = {},
            onConversationAwarenessToggle = onDynamicBassBoostToggle,
            onHeadGesturesToggle = {},
            onLowLatencyToggle = onGameModeToggle,
            onMultiPointToggle = {},
            onLedIndicatorToggle = {}
        )
    }
}

@Composable
fun AudioTechnicaMarshallSkullcandyDetailLayout(
    currentAncMode: AncMode,
    ambientLevel: Float,
    crusherHapticBass: Float,
    lowLatency: Boolean,
    batteryState: com.android.sonokit.driver.BatteryState,
    onAncModeChange: (AncMode) -> Unit,
    onAmbientLevelChange: (Float) -> Unit,
    onCrusherHapticBassChange: (Float) -> Unit,
    onLowLatencyToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.fillMaxWidth()) {
        HeaderTelemetryCard(batteryState = batteryState, activeCodec = com.android.sonokit.driver.CodecType.LDAC)
        NoiseControlModule(currentAncMode = currentAncMode, ambientLevel = ambientLevel, onAncModeChange = onAncModeChange, onAmbientLevelChange = onAmbientLevelChange)
        
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Crusher Haptic Bass Intensity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Slider(value = crusherHapticBass, onValueChange = onCrusherHapticBassChange, valueRange = 0f..100f)
            }
        }

        SmartHardwareToggles(
            inEarDetection = true,
            conversationAwareness = true,
            headGestures = false,
            lowLatency = lowLatency,
            multiPoint = true,
            ledIndicator = true,
            onInEarDetectionToggle = {},
            onConversationAwarenessToggle = {},
            onHeadGesturesToggle = {},
            onLowLatencyToggle = onLowLatencyToggle,
            onMultiPointToggle = {},
            onLedIndicatorToggle = {}
        )
    }
}

/**
 * LG Soundbar Control Layout — Tier-aware UI for all 23 catalog models.
 * Dynamically shows/hides controls based on model capabilities.
 */
@Composable
fun LgSoundbarControlLayout(
    capabilities: LgSoundbarCapabilities,
    volume: Int,
    muted: Boolean,
    currentInput: String,
    currentEqPreset: String,
    nightMode: Boolean,
    wooferLevel: Int,
    avSync: Int,
    rearLevel: Int,
    topLevel: Int,
    centerLevel: Int,
    avc: Boolean,
    drc: Boolean,
    neuralX: Boolean,
    autoPower: Boolean,
    autoDisplay: Boolean,
    btStandby: Boolean,
    btRestrict: Boolean,
    sleepTimer: Int,
    deviceName: String,
    powerOn: Boolean,
    aiCalibrationRunning: Boolean,
    firmwareVersion: String,
    modelName: String,
    onVolumeChange: (Int) -> Unit,
    onMuteToggle: (Boolean) -> Unit,
    onInputChange: (String) -> Unit,
    onEqPresetChange: (String) -> Unit,
    onNightModeToggle: (Boolean) -> Unit,
    onWooferLevelChange: (Int) -> Unit,
    onAVSyncChange: (Int) -> Unit,
    onRearLevelChange: (Int) -> Unit,
    onTopLevelChange: (Int) -> Unit,
    onCenterLevelChange: (Int) -> Unit,
    onAVCToggle: (Boolean) -> Unit,
    onDRCToggle: (Boolean) -> Unit,
    onNeuralXToggle: (Boolean) -> Unit,
    onAutoPowerToggle: (Boolean) -> Unit,
    onAutoDisplayToggle: (Boolean) -> Unit,
    onBTStandbyToggle: (Boolean) -> Unit,
    onBTRestrictToggle: (Boolean) -> Unit,
    onSleepTimerChange: (Int) -> Unit,
    onDeviceNameChange: (String) -> Unit,
    onPowerToggle: (Boolean) -> Unit,
    onAICalibrationTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tier = capabilities.tier
    val channelCount = capabilities.channelCount
    val inputNames = listOf(
        "Wi-Fi", "Bluetooth", "Portable", "Aux", "Optical", "CP", "HDMI", "ARC",
        "Spotify", "Optical2", "HDMI2", "HDMI3", "LG TV", "Mic", "Chromecast",
        "Optical/HDMI ARC", "LG Optical", "FM", "USB", "USB2", "E-ARC"
    )
    val eqPresets = listOf(
        "Standard", "Bass", "Flat", "Boost", "Treble and Bass", "User", "Music",
        "Cinema", "Night", "News", "Voice", "AI Sound Pro", "Adaptive Sound Control",
        "Movie", "Bass Blast", "Dolby Atmos", "DTS Virtual X", "Bass Boost Plus",
        "DTS X", "Clear Voice", "Sports", "Game"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Header Card - Model Info & Power
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = modelName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${channelCount}ch • FW: $firmwareVersion",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = powerOn,
                        onCheckedChange = onPowerToggle
                    )
                }
            }
        }

        // Volume & Mute Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Master Volume", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("$volume", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = muted, onCheckedChange = onMuteToggle)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = volume.toFloat(),
                    onValueChange = { onVolumeChange(it.toInt()) },
                    valueRange = 0f..100f
                )
            }
        }

        // Input Selection Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.Speaker, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Input Source", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.height(200.dp)
                ) {
                    items(inputNames) { input ->
                        val isSelected = currentInput == input
                        Surface(
                            onClick = { onInputChange(input) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = input,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // EQ Preset / Sound Mode Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sound Mode / EQ Preset", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.height(240.dp)
                ) {
                    items(eqPresets) { preset ->
                        val isSelected = currentEqPreset == preset
                        Surface(
                            onClick = { onEqPresetChange(preset) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Night Mode Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Night Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Reduces dynamic range for late-night listening", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = nightMode, onCheckedChange = onNightModeToggle)
                }
            }
        }

        // Subwoofer Level Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Subwoofer Level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${wooferLevel} dB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = wooferLevel.toFloat(),
                    onValueChange = { onWooferLevelChange(it.toInt()) },
                    valueRange = -15f..6f,
                    steps = 21
                )
            }
        }

        // AV Sync Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.AvTimer, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("AV Sync (Audio Delay)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${avSync} ms", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = avSync.toFloat(),
                    onValueChange = { onAVSyncChange(it.toInt()) },
                    valueRange = 0f..300f,
                    steps = 30
                )
            }
        }

        // Rear Level Card (if wireless rears supported)
        if (capabilities.supportsRearLevel) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.SurroundSound, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Rear Speaker Level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${rearLevel} dB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Slider(
                        value = rearLevel.toFloat(),
                        onValueChange = { onRearLevelChange(it.toInt()) },
                        valueRange = -6f..6f,
                        steps = 12
                    )
                }
            }
        }

        // Top Level Card (if up-firing supported)
        if (capabilities.supportsTopLevel) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.SurroundSound, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Up-Firing / Top Channel Level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${topLevel} dB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Slider(
                        value = topLevel.toFloat(),
                        onValueChange = { onTopLevelChange(it.toInt()) },
                        valueRange = -6f..6f,
                        steps = 12
                    )
                }
            }
        }

        // Center Level Card (if center channel supported)
        if (capabilities.supportsCenterLevel) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.Speaker, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Center Channel Level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${centerLevel} dB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Slider(
                        value = centerLevel.toFloat(),
                        onValueChange = { onCenterLevelChange(it.toInt()) },
                        valueRange = -6f..6f,
                        steps = 12
                    )
                }
            }
        }

        // Advanced Processing Toggles Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Advanced Audio Processing", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))

                ToggleRow(
                    title = "AVC (Auto Volume Control)",
                    subtitle = "Normalizes volume across content",
                    checked = avc,
                    onCheckedChange = onAVCToggle
                )

                ToggleRow(
                    title = "DRC (Dynamic Range Control)",
                    subtitle = "Compresses dynamic range",
                    checked = drc,
                    onCheckedChange = onDRCToggle
                )

                ToggleRow(
                    title = "Neural:X Up-mixer",
                    subtitle = "Up-mixes stereo to surround",
                    checked = neuralX,
                    onCheckedChange = onNeuralXToggle
                )
            }
        }

        // Power & Convenience Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Power & Convenience", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))

                ToggleRow(
                    title = "Auto Power On",
                    subtitle = "Turns on with TV signal",
                    checked = autoPower,
                    onCheckedChange = onAutoPowerToggle
                )

                ToggleRow(
                    title = "Auto Display Off",
                    subtitle = "Dims front display after timeout",
                    checked = autoDisplay,
                    onCheckedChange = onAutoDisplayToggle
                )

                ToggleRow(
                    title = "Bluetooth Standby",
                    subtitle = "Wake via Bluetooth",
                    checked = btStandby,
                    onCheckedChange = onBTStandbyToggle
                )

                ToggleRow(
                    title = "Bluetooth Restrict",
                    subtitle = "Limit Bluetooth connections",
                    checked = btRestrict,
                    onCheckedChange = onBTRestrictToggle
                )
            }
        }

        // Sleep Timer Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.AvTimer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Sleep Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(if (sleepTimer > 0) "${sleepTimer} min" else "Off", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = sleepTimer.toFloat(),
                    onValueChange = { onSleepTimerChange(it.toInt()) },
                    valueRange = 0f..480f,
                    steps = 16
                )
            }
        }

        // Device Name Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Device Name", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = deviceName,
                    onValueChange = onDeviceNameChange,
                    label = { Text("Soundbar Name") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // AI Room Calibration Card (if supported)
        if (capabilities.supportsAIRoomCalibration) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("AI Room Calibration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Level: ${capabilities.aiCalibrationLevel.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onAICalibrationTrigger,
                        enabled = !aiCalibrationRunning,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (aiCalibrationRunning) "Calibrating..." else "Start AI Room Calibration")
                    }
                    if (aiCalibrationRunning) {
                        Spacer(modifier = Modifier.height(8.dp))
                        androidx.compose.material3.LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

