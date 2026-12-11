package com.android.sonokit.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.BluetoothDeviceFilter
import android.companion.CompanionDeviceManager
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            viewModel.onBluetoothPermissionsGranted()
        }
    }

    var pendingPresenceMac by remember { mutableStateOf<String?>(null) }
    val cdmAssociationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) {
        val mac = pendingPresenceMac
        pendingPresenceMac = null
        if (mac != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val cdm = context.getSystemService(CompanionDeviceManager::class.java)
                @Suppress("DEPRECATION")
                cdm?.startObservingDevicePresence(mac)
            } catch (_: Throwable) {
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val required = arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
            val missing = required.any {
                ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
            }
            if (missing) {
                btPermissionLauncher.launch(required)
            } else {
                viewModel.onBluetoothPermissionsGranted()
            }
        } else {
            viewModel.onBluetoothPermissionsGranted()
        }
    }

    val rssiBottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val connectBottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Enable built-in scrim tap and full-screen swipe-to-close once open;
        // when closed, opening is restricted to the menu button or left-edge swipe below.
        gesturesEnabled = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open,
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
                            color = Color.White,
                            shadowElevation = 1.dp,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                SonoKitBrandMark(size = 46.dp)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SonoKitBrandMark(size = 34.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SonoKit",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
            val navigator = rememberListDetailPaneScaffoldNavigator<String>()

            BackHandler(
                enabled = !uiState.isBrandCatalogOpen &&
                    !uiState.isRssiBottomSheetOpen &&
                    !uiState.isConnectDeviceSheetOpen &&
                    (drawerState.isOpen ||
                        uiState.currentNavigationTab != 0 ||
                        navigator.canNavigateBack() ||
                        uiState.selectedDeviceAddresses.isNotEmpty())
            ) {
                when {
                    drawerState.isOpen -> {
                        coroutineScope.launch { drawerState.close() }
                    }
                    uiState.currentNavigationTab != 0 -> {
                        viewModel.setCurrentNavigationTab(0)
                    }
                    navigator.canNavigateBack() -> {
                        coroutineScope.launch { navigator.navigateBack() }
                    }
                    uiState.selectedDeviceAddresses.isNotEmpty() -> {
                        viewModel.clearDeviceSelection()
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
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
                    onDspEnabledToggle = { enabled -> viewModel.setDspEnabled(enabled) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            } else {
                // Dashboard & Devices List-Detail Adaptive Scaffold
                // Handle navigation trigger from connectDevice
                LaunchedEffect(uiState.navigateToDetail) {
                    uiState.navigateToDetail?.let { address ->
                        coroutineScope.launch {
                            navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, address)
                            viewModel.clearNavigateToDetail()
                        }
                    }
                }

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
                        val targetDevice = uiState.configuredDevices.find { it.address == selectedAddress }
                            ?: uiState.discoveredDevices.find { it.address == selectedAddress }
                            ?: uiState.activeConnectedDevice

                        DeviceDetailPane(
                            device = targetDevice,
                            uiState = uiState,
                            isDeviceConfigured = uiState.isDeviceConfigured(targetDevice?.address),
                            onSaveDevice = { dev ->
                                viewModel.saveConfiguredDevice(dev)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                                    BluetoothAdapter.checkBluetoothAddress(dev.address)
                                ) {
                                    try {
                                        val cdm = context.getSystemService(CompanionDeviceManager::class.java)
                                        if (cdm != null) {
                                            if (dev.isCompanionAssociated) {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                    try {
                                                        @Suppress("DEPRECATION")
                                                        cdm.startObservingDevicePresence(dev.address)
                                                    } catch (_: Throwable) {
                                                    }
                                                }
                                            } else {
                                                val filter = BluetoothDeviceFilter.Builder()
                                                    .setAddress(dev.address)
                                                    .build()
                                                val request = AssociationRequest.Builder()
                                                    .addDeviceFilter(filter)
                                                    .setSingleDevice(true)
                                                    .build()
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    cdm.associate(
                                                        request,
                                                        ContextCompat.getMainExecutor(context),
                                                        object : CompanionDeviceManager.Callback() {
                                                            override fun onAssociationPending(intentSender: IntentSender) {
                                                                pendingPresenceMac = dev.address
                                                                cdmAssociationLauncher.launch(
                                                                    IntentSenderRequest.Builder(intentSender).build()
                                                                )
                                                            }

                                                            override fun onAssociationCreated(associationInfo: AssociationInfo) {
                                                                try {
                                                                    @Suppress("DEPRECATION")
                                                                    cdm.startObservingDevicePresence(dev.address)
                                                                } catch (_: Throwable) {
                                                                }
                                                            }

                                                            override fun onFailure(error: CharSequence?) {}
                                                        }
                                                    )
                                                } else {
                                                    @Suppress("DEPRECATION")
                                                    cdm.associate(
                                                        request,
                                                        object : CompanionDeviceManager.Callback() {
                                                            @Deprecated("Deprecated in Java")
                                                            override fun onDeviceFound(chooserLauncher: IntentSender) {
                                                                pendingPresenceMac = dev.address
                                                                cdmAssociationLauncher.launch(
                                                                    IntentSenderRequest.Builder(chooserLauncher).build()
                                                                )
                                                            }

                                                            override fun onFailure(error: CharSequence?) {}
                                                        },
                                                        null
                                                    )
                                                }
                                            }
                                        }
                                    } catch (_: Throwable) {
                                    }
                                }
                                if (navigator.canNavigateBack()) {
                                    coroutineScope.launch {
                                        navigator.navigateBack()
                                    }
                                }
                            },
                            onForgetDevice = { dev ->
                                viewModel.forgetConfiguredDevice(dev.address)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    BluetoothAdapter.checkBluetoothAddress(dev.address)
                                ) {
                                    try {
                                        val cdm = context.getSystemService(CompanionDeviceManager::class.java)
                                        try {
                                            @Suppress("DEPRECATION")
                                            cdm?.stopObservingDevicePresence(dev.address)
                                        } catch (_: Throwable) {
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cdm != null) {
                                            cdm.myAssociations.forEach { assoc ->
                                                if (assoc.deviceMacAddress?.toString().equals(dev.address, ignoreCase = true)) {
                                                    try {
                                                        cdm.disassociate(assoc.id)
                                                    } catch (_: Throwable) {
                                                    }
                                                }
                                            }
                                        }
                                    } catch (_: Throwable) {
                                    }
                                }
                                if (navigator.canNavigateBack()) {
                                    coroutineScope.launch {
                                        navigator.navigateBack()
                                    }
                                }
                            },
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
                            onPersonalizedVolumeToggle = { pv -> viewModel.setAirPodsPersonalizedVolume(pv) },
                            onSleepDetectionToggle = { sd -> viewModel.setAirPodsSleepDetection(sd) },
                            onAdaptiveAudioSliderChange = { ad -> viewModel.setAirPodsAdaptiveAudioSlider(ad) },
                            onAutomaticHeadDetectionToggle = { ah -> viewModel.setAirPodsAutomaticHeadDetection(ah) },
                            onStemPressHoldActionsChange = { l, r -> viewModel.setAirPodsStemPressHoldActions(l, r) },
                            onListeningModeCycleChange = { cyc -> viewModel.setAirPodsListeningModeCycle(cyc) },
                            onOneBudAncToggle = { ob -> viewModel.setAirPodsOneBudAnc(ob) },
                            onMicrophoneSelectionChange = { mic -> viewModel.setAirPodsMicrophoneSelection(mic) },
                            onPressHoldSpeedChange = { sp -> viewModel.setAirPodsPressHoldSpeed(sp) },
                            onPressHoldDurationChange = { dur -> viewModel.setAirPodsPressHoldDuration(dur) },
                            onToneVolumeChange = { tv -> viewModel.setAirPodsToneVolume(tv) },
                            onCaseChargingSoundsToggle = { cs -> viewModel.setAirPodsCaseChargingSounds(cs) },
                            onConnectAutomaticallyChange = { ca -> viewModel.setAirPodsConnectAutomatically(ca) },
                            onTriggerVoiceAssistant = { viewModel.triggerAirPodsVoiceAssistant() },
                            onAccommodationToneChange = { tone -> viewModel.setAirPodsAccommodationTone(tone) },
                            onResetBalance = { viewModel.resetBalance() },
                            onOpenAccessibilitySettings = { viewModel.openSystemAccessibilitySettings() },
                            onReconnectAirPodsLink = { viewModel.reconnectAirPodsLink() },
                            onBalanceChange = { bal -> viewModel.setAudioBalance(bal) },
                            onLimiterToggle = { en -> viewModel.setMasterLimiterEnabled(en) },
                            onLimiterThresholdChange = { thr -> viewModel.setMasterLimiterThreshold(thr) },
                            onSonyLdacToggle = { ldac -> viewModel.setSonyLdacHighRes(ldac) },
                            onSonyAncLevelChange = { level -> viewModel.setSonyAncLevel(level.toFloat()) },
                            onSonySpeakToChatToggle = { speak -> viewModel.setSonySpeakToChat(speak) },
                            onSonySpeakToChatSensitivityChange = { sens -> viewModel.setSonySpeakToChatSensitivity(sens) },
                            onSonySpeakToChatPauseTimeChange = { time -> viewModel.setSonySpeakToChatPauseTime(time) },
                            onSonyAdaptiveSoundControlToggle = { adapt -> viewModel.setSonyAdaptiveSoundControl(adapt) },
                            onSonyAdaptiveSoundControlModeChange = { mode -> viewModel.setSonyAdaptiveSoundControlMode(mode) },
                            onSonyWearingDetectionToggle = { wear -> viewModel.setSonyWearingDetection(wear) },
                            onSonyQuickAttentionToggle = { qa -> viewModel.setSonyQuickAttention(qa) },
                            onSonyAutoNCOptimizerToggle = { autoNC -> viewModel.setSonyAutoNCOptimizer(autoNC) },
                            onSonyDseeToggle = { dsee -> viewModel.setSonyDseeEnabled(dsee) },
                            onSonyDseeModeChange = { mode -> viewModel.setSonyDseeMode(mode) },
                            onSonySpatialSoundModeChange = { mode -> viewModel.setSonySpatialSoundMode(mode) },
                            onSonyHeadTrackingToggle = { track -> viewModel.setSonyHeadTracking(track) },
                            onSonyEqPresetChange = { preset -> viewModel.setSonyEqPreset(preset) },
                            onSonyMultipointToggle = { mp -> viewModel.setSonyMultipointEnabled(mp) },
                            onSonyActiveMultipointDeviceChange = { index -> viewModel.setSonyActiveMultipointDevice(index) },
                            onSonyCodecPriorityChange = { codec -> viewModel.setSonyCodecPriority(codec) },
                            onSonyButtonMappingChange = { left, right -> viewModel.setSonyButtonMapping(left, right) },
                            onSonyAutoPowerOffChange = { time -> viewModel.setSonyAutoPowerOff(time) },
                            onSonyVoiceGuidanceToggle = { vg -> viewModel.setSonyVoiceGuidance(vg) },
                            onSonyVoiceGuidanceLanguageChange = { lang -> viewModel.setSonyVoiceGuidance(true, lang) },
                            onSonyNCAlertToggle = { alert -> viewModel.setSonyNCAlert(alert) },
                            onSonyWindNoiseReductionToggle = { wnr -> viewModel.setSonyWindNoiseReduction(wnr) },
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
                            onOpenSystemDsp = { viewModel.setCurrentNavigationTab(1) },
                            onDisconnectAirPods = { viewModel.disconnectActiveAirPods() },
                            onRenameAirPodsDevice = { newName -> viewModel.renameAirPodsDevice(newName) },
                            onAirPodsStemCustomActionsChange = { sl, sr, dl, dr, tl, tr ->
                                viewModel.setAirPodsStemCustomActions(sl, sr, dl, dr, tl, tr)
                            },
                            onAirPodsCallControlFlippedChange = { flipped -> viewModel.setAirPodsCallControlFlipped(flipped) },
                            onAirPodsConversationAwarenessDuckConfigChange = { pct, rel, pause ->
                                viewModel.setAirPodsConversationAwarenessDuckConfig(pct, rel, pause)
                            },
                            onAirPodsCustomEqChange = { enabled, low, mid, high ->
                                viewModel.setAirPodsCustomEq(enabled, low, mid, high)
                            },
                            onAirPodsStartHeadGestureTest = { cb -> viewModel.startAirPodsHeadGestureTest(cb) },
                            onAirPodsStopHeadGestureTest = { viewModel.stopAirPodsHeadGestureTest() },
                            onAirPodsOptimizedChargingToggle = { enabled -> viewModel.setAirPodsOptimizedCharging(enabled) },
                            onAirPodsVolumeSwipeDurationChange = { dur -> viewModel.setAirPodsVolumeSwipeDuration(dur) },
                            onAirPodsAllowOffListeningModeToggle = { allowOff -> viewModel.setAirPodsAllowOffListeningMode(allowOff) },
                            onOpenSoundSettings = { viewModel.openSoundSettings() },
                            onAirPodsRecheckHeadGesturePermissions = { viewModel.recheckAirPodsHeadGesturePermissions() },
                            onAirPodsAnnounceCallsToggle = { enabled -> viewModel.setAirPodsAnnounceCalls(enabled) },
                            onAirPodsToggleCallMicMute = { viewModel.toggleAirPodsCallMicMute() },
                            onPlayAirPodsFindMySound = { viewModel.playAirPodsFindMySound() },
                            onRefreshAirPodsFindMyLocation = { viewModel.refreshAirPodsLocationSnapshot() },
                            onOpenAirPodsFindMyMap = { viewModel.openAirPodsFindMyMap() },
                            onSelectAirPodsSpatialAudioMode = { mode -> viewModel.selectAirPodsSpatialAudioMode(mode) },
                            onRecenterAirPodsSpatialAudio = { viewModel.recenterAirPodsSpatialAudio() },
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }

                // Restrict swipe-to-open to a 32.dp left-edge strip when closed
                if (drawerState.isClosed &&
                    !uiState.isBrandCatalogOpen &&
                    !uiState.isRssiBottomSheetOpen &&
                    !uiState.isConnectDeviceSheetOpen
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(32.dp)
                            .pointerInput(Unit) {
                                var totalDrag = 0f
                                var opened = false
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        totalDrag = 0f
                                        opened = false
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        if (dragAmount > 0f) {
                                            totalDrag += dragAmount
                                            if (!opened && totalDrag > 20f) {
                                                opened = true
                                                change.consume()
                                                coroutineScope.launch { drawerState.open() }
                                            }
                                        }
                                    }
                                )
                            }
                    )
                }
            }

            if (uiState.isRssiBottomSheetOpen) {
                RssiScannerBottomSheet(
                    sheetState = rssiBottomSheetState,
                    isScanning = uiState.isScanning,
                    devices = uiState.discoveredDevices,
                    onDismissRequest = {
                        viewModel.toggleRssiScannerBottomSheet(false)
                        if (uiState.currentNavigationTab == 2) {
                            viewModel.setCurrentNavigationTab(0)
                        }
                    },
                    onStartScan = { viewModel.startScan() },
                    onStopScan = { viewModel.stopScan() },
                    onConnectDevice = { address ->
                        viewModel.connectDevice(address)
                        viewModel.toggleRssiScannerBottomSheet(false)
                        if (uiState.currentNavigationTab == 2) {
                            viewModel.setCurrentNavigationTab(0)
                        }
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
                    activeAppleModelSpec = uiState.airPodsModelSpec,
                    onConnectedDeviceSelected = { device ->
                        viewModel.openDeviceFromCatalog(device)
                        viewModel.closeBrandCatalog()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
