package com.android.sonokit.ui.detail

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.sonokit.driver.AncMode
import com.android.sonokit.scanner.AudioDeviceMetadata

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
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Battery Matrix / Single Battery Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "$hardwareModelName Battery Matrix",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (singleBattery != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        BatteryItem(title = "Single Battery", percent = singleBattery, icon = Icons.Rounded.BatteryFull)
                    }
                } else {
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
        }

        // Noise Control Selector Card
        if (showNoiseControl) {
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

        // Voice Isolation Switch Card
        if (showVoiceIsolation) {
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
                                Text("Voice Isolation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("ML ambient noise suppression for calls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = voiceIsolationEnabled, onCheckedChange = onVoiceIsolationToggle)
                    }
                }
            }
        }

        // Loud Sound Reduction Switch Card
        if (showLoudSoundReduction) {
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
                            Icon(imageVector = Icons.Rounded.Hearing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Loud Sound Reduction", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Attenuates high-decibel environmental bursts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = loudSoundReductionEnabled, onCheckedChange = onLoudSoundReductionToggle)
                    }
                }
            }
        }

        // Digital Crown Rotation Picker Card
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
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Volume Increase Direction:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Clockwise Up", "Counter-Clockwise Up").forEach { direction ->
                            val isSelected = digitalCrownRotation == direction
                            FilterChip(
                                selected = isSelected,
                                onClick = { onDigitalCrownRotationChange(direction) },
                                label = { Text(direction, style = MaterialTheme.typography.labelSmall) },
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

        // Ambient Slider Card (AirPods Pro 3)
        if (showAmbientSlider) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Rounded.Hearing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ambient Transparency Level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = ambientSliderLevel,
                        onValueChange = onAmbientSliderChange,
                        valueRange = 0.0f..1.0f
                    )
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
                            Text("Personalized Spatial Audio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("3D Spatial soundstage", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = isSpatialAudioEnabled, onCheckedChange = onSpatialAudioToggle)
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
                            Text("Dynamic Head Tracking", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Orientation IMU motion sensor", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = isHeadTrackingEnabled, onCheckedChange = onHeadTrackingToggle)
                }
            }
        }

        // Head Gestures (Nod/Shake) Card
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
                            Text("Head Gestures (Nod / Shake)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Nod to accept calls, shake to decline", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = headGesturesEnabled, onCheckedChange = onHeadGesturesToggle)
                }
            }
        }

        // Stem Squeeze & Volume Swipe Controls Card
        if (showVolumeSwipe) {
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
                            Icon(imageVector = Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Stem Volume Swipe Control", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Swipe up/down on stem for volume", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = volumeSwipeEnabled, onCheckedChange = onVolumeSwipeToggle)
                    }
                }
            }
        }

        // Stem Squeeze Gesture Controls Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Stem Squeeze Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Press & Hold Action Assignment:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ANC Toggle", "Siri", "Off").forEach { action ->
                        val isSelected = stemSqueezeAction == action
                        FilterChip(
                            selected = isSelected,
                            onClick = { onStemSqueezeActionChange(action) },
                            label = { Text(action, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Smart Features Switches Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (showConversationAwareness) {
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
                }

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
            }
        }
    }
}

@Composable
fun SonyMdrDetailLayout(
    ldacHighRes: Boolean,
    ancLevel: Float,
    speakToChat: Boolean,
    speakToChatSensitivity: String,
    adaptiveSoundControl: Boolean,
    currentAncMode: AncMode,
    onLdacToggle: (Boolean) -> Unit,
    onAncLevelChange: (Float) -> Unit,
    onSpeakToChatToggle: (Boolean) -> Unit,
    onSpeakToChatSensitivityChange: (String) -> Unit,
    onAdaptiveSoundToggle: (Boolean) -> Unit,
    onAncModeChange: (AncMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // LDAC High-Res Card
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

        // Noise Cancelling & Ambient Level Slider Card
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
                        Text("Noise Cancelling & Ambient Sound Level", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Level: ${ancLevel.toInt()} / 20", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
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

        // Speak-to-Chat Card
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

        // Adaptive Sound Control Card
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
                    Switch(checked = adaptiveSoundControl, onCheckedChange = onAdaptiveSoundToggle)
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
                            text = "Route Status: ${if (device.connectionState == com.android.sonokit.driver.ConnectionState.CONNECTED) "Active Output" else "Disconnected"}",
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
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("$percent%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun <T> SingleChoiceSegmentedButtonRow(
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    labelProvider: @Composable (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                Surface(
                    onClick = { onOptionSelected(option) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        labelProvider(option)
                    }
                }
            }
        }
    }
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
            Text("Noise Control Module", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            SingleChoiceSegmentedButtonRow(
                options = listOf(AncMode.OFF, AncMode.TRANSPARENCY, AncMode.ADAPTIVE, AncMode.ANC),
                selectedOption = currentAncMode,
                onOptionSelected = onAncModeChange,
                labelProvider = { mode ->
                    Text(
                        text = when (mode) {
                            AncMode.OFF -> "Off"
                            AncMode.TRANSPARENCY -> "Transparency"
                            AncMode.ADAPTIVE -> "Adaptive"
                            AncMode.ANC -> "ANC"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("0–20 Ambient Slider Level", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("${ambientLevel.toInt()} / 20", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Smart Hardware Toggles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("In-Ear Detection", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Auto pause/resume on removal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = inEarDetection, onCheckedChange = onInEarDetectionToggle)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Conversation Awareness / Speak-to-Chat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Lowers volume when user speaks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = conversationAwareness, onCheckedChange = onConversationAwarenessToggle)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Head Gestures (Nod/Shake)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Nod to accept, shake to reject calls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = headGestures, onCheckedChange = onHeadGesturesToggle)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Low Latency / Gaming Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Low delay audio pipeline (~40ms)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = lowLatency, onCheckedChange = onLowLatencyToggle)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Multi-Point Connection", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Connect to 2 devices simultaneously", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = multiPoint, onCheckedChange = onMultiPointToggle)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("LED Indicator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Earbud/Case status LED light", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = ledIndicator, onCheckedChange = onLedIndicatorToggle)
            }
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
                Text("Audio Tuning & Universal OS DSP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FilterChip(
                    selected = isHardwareEq,
                    onClick = { onHardwareEqToggle(!isHardwareEq) },
                    label = { Text(if (isHardwareEq) "Hardware EQ" else "Universal OS DSP", fontWeight = FontWeight.Bold) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("L/R Balance Trim (-12 dB to +12 dB)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("${"%.1f".format(audioBalance)} dB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = audioBalance,
                onValueChange = onBalanceChange,
                valueRange = -12f..12f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Master Dynamic Limiter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Threshold: ${"%.1f".format(masterLimiterThreshold)} dB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = masterLimiterEnabled, onCheckedChange = onLimiterToggle)
            }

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

