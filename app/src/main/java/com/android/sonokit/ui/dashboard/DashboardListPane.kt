package com.android.sonokit.ui.dashboard

import com.android.sonokit.network.ConnectionState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.sonokit.data.db.EqPresetEntity
import com.android.sonokit.driver.DeviceType
import com.android.sonokit.scanner.AudioDeviceMetadata
import com.android.sonokit.ui.SonoKitUiState

@Composable
fun DashboardListPane(
    uiState: SonoKitUiState,
    onDeviceClick: (AudioDeviceMetadata) -> Unit,
    onToggleDeviceSelection: (String) -> Unit,
    onSelectAllDevices: () -> Unit,
    onClearDeviceSelection: () -> Unit,
    onConnectDevice: (String) -> Unit,
    onDisconnectDevice: (String) -> Unit,
    onBatchConnect: () -> Unit,
    onBatchDisconnect: () -> Unit,
    onBatchApplyPreset: (EqPresetEntity) -> Unit,
    onStartScan: (() -> Unit)? = null,
    onOpenRssiScanner: (() -> Unit)? = null,
    onOpenConnectSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPresetDropdownExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top Toolbar / Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Configured Devices",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Batch Operations Bar
            AnimatedVisibility(
                visible = uiState.selectedDeviceAddresses.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = uiState.selectedDeviceAddresses.size == uiState.configuredDevices.size && uiState.configuredDevices.isNotEmpty(),
                                onCheckedChange = { checked ->
                                    if (checked) onSelectAllDevices() else onClearDeviceSelection()
                                }
                            )
                            Text(
                                text = "${uiState.selectedDeviceAddresses.size} selected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Row {
                            Button(
                                onClick = onBatchConnect,
                                contentPadding = ButtonDefaults.ContentPadding,
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Connect", style = MaterialTheme.typography.labelSmall)
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            OutlinedButton(
                                onClick = onBatchDisconnect,
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Disconnect", style = MaterialTheme.typography.labelSmall)
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Box {
                                OutlinedButton(
                                    onClick = { isPresetDropdownExpanded = true },
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Equalizer,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Preset", style = MaterialTheme.typography.labelSmall)
                                }

                                DropdownMenu(
                                    expanded = isPresetDropdownExpanded,
                                    onDismissRequest = { isPresetDropdownExpanded = false }
                                ) {
                                    uiState.allPresets.forEach { preset ->
                                        DropdownMenuItem(
                                            text = { Text(preset.name) },
                                            onClick = {
                                                onBatchApplyPreset(preset)
                                                isPresetDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // List of Configured Devices / Empty State Card
            if (uiState.configuredDevices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No Configured Devices",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap + to select a brand, choose your connected device, adjust settings, and tap Save.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.configuredDevices, key = { it.address }) { device ->
                        val isSelected = uiState.selectedDeviceAddresses.contains(device.address)
                        val isCurrentDevice = uiState.selectedDeviceAddress == device.address

                        AudioDeviceItemCard(
                            device = device,
                            isSelected = isSelected,
                            isCurrentDevice = isCurrentDevice,
                            onCardClick = { onDeviceClick(device) },
                            onToggleSelection = { onToggleDeviceSelection(device.address) },
                            onConnect = { onConnectDevice(device.address) },
                            onDisconnect = { onDisconnectDevice(device.address) }
                        )
                    }
                }
            }
        }

        // Floating Action Button (+) at Bottom Right
        FloatingActionButton(
            onClick = onOpenConnectSheet,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Connect Audio Device",
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun AudioDeviceItemCard(
    device: AudioDeviceMetadata,
    isSelected: Boolean,
    isCurrentDevice: Boolean,
    onCardClick: () -> Unit,
    onToggleSelection: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    val cardBorderColor = if (isCurrentDevice) MaterialTheme.colorScheme.primary else Color.Transparent
    val cardContainerColor = if (isCurrentDevice) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardContainerColor),
        border = if (isCurrentDevice) androidx.compose.foundation.BorderStroke(2.dp, cardBorderColor) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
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
                    IconButton(
                        onClick = onToggleSelection,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Select Device",
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = when (device.deviceType) {
                            DeviceType.AIRPODS4 -> Icons.Rounded.Headset
                            DeviceType.SONY_MDR -> Icons.Rounded.Headphones
                            DeviceType.WIRED -> Icons.Rounded.Cable
                            else -> Icons.Rounded.BluetoothAudio
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = device.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (device.connectionState == ConnectionState.CONNECTED) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Disconnect", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Button(
                        onClick = onConnect,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Connect", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Metadata Chips Row: Battery, RSSI, Codec
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Battery Chip
                AssistChip(
                    onClick = { },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.BatteryFull,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = device.batteryState.displayString,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // RSSI Meter Chip
                device.rssi?.let { rssiVal ->
                    AssistChip(
                        onClick = { },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.SignalCellularAlt,
                                contentDescription = null,
                                tint = if (rssiVal >= -70) Color(0xFF4CAF50) else Color(0xFFFF9800),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "$rssiVal dBm",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }

                // Codec Chip
                AssistChip(
                    onClick = { },
                    label = {
                        Text(
                            text = device.activeCodec.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                    )
                )
            }
        }
    }
}
