package com.android.sonokit.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.sonokit.ui.animation.CircularRevealContainer
import com.android.sonokit.ui.catalog.BrandCatalogScreen
import com.android.sonokit.ui.dashboard.ConnectDeviceBottomSheet
import com.android.sonokit.ui.dashboard.DashboardListPane
import com.android.sonokit.ui.dashboard.RssiScannerBottomSheet
import com.android.sonokit.ui.detail.DeviceDetailPane
import com.android.sonokit.ui.dsp.SystemDspScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun SonoKitApp(
    viewModel: MainViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val rssiBottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val connectBottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                modifier = Modifier.width(320.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = "SonoKit Audio",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "DSP & Control Suite v1.0",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    NavigationDrawerItem(
                        icon = { Icon(imageVector = Icons.Rounded.Dashboard, contentDescription = null) },
                        label = { Text("Dashboard & Devices") },
                        selected = uiState.currentNavigationTab == 0,
                        onClick = {
                            viewModel.setCurrentNavigationTab(0)
                            coroutineScope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    NavigationDrawerItem(
                        icon = { Icon(imageVector = Icons.Rounded.Equalizer, contentDescription = null) },
                        label = { Text("System DSP & EQ") },
                        selected = uiState.currentNavigationTab == 1,
                        onClick = {
                            viewModel.setCurrentNavigationTab(1)
                            coroutineScope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    NavigationDrawerItem(
                        icon = { Icon(imageVector = Icons.Rounded.SignalCellularAlt, contentDescription = null) },
                        label = { Text("Live RSSI Scanner") },
                        selected = uiState.currentNavigationTab == 2,
                        onClick = {
                            viewModel.setCurrentNavigationTab(2)
                            viewModel.toggleRssiScannerBottomSheet(true)
                            coroutineScope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    NavigationDrawerItem(
                        icon = { Icon(imageVector = Icons.Rounded.Info, contentDescription = null) },
                        label = { Text("Driver Status & About") },
                        selected = uiState.currentNavigationTab == 3,
                        onClick = {
                            viewModel.setCurrentNavigationTab(3)
                            coroutineScope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        },
        modifier = modifier
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "SonoKit",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                coroutineScope.launch { drawerState.open() }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open Navigation Drawer"
                            )
                        }
                    },
                    actions = {},
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        ) { innerPadding ->
            if (uiState.currentNavigationTab == 1) {
                // System DSP Screen
                SystemDspScreen(
                    uiState = uiState,
                    onBandGainChange = { index, gain -> viewModel.setBandGain(index, gain) },
                    onApplyPreset = { preset -> viewModel.applyEqPreset(preset) },
                    onAudioBalanceChange = { balance -> viewModel.setAudioBalance(balance) },
                    onResetBalance = { viewModel.resetBalance() },
                    onMasterLimiterToggle = { enabled -> viewModel.setMasterLimiterEnabled(enabled) },
                    onMasterLimiterThresholdChange = { threshold -> viewModel.setMasterLimiterThreshold(threshold) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            } else {
                // Dashboard & Devices List-Detail Adaptive Scaffold
                val navigator = rememberListDetailPaneScaffoldNavigator<String>()

                ListDetailPaneScaffold(
                    directive = navigator.scaffoldDirective,
                    value = navigator.scaffoldValue,
                    listPane = {
                        DashboardListPane(
                            uiState = uiState,
                            onDeviceClick = { device ->
                                viewModel.selectDevice(device.address)
                                coroutineScope.launch {
                                    navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, device.address)
                                }
                            },
                            onToggleDeviceSelection = { address -> viewModel.toggleDeviceSelection(address) },
                            onSelectAllDevices = { viewModel.selectAllDevices() },
                            onClearDeviceSelection = { viewModel.clearDeviceSelection() },
                            onConnectDevice = { address -> viewModel.connectDevice(address) },
                            onDisconnectDevice = { address -> viewModel.disconnectDevice(address) },
                            onBatchConnect = { viewModel.batchConnectSelected() },
                            onBatchDisconnect = { viewModel.batchDisconnectSelected() },
                            onBatchApplyPreset = { preset -> viewModel.batchApplyPresetToSelected(preset) },
                            onOpenConnectSheet = { viewModel.openBrandCatalog() },
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    detailPane = {
                        val selectedAddress = navigator.currentDestination?.contentKey ?: uiState.selectedDeviceAddress
                        val targetDevice = uiState.discoveredDevices.find { it.address == selectedAddress }
                            ?: uiState.activeConnectedDevice

                        DeviceDetailPane(
                            device = targetDevice,
                            uiState = uiState,
                            onBackClick = if (navigator.canNavigateBack()) {
                                {
                                    coroutineScope.launch {
                                        navigator.navigateBack()
                                    }
                                }
                            } else null,
                            onAncModeChange = { anc -> viewModel.setAncMode(anc) },
                            onSpatialAudioToggle = { spatial -> viewModel.setSpatialAudioEnabled(spatial) },
                            onHeadTrackingToggle = { tracking -> viewModel.setAirPodsHeadTracking(tracking) },
                            onStemSqueezeActionChange = { action -> viewModel.setAirPodsStemSqueezeAction(action) },
                            onConversationAwarenessToggle = { conv -> viewModel.setAirPodsConversationAwareness(conv) },
                            onInEarDetectionToggle = { inEar -> viewModel.setAirPodsInEarDetection(inEar) },
                            onVoiceIsolationToggle = { iso -> viewModel.setAirPodsVoiceIsolation(iso) },
                            onLoudSoundReductionToggle = { red -> viewModel.setAirPodsLoudSoundReduction(red) },
                            onDigitalCrownRotationChange = { rot -> viewModel.setAirPodsDigitalCrownRotation(rot) },
                            onHeadGesturesToggle = { hg -> viewModel.setAirPodsHeadGestures(hg) },
                            onVolumeSwipeToggle = { vs -> viewModel.setAirPodsVolumeSwipe(vs) },
                            onAmbientSliderChange = { amb -> viewModel.setAirPodsAmbientSlider(amb) },
                            onSonyLdacToggle = { ldac -> viewModel.setSonyLdacHighRes(ldac) },
                            onSonyAncLevelChange = { level -> viewModel.setSonyAncLevel(level) },
                            onSonySpeakToChatToggle = { speak -> viewModel.setSonySpeakToChat(speak) },
                            onSonySpeakToChatSensitivityChange = { sens -> viewModel.setSonySpeakToChatSensitivity(sens) },
                            onSonyAdaptiveSoundToggle = { adapt -> viewModel.setSonyAdaptiveSoundControl(adapt) },
                            onBoseQuietModeToggle = { quiet -> viewModel.setBoseQuietMode(quiet) },
                            onBoseAncLevelChange = { level -> viewModel.setBoseAncLevel(level) },
                            onBoseMultiPointToggle = { multi -> viewModel.setBoseMultiPointEnabled(multi) },
                            onJblAmbientAwareToggle = { amb -> viewModel.setJblAmbientAware(amb) },
                            onJblTalkThruToggle = { talk -> viewModel.setJblTalkThru(talk) },
                            onJblGamingModeToggle = { gaming -> viewModel.setJblGamingMode(gaming) },
                            onJblFindMyRingerToggle = {
                                viewModel.setJblFindMyRingerActive(!uiState.jblFindMyRingerActive)
                            },
                            onGenericVolumeTrimChange = { trim -> viewModel.setGenericVolumeTrim(trim) },
                            onBoatBeastModeToggle = { beast -> viewModel.setBoatBeastMode(beast) },
                            onBoatEnxModeToggle = { enx -> viewModel.setBoatEnxMode(enx) },
                            onNoiseQuadMicEncToggle = { enc -> viewModel.setNoiseQuadMicEnc(enc) },
                            onNoiseGamingModeToggle = { gaming -> viewModel.setNoiseGamingMode(gaming) },
                            onBoultCombatModeToggle = { combat -> viewModel.setBoultCombatMode(combat) },
                            onBoultZenEncToggle = { zen -> viewModel.setBoultZenEnc(zen) },
                            onIndianBrandLowLatencyToggle = { lowLat -> viewModel.setIndianBrandLowLatency(lowLat) },
                            onIndianBrandEncToggle = { enc -> viewModel.setIndianBrandEnc(enc) },
                            onEarbudsGestureActionChange = { act -> viewModel.setEarbudsGestureAction(act) },
                            onEarbudsConversationAwarenessToggle = { conv -> viewModel.setEarbudsConversationAwareness(conv) },
                            onEarbudsInEarDetectionToggle = { inEar -> viewModel.setEarbudsInEarDetection(inEar) },
                            onEarbudsGameModeToggle = { game -> viewModel.setEarbudsGameMode(game) },
                            onHeadphonesAncLevelChange = { level -> viewModel.setHeadphonesAncLevel(level) },
                            onHeadbandWearingSensorToggle = { sensor -> viewModel.setHeadbandWearingSensor(sensor) },
                            onHighResLdacAptxToggle = { highRes -> viewModel.setHighResLdacAptx(highRes) },
                            onSpeakToChatToggle = { speak -> viewModel.setSpeakToChatEnabled(speak) },
                            onSpeakToChatSensitivityChange = { sens -> viewModel.setSpeakToChatSensitivity(sens) },
                            onSpeakerStereoPairToggle = { viewModel.toggleSpeakerStereoPair() },
                            onSpeakerBassBoostToggle = { bass -> viewModel.setSpeakerBassBoost(bass) },
                            onSpeakerLedModeChange = { mode -> viewModel.setSpeakerLedMode(mode) },
                            onSpeakerGainTrimChange = { gain -> viewModel.setSpeakerGainTrim(gain) },
                            onSpeakerMultiHostToggle = { multi -> viewModel.setSpeakerMultiHostEnabled(multi) },
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }

            if (uiState.isRssiBottomSheetOpen) {
                RssiScannerBottomSheet(
                    sheetState = rssiBottomSheetState,
                    isScanning = uiState.isScanning,
                    devices = uiState.discoveredDevices,
                    onDismissRequest = { viewModel.toggleRssiScannerBottomSheet(false) },
                    onStartScan = { viewModel.startScan() },
                    onStopScan = { viewModel.stopScan() },
                    onConnectDevice = { address ->
                        viewModel.connectDevice(address)
                        viewModel.toggleRssiScannerBottomSheet(false)
                    }
                )
            }

            if (uiState.isConnectDeviceSheetOpen) {
                ConnectDeviceBottomSheet(
                    sheetState = connectBottomSheetState,
                    isScanning = uiState.isScanning,
                    devices = uiState.discoveredDevices,
                    onDismissRequest = { viewModel.toggleConnectDeviceSheet(false) },
                    onStartScan = { viewModel.startScan() },
                    onConnectDevice = { address ->
                        viewModel.connectDevice(address)
                        viewModel.toggleConnectDeviceSheet(false)
                    }
                )
            }

            // Circular Reveal Expansion Overlay for Brand Catalog Screen
            CircularRevealContainer(
                visible = uiState.isBrandCatalogOpen,
                onDismissFinished = {
                    // Cleanup when reverse circular reveal animation finishes
                }
            ) {
                BrandCatalogScreen(
                    onCloseClick = { viewModel.closeBrandCatalog() },
                    discoveredDevices = uiState.discoveredDevices,
                    selectedBrandId = uiState.selectedBrandId,
                    onBrandSelect = { brand -> viewModel.selectBrand(brand?.id) },
                    onConnectedDeviceSelected = { device ->
                        viewModel.selectDevice(device.address)
                        if (device.connectionState != com.android.sonokit.driver.ConnectionState.CONNECTED) {
                            viewModel.connectDevice(device.address)
                        }
                        viewModel.closeBrandCatalog()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
