package com.android.sonokit.ui.catalog

import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.sonokit.driver.AppleAirPodsDriver
import com.android.sonokit.driver.AppleModelSpec
import com.android.sonokit.driver.DeviceModel
import com.android.sonokit.driver.ProductCategory
import com.android.sonokit.scanner.AudioDeviceMetadata

/**
 * Page 2: Brand Devices & Category Filter Page.
 * Dedicated screen for the selected brand displaying header, search bar, category filter tabs,
 * device list, and real-time hardware connection check with Alert Dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandDevicesScreen(
    brand: BrandItem,
    onBackClick: () -> Unit,
    onConnectedDeviceSelected: (AudioDeviceMetadata) -> Unit = {},
    discoveredDevices: List<AudioDeviceMetadata> = emptyList(),
    activeAppleModelSpec: AppleModelSpec? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf(ProductCategory.ALL) }
    var unassignedAlert by remember { mutableStateOf<Pair<BrandItem, DeviceModel?>?>(null) }

    BackHandler {
        onBackClick()
    }

    val filteredModels = remember(searchQuery, activeCategory, brand) {
        brand.modelsForCategory(activeCategory, searchQuery)
    }

    val matchedBrandDevice = remember(discoveredDevices, brand) {
        findMatchingConnectedDevice(brand, discoveredDevices, context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandLogoContainer(
                            brand = brand,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${brand.name} Devices",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Select model for live hardware check",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Return to Brand Selection"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Search Bar for selected brand models
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${brand.name} models (e.g. XM5, AirPods)...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search icon"
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            // Category Filter Chips / Tabs (All, Earbuds (TWS), Headphones, Speakers)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                items(ProductCategory.entries.toTypedArray()) { category ->
                    val isSelected = activeCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = { activeCategory = category },
                        label = {
                            Text(
                                text = category.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            if (category == ProductCategory.ALL) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                FormFactorIcon(
                                    category = category,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            // Live Connected Brand Hardware Banner
            matchedBrandDevice?.let { connected ->
                val resolvedSpec = if (brand.id == "apple") {
                    activeAppleModelSpec?.takeIf { it.modelId != 0 }
                        ?: AppleAirPodsDriver.inferModelFromDeviceName(connected.name)
                } else null
                Card(
                    onClick = { onConnectedDeviceSelected(connected) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BluetoothConnected,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Connected • ${connected.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                val detailText = buildString {
                                    if (resolvedSpec != null) {
                                        append("${resolvedSpec.chipset} • ${resolvedSpec.name}")
                                    } else {
                                        append(connected.activeCodec.name)
                                    }
                                    append(" • ${connected.batteryState.displayString}")
                                }
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onConnectedDeviceSelected(connected) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(
                                text = "Open Controls",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Models List under Selected Brand
            if (filteredModels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FormFactorIcon(
                            formFactor = com.android.sonokit.driver.FormFactor.EARBUDS,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No ${brand.name} models found matching '${searchQuery.ifEmpty { activeCategory.displayName }}'",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredModels, key = { it.name }) { model ->
                        val resolvedModelName = if (brand.id == "apple") {
                            activeAppleModelSpec?.takeIf { it.modelId != 0 }?.name
                        } else null
                        val matchedForModel = remember(discoveredDevices, model.name, resolvedModelName) {
                            findMatchingConnectedDeviceForModel(
                                brand = brand,
                                model = model,
                                devices = discoveredDevices,
                                context = context,
                                resolvedModelName = resolvedModelName
                            )
                        }
                        val specSubtitle = remember(brand.id, model.name) {
                            if (brand.id == "apple") {
                                val spec = AppleAirPodsDriver.inferModelFromDeviceName(model.name)
                                buildList {
                                    add("${spec.chipset} Chip")
                                    if (spec.supportsAnc) add("ANC")
                                    if (spec.supportsAdaptive) add("Adaptive")
                                    if (spec.supportsConversationAwareness) add("Conv. Awareness")
                                    if (spec.supportsSpatialAudio) add("Spatial")
                                }.joinToString(" • ")
                            } else null
                        }
                        ModelListItem(
                            model = model,
                            isConnected = matchedForModel != null,
                            subtitle = specSubtitle,
                            onClick = {
                                if (matchedForModel != null) {
                                    onConnectedDeviceSelected(matchedForModel)
                                } else {
                                    unassignedAlert = Pair(brand, model)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Real-Time Alert Dialog when disconnected
    unassignedAlert?.let { (alertBrand, alertModel) ->
        val targetName = alertModel?.name ?: alertBrand.name
        AlertDialog(
            onDismissRequest = { unassignedAlert = null },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "No Connected Device",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "No connected $targetName audio device found. Please connect your $targetName Bluetooth headset or speaker in Android Bluetooth settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Log.w("BrandDevicesScreen", "Error opening Bluetooth settings: ${e.message}")
                        }
                        unassignedAlert = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bluetooth Settings",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { unassignedAlert = null },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Dismiss")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp)
        )
    }
}
