package com.android.sonokit.ui.dashboard

import com.android.sonokit.network.ConnectionState
import android.companion.CompanionDeviceManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.sonokit.scanner.AudioDeviceMetadata

data class BrandCatalogItem(
    val id: String,
    val name: String,
    val models: String,
    val brandCategory: String
)

val BRAND_CATALOG = listOf(
    BrandCatalogItem(
        id = "apple",
        name = "Apple",
        models = "AirPods 5 | AirPods 4 (ANC) | AirPods 4 (Base) | AirPods 3 | AirPods 2 | AirPods 1st Gen | AirPods Pro 3 | AirPods Pro 2 | AirPods Pro 1st Gen | AirPods Max 2 | AirPods Max 1st Gen",
        brandCategory = "AAC / AAP / H1 / H2"
    ),
    BrandCatalogItem(
        id = "sony",
        name = "Sony",
        models = "FLAGSHIP: WH-1000XM6, WH-1000XM5, WH-1000XM4, WH-1000XM3, WH-1000XM2, MDR-1000X, WF-1000XM6, WF-1000XM5, WF-1000XM4, WF-1000XM3, WF-1000X, LinkBuds S | MID: WH-CH720N, WH-XB910N, WF-C700N, WF-SP800N | BUDGET: WH-CH520, WH-CH510, WH-XB900N, WF-SP700N, LinkBuds, LinkBuds Open | SPEAKERS: SRS-XB13, ULT Field 7, ULT Field 1",
        brandCategory = "LDAC / RFCOMM"
    ),
    BrandCatalogItem(
        id = "bose",
        name = "Bose",
        models = "QuietComfort Ultra, NC700",
        brandCategory = "AAC / Multi-Point"
    ),
    BrandCatalogItem(
        id = "jbl",
        name = "JBL",
        models = "Live 660NC, Tune 760NC",
        brandCategory = "Ambient Aware"
    ),
    BrandCatalogItem(
        id = "sennheiser",
        name = "Sennheiser",
        models = "Momentum 4, Accentum",
        brandCategory = "aptX Adaptive"
    ),
    BrandCatalogItem(
        id = "samsung",
        name = "Samsung",
        models = "Galaxy Buds2 Pro, Buds3",
        brandCategory = "SSC / Seamless"
    ),
    BrandCatalogItem(
        id = "soundcore",
        name = "Soundcore",
        models = "Liberty 4, Space Q45",
        brandCategory = "LDAC Hi-Res"
    ),
    BrandCatalogItem(
        id = "beats",
        name = "Beats",
        models = "Studio Pro, Fit Pro",
        brandCategory = "Apple H1 / AAC"
    ),
    BrandCatalogItem(
        id = "lg",
        name = "LG",
        models = "S95TR, S90TY, S77S, S75S, S65S, S60TR, S40T, S40Q",
        brandCategory = "TCP 9741 / AES-256 / LAN"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectDeviceBottomSheet(
    sheetState: SheetState,
    isScanning: Boolean,
    devices: List<AudioDeviceMetadata>,
    onDismissRequest: () -> Unit,
    onStartScan: () -> Unit,
    onConnectDevice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf<String?>(null) }
    var showLgIpDialog by remember { mutableStateOf(false) }
    var lgIpAddress by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Connect an Audio Device",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar for Brand Catalog
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search and Sync Your Device)") },
                leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = null) },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Top Section: Searchable Brand Catalog Grid
            Text(
                text = "Supported Brand Catalog",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            val filteredCatalog = BRAND_CATALOG.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.models.contains(searchQuery, ignoreCase = true)
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                items(filteredCatalog) { brand ->
                    val isSelected = selectedBrand == brand.name
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (brand.name == "LG") {
                                    showLgIpDialog = true
                                    lgIpAddress = ""
                                } else {
                                    selectedBrand = brand.name
                                    onStartScan()
                                }
                            }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = brand.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = brand.models,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (brand.name == "LG") {
                                Text(
                                    text = "Tap to enter IP address",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom Section: Live RSSI Bluetooth Scanner & Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Live Bluetooth Scanner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isScanning) "Scanning active Bluetooth signals..." else "Scan ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("BT Settings", style = MaterialTheme.typography.labelSmall)
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(onClick = onStartScan) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Scan")
                    }
                }
            }

            if (isScanning) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val sortedDevices = devices.sortedByDescending { it.rssi ?: -100 }

            if (sortedDevices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No active Bluetooth audio devices found.\nTap BT Settings above to pair new headphones.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    items(sortedDevices, key = { it.address }) { dev ->
                        RssiDeviceItemCard(
                            device = dev,
                            onConnect = { onConnectDevice(dev.address) }
                        )
                    }
                }
            }
        }
    }

    // LG Soundbar IP Input Dialog
    if (showLgIpDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showLgIpDialog = false },
            title = { Text("Connect LG Soundbar (LAN)") },
            text = {
                Column(modifier = Modifier.padding(16.dp).width(300.dp)) {
                    Text(
                        text = "Enter the IP address of your LG soundbar.\nFind it in LG ThinQ app or router settings.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = lgIpAddress,
                        onValueChange = { lgIpAddress = it },
                        label = { Text("IP Address (e.g., 192.168.1.100)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (lgIpAddress.isNotBlank()) {
                            showLgIpDialog = false
                            onConnectDevice("LG_SOUNDBAR_$lgIpAddress")
                        }
                    },
                    enabled = lgIpAddress.isNotBlank()
                ) {
                    Text("Connect")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showLgIpDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
